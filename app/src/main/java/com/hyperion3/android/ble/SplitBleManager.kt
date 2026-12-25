package com.hyperion3.android.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.hyperion3.android.protocol.HdRumble2
import com.hyperion3.android.protocol.Jc2Parser
import com.hyperion3.android.protocol.Jc2Uuid
import com.hyperion3.android.protocol.ParsedSideFrame
import com.hyperion3.android.protocol.QuatMotionDecoder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Vendor-neutral BLE manager for dual-half Switch 2 compatible split controllers:
 * - Stage A: Report 0x05 (0x000A) + 0x0014 commands with strict (cmdId, subId) ACK retry & 0x37 mask.
 * - Stage B: Report 0x07/0x08 (0x000E) fallback.
 * - Accurate 0..9 Power Info sampling on 0x000E every 90s for Report 0x05 controllers.
 * - Self-healing IMU watchdog when Report 0x05 emits all-zero IMU bytes.
 * - Observes [BluetoothAdapter.ACTION_STATE_CHANGED] to tear down stale GATT handles on radio reset.
 * - Never sends 0x15 Bluetooth pairing commands (preserves console pairing).
 */
@SuppressLint("MissingPermission")
class SplitBleManager(
    private val context: Context,
    private val onFrame: (ParsedSideFrame) -> Unit,
    private val onStatusChanged: (
        side: String,
        connected: Boolean,
        connecting: Boolean,
        address: String,
        protocolLabel: String,
        hz: Float,
        battery: Int,
        charging: Boolean,
    ) -> Unit,
    private val onLog: (String) -> Unit,
) {
    private data class CmdWaiter(
        val cmdId: Int,
        val subId: Int?,
        val deferred: CompletableDeferred<String>,
    )

    private class SideSession(
        val side: String,
        val gatt: BluetoothGatt,
        val uuids: Jc2Uuid.SideUuids,
        val isReport05: Boolean,
        val opMutex: Any,
        val getPendingOp: () -> CompletableDeferred<Boolean>?,
        val setPendingOp: (CompletableDeferred<Boolean>?) -> Unit,
        val getCmdWaiter: () -> CmdWaiter?,
        val setCmdWaiter: (CmdWaiter?) -> Unit,
        val getPowerWaiter: () -> CompletableDeferred<Pair<Int, Boolean>>?,
        val setPowerWaiter: (CompletableDeferred<Pair<Int, Boolean>>?) -> Unit,
        val linkAlive: AtomicBoolean,
        val resp1Seen: AtomicBoolean,
    ) {
        val gattSerializeMutex = Mutex()
        val maintenanceBusy = AtomicBoolean(false)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var managerJob: Job? = null
    private var watchdogJob: Job? = null
    private var btReceiverRegistered = false

    @Volatile
    private var running = false

    private val pendingDevices = ConcurrentHashMap<String, BluetoothDevice>()
    private val gattBySide = ConcurrentHashMap<String, BluetoothGatt>()
    private val sessionBySide = ConcurrentHashMap<String, SideSession>()
    private val vibCharBySide = ConcurrentHashMap<String, BluetoothGattCharacteristic>()
    private val connectedSides = ConcurrentHashMap<String, Boolean>()
    private val connectingSides = ConcurrentHashMap<String, Boolean>()
    private val cooldownUntilMs = ConcurrentHashMap<String, Long>()
    private val decoders = mapOf("L" to QuatMotionDecoder(), "R" to QuatMotionDecoder())

    private val packetCounts = ConcurrentHashMap<String, Int>()
    private val lastPktAtMs = ConcurrentHashMap<String, Long>()
    private val hzWindowStartMs = ConcurrentHashMap<String, Long>()
    private val hzWindowBaseCount = ConcurrentHashMap<String, Int>()
    private val sideHz = ConcurrentHashMap<String, Float>()
    private val sideBattery = ConcurrentHashMap<String, Int>()
    private val sideCharging = ConcurrentHashMap<String, Boolean>()
    private val sideAddress = ConcurrentHashMap<String, String>()
    private val sideProtocol = ConcurrentHashMap<String, String>()

    // Authoritative 0x000E Power Info & IMU watchdog state for Report 0x05 mode
    private val officialBatteryPct = ConcurrentHashMap<String, Int>()
    private val officialCharging = ConcurrentHashMap<String, Boolean>()
    private val officialBatteryAtMs = ConcurrentHashMap<String, Long>()
    private val imuAlive = ConcurrentHashMap<String, Boolean>()
    private val imuRetryCount = ConcurrentHashMap<String, Int>()
    private val imuLastRetryAtMs = ConcurrentHashMap<String, Long>()
    private val prevMouseAbs = ConcurrentHashMap<String, Pair<Int, Int>>()

    private val bluetoothStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action != BluetoothAdapter.ACTION_STATE_CHANGED) return
            when (intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)) {
                BluetoothAdapter.STATE_TURNING_OFF, BluetoothAdapter.STATE_OFF -> {
                    onLog("[BLE] 检测到系统蓝牙关闭，正在清理会话...")
                    stopScan()
                    disconnectAll()
                }
                BluetoothAdapter.STATE_ON -> {
                    if (running) {
                        onLog("[BLE] 系统蓝牙已重新开启，恢复扫描...")
                    }
                }
            }
        }
    }

    fun start() {
        if (running) return
        running = true
        registerBtStateReceiver()
        onLog("[BLE] 启动扫描与自动连接服务...")
        managerJob = scope.launch { runLoop() }
        watchdogJob = scope.launch { runWatchdogLoop() }
    }

    fun stop() {
        running = false
        unregisterBtStateReceiver()
        managerJob?.cancel()
        managerJob = null
        watchdogJob?.cancel()
        watchdogJob = null
        stopScan()
        disconnectAll()
        onLog("[BLE] 服务已停止")
    }

    fun isRunning(): Boolean = running

    private fun registerBtStateReceiver() {
        if (btReceiverRegistered) return
        try {
            val filter = IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)
            ContextCompat.registerReceiver(
                context,
                bluetoothStateReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            btReceiverRegistered = true
        } catch (_: Throwable) {
        }
    }

    private fun unregisterBtStateReceiver() {
        if (!btReceiverRegistered) return
        btReceiverRegistered = false
        try {
            context.unregisterReceiver(bluetoothStateReceiver)
        } catch (_: Throwable) {
        }
    }

    fun sendRumbleFrame(side: String, frame17: ByteArray): Boolean {
        val session = sessionBySide[side]
        if (session != null && session.maintenanceBusy.get()) {
            return false
        }
        val gatt = gattBySide[side] ?: return false
        val ch = vibCharBySide[side] ?: return false
        return writeCharNoResponse(gatt, ch, frame17)
    }

    fun sendRumbleTest(kind: String) {
        when (kind) {
            "left" -> sendPulse("L", HdRumble2.buildLeftPulse(), "左手柄 HD 震动脉冲")
            "right" -> sendPulse("R", HdRumble2.buildRightPulse(), "右手柄 HD 震动脉冲")
            "click" -> {
                val click = HdRumble2.buildClickCue()
                sendRumbleFrame("L", click)
                sendRumbleFrame("R", click)
                onLog("已发送双侧 LRA 清脆触觉点击")
            }
            else -> {
                sendPulse("L", HdRumble2.buildLeftPulse(), null)
                sendPulse("R", HdRumble2.buildRightPulse(), "双侧立体声 HD 震动测试")
            }
        }
    }

    private fun sendPulse(side: String, frame: ByteArray, label: String?) {
        scope.launch {
            if (!sendRumbleFrame(side, frame)) {
                if (label != null) onLog("[$side] 未连接，无法发送震动")
                return@launch
            }
            if (label != null) onLog("已发送$label")
            delay(280)
            sendRumbleFrame(side, HdRumble2.buildNeutralFrame())
        }
    }

    private val bluetoothAdapter: BluetoothAdapter?
        get() = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private var activeScanCallback: ScanCallback? = null

    private fun startScan() {
        val adapter = bluetoothAdapter ?: return
        if (!adapter.isEnabled) {
            return
        }
        if (activeScanCallback != null) return
        val scanner = adapter.bluetoothLeScanner ?: return
        val cb = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val mfg = result.scanRecord?.getManufacturerSpecificData(Jc2Uuid.NINTENDO_BLE_MFG_ID)
                    ?: return
                val side = Jc2Parser.parseManufacturerSide(mfg) ?: return
                if (connectedSides[side] == true || connectingSides[side] == true) return
                if (SystemClock.elapsedRealtime() < (cooldownUntilMs[side] ?: 0L)) return
                if (!pendingDevices.containsKey(side)) {
                    pendingDevices[side] = result.device
                    onLog("[BLE] 发现手柄 [$side]: ${result.device.address}")
                }
            }
        }
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        try {
            scanner.startScan(null, settings, cb)
            activeScanCallback = cb
        } catch (t: Throwable) {
            onLog("[BLE] 扫描启动失败: ${t.message}")
        }
    }

    private fun stopScan() {
        val cb = activeScanCallback ?: return
        activeScanCallback = null
        try {
            bluetoothAdapter?.bluetoothLeScanner?.stopScan(cb)
        } catch (_: Throwable) {
        }
    }

    private suspend fun runLoop() {
        var loggedBtOff = false
        while (running && scope.isActive) {
            val adapter = bluetoothAdapter
            if (adapter == null || !adapter.isEnabled) {
                if (!loggedBtOff) {
                    onLog("[BLE] 手机蓝牙未开启，等待开启后自动扫描...")
                    loggedBtOff = true
                }
                stopScan()
                delay(1000)
                continue
            }
            loggedBtOff = false

            val bothConnected = (connectedSides["L"] == true) && (connectedSides["R"] == true)
            if (bothConnected) {
                stopScan()
                delay(400)
                continue
            }

            pendingDevices.clear()
            startScan()

            val waitStart = SystemClock.elapsedRealtime()
            while (running && pendingDevices.isEmpty() && SystemClock.elapsedRealtime() - waitStart < 3000L) {
                delay(120)
            }
            if (pendingDevices.isNotEmpty()) {
                val firstFoundAt = SystemClock.elapsedRealtime()
                val missingOther = listOf("L", "R").any {
                    connectedSides[it] != true && !pendingDevices.containsKey(it)
                }
                if (missingOther) {
                    while (running &&
                        SystemClock.elapsedRealtime() - firstFoundAt < 700L &&
                        !pendingDevices.keys.containsAll(listOf("L", "R"))
                    ) {
                        delay(80)
                    }
                }
            }
            stopScan()

            for (side in listOf("L", "R")) {
                if (!running) break
                val dev = pendingDevices[side] ?: continue
                if (connectedSides[side] != true) {
                    connectSide(side, dev)
                }
            }
            if (pendingDevices.isEmpty()) {
                delay(600)
            }
        }
    }

    private suspend fun runWatchdogLoop() {
        while (running && scope.isActive) {
            delay(1000L)
            val now = SystemClock.elapsedRealtime()
            for (side in listOf("L", "R")) {
                if (connectedSides[side] != true) continue
                val session = sessionBySide[side] ?: continue
                if (!session.linkAlive.get()) continue

                val lastPkt = lastPktAtMs[side] ?: 0L
                if (lastPkt > 0L && now - lastPkt > 1600L && (sideHz[side] ?: 0f) > 0f) {
                    sideHz[side] = 0f
                    publishStatus(side)
                }

                if (session.isReport05) {
                    val lastBatAt = officialBatteryAtMs[side] ?: 0L
                    if (lastBatAt == 0L || now - lastBatAt >= 90_000L) {
                        sampleOfficialPowerInfo(session)
                    }

                    val alive = imuAlive[side] == true
                    val pkts = packetCounts[side] ?: 0
                    val retries = imuRetryCount[side] ?: 0
                    val lastRetry = imuLastRetryAtMs[side] ?: 0L
                    if (!alive && pkts >= 5 && retries < 4 && now - lastRetry >= 2500L) {
                        imuRetryCount[side] = retries + 1
                        imuLastRetryAtMs[side] = now
                        ensureOfficialImuEnabled(session)
                    }
                }
            }
        }
    }

    private suspend fun connectSide(side: String, device: BluetoothDevice) {
        if (connectingSides[side] == true || connectedSides[side] == true) return
        connectingSides[side] = true
        sideAddress[side] = device.address
        sideProtocol[side] = ""
        publishStatus(side)
        onLog("[$side] 正在连接 ${device.address} ...")
        if (device.bondState != BluetoothDevice.BOND_NONE) {
            onLog("[$side] 提示：设备在系统蓝牙中存在配对记录，若官方 Joy-Con 2 拒绝加密握手导致断开，请在系统蓝牙中取消配对")
        }

        val uuids = Jc2Uuid.forSide(side)
        val decoder = decoders[side]!!
        decoder.reset()

        var gatt: BluetoothGatt? = null
        val established = AtomicBoolean(false)
        val linkAlive = AtomicBoolean(false)
        val report05Seen = AtomicBoolean(false)
        val useReport05 = AtomicBoolean(false)
        val resp1Seen = AtomicBoolean(false)
        val lastDisconnectStatus = AtomicInteger(-1)

        fun ensureConnected(stage: String) {
            if (!linkAlive.get()) {
                throw RuntimeException("$stage 时 BLE 已断开 (status=${lastDisconnectStatus.get()})")
            }
        }

        val connectedDef = CompletableDeferred<Boolean>()
        val servicesDef = CompletableDeferred<Boolean>()
        val opMutex = Any()
        var pendingOp: CompletableDeferred<Boolean>? = null
        var cmdWaiter: CmdWaiter? = null
        var powerWaiter: CompletableDeferred<Pair<Int, Boolean>>? = null

        fun finishOp(ok: Boolean) {
            synchronized(opMutex) {
                pendingOp?.complete(ok)
                pendingOp = null
            }
        }

        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    linkAlive.set(true)
                    connectedDef.complete(true)
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    linkAlive.set(false)
                    lastDisconnectStatus.set(status)
                    connectedDef.complete(false)
                    servicesDef.complete(false)
                    finishOp(false)
                    synchronized(opMutex) {
                        cmdWaiter?.deferred?.complete("disconnected")
                        cmdWaiter = null
                        powerWaiter?.cancel()
                        powerWaiter = null
                    }
                    if (established.compareAndSet(true, false) && gattBySide[side] === g) {
                        cleanupSideState(side, g)
                        onLog("[$side] BLE 已断开 (status=$status, ${device.address})，等待重连...")
                    } else {
                        try {
                            g.close()
                        } catch (_: Throwable) {
                        }
                    }
                }
            }

            override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
                servicesDef.complete(status == BluetoothGatt.GATT_SUCCESS)
            }

            override fun onMtuChanged(g: BluetoothGatt, mtu: Int, status: Int) {
                finishOp(status == BluetoothGatt.GATT_SUCCESS)
            }

            override fun onCharacteristicWrite(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
                finishOp(status == BluetoothGatt.GATT_SUCCESS)
            }

            override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
                finishOp(status == BluetoothGatt.GATT_SUCCESS)
            }

            private fun handleNotify(characteristic: BluetoothGattCharacteristic, value: ByteArray) {
                if (characteristic.uuid == Jc2Uuid.CMD_RESP_1_UUID) {
                    val w = synchronized(opMutex) { cmdWaiter }
                    if (w != null) {
                        val kind = Jc2Parser.classifyCmd14Response(value, w.cmdId, w.subId)
                        if (kind != null) {
                            resp1Seen.set(true)
                            synchronized(opMutex) {
                                if (cmdWaiter === w) {
                                    cmdWaiter = null
                                }
                            }
                            w.deferred.complete(kind)
                        }
                    }
                    return
                }

                if (characteristic.uuid == Jc2Uuid.REPORT_05_UUID) {
                    report05Seen.set(true)
                }

                if (useReport05.get() && characteristic.uuid == uuids.report) {
                    if (value.size >= 2) {
                        val (pct, chg) = Jc2Parser.decodePowerByte(value[1])
                        officialBatteryPct[side] = pct
                        officialCharging[side] = chg
                        officialBatteryAtMs[side] = SystemClock.elapsedRealtime()
                        sideBattery[side] = pct
                        sideCharging[side] = chg
                        synchronized(opMutex) {
                            powerWaiter?.complete(pct to chg)
                            powerWaiter = null
                        }
                        publishStatus(side)
                    }
                    return
                }

                if (!established.get()) return

                var frame = if (useReport05.get()) {
                    if (characteristic.uuid != Jc2Uuid.REPORT_05_UUID) return
                    val prev = prevMouseAbs[side]
                    val parsed = Jc2Parser.parseReport05(value, side, prev)
                    if (value.size >= 24) {
                        val mx = (value[16].toInt() and 0xFF) or ((value[17].toInt() and 0xFF) shl 8)
                        val my = (value[18].toInt() and 0xFF) or ((value[19].toInt() and 0xFF) shl 8)
                        val rough = (value[20].toInt() and 0xFF) or ((value[21].toInt() and 0xFF) shl 8)
                        val dist = (value[22].toInt() and 0xFF) or ((value[23].toInt() and 0xFF) shl 8)
                        if (dist in 1..999 && rough < 4000) {
                            prevMouseAbs[side] = mx to my
                        } else {
                            prevMouseAbs.remove(side)
                        }
                    }
                    parsed
                } else {
                    if (characteristic.uuid != uuids.report) return
                    if (side == "L") {
                        Jc2Parser.parseReport07Left(value, decoder)
                    } else {
                        Jc2Parser.parseReport08Right(value, decoder)
                    }
                } ?: return

                if (useReport05.get()) {
                    val authPct = officialBatteryPct[side] ?: -1
                    if (authPct >= 0) {
                        frame = frame.copy(
                            batteryPct = authPct,
                            charging = frame.charging || (officialCharging[side] == true),
                        )
                    }
                }

                if (frame.batteryPct >= 0) {
                    sideBattery[side] = frame.batteryPct
                    sideCharging[side] = frame.charging
                }
                if (frame.hasImu) {
                    imuAlive[side] = true
                }

                val newCount = (packetCounts[side] ?: 0) + 1
                packetCounts[side] = newCount
                val now = SystemClock.elapsedRealtime()
                lastPktAtMs[side] = now
                val winStart = hzWindowStartMs.getOrPut(side) { now }
                val dtMs = now - winStart
                if (dtMs >= 1000L) {
                    val base = hzWindowBaseCount[side] ?: 0
                    sideHz[side] = ((newCount - base) * 1000f) / dtMs.toFloat()
                    hzWindowStartMs[side] = now
                    hzWindowBaseCount[side] = newCount
                    publishStatus(side)
                }
                onFrame(frame)
            }

            @Deprecated("Deprecated in API 33")
            override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    @Suppress("DEPRECATION")
                    val valBytes = characteristic.value ?: return
                    handleNotify(characteristic, valBytes)
                }
            }

            override fun onCharacteristicChanged(
                g: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray,
            ) {
                handleNotify(characteristic, value)
            }
        }

        suspend fun awaitGattOp(timeoutMs: Long = 800L, block: (BluetoothGatt) -> Boolean): Boolean {
            if (!linkAlive.get()) return false
            val g = gatt ?: return false
            val def = CompletableDeferred<Boolean>()
            synchronized(opMutex) {
                pendingOp = def
            }
            if (!block(g)) {
                synchronized(opMutex) {
                    if (pendingOp === def) pendingOp = null
                }
                return false
            }
            val result = withTimeoutOrNull(timeoutMs) { def.await() } ?: false
            if (!result) {
                synchronized(opMutex) {
                    if (pendingOp === def) pendingOp = null
                }
            }
            return result && linkAlive.get()
        }

        fun findChar(targetGatt: BluetoothGatt?, uuid: UUID): BluetoothGattCharacteristic? {
            val g = targetGatt ?: return null
            for (svc in g.services) {
                for (ch in svc.characteristics) {
                    if (ch.uuid == uuid) return ch
                }
            }
            return null
        }

        suspend fun writeCharChecked(uuid: UUID, bytes: ByteArray, withResponse: Boolean): Boolean {
            val ch = findChar(gatt, uuid) ?: return false
            return awaitGattOp { g ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val wt = if (withResponse) {
                        BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                    } else {
                        BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                    }
                    g.writeCharacteristic(ch, bytes, wt) == BluetoothStatusCodes.SUCCESS
                } else {
                    @Suppress("DEPRECATION")
                    run {
                        ch.writeType = if (withResponse) {
                            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                        } else {
                            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                        }
                        ch.value = bytes
                        g.writeCharacteristic(ch)
                    }
                }
            }
        }

        suspend fun writeDescChecked(desc: BluetoothGattDescriptor, bytes: ByteArray): Boolean {
            return awaitGattOp { g ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    g.writeDescriptor(desc, bytes) == BluetoothStatusCodes.SUCCESS
                } else {
                    @Suppress("DEPRECATION")
                    run {
                        desc.value = bytes
                        g.writeDescriptor(desc)
                    }
                }
            }
        }

        suspend fun subscribeChar(uuid: UUID): Boolean {
            val g = gatt ?: return false
            val ch = findChar(g, uuid) ?: return false
            if (!g.setCharacteristicNotification(ch, true)) return false
            val cccd = ch.getDescriptor(Jc2Uuid.CCCD_UUID) ?: return true
            return writeDescChecked(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
        }

        suspend fun unsubscribeChar(uuid: UUID): Boolean {
            val g = gatt ?: return false
            val ch = findChar(g, uuid) ?: return false
            val cccd = ch.getDescriptor(Jc2Uuid.CCCD_UUID)
            val ok = if (cccd != null) {
                writeDescChecked(cccd, BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE)
            } else {
                true
            }
            g.setCharacteristicNotification(ch, false)
            return ok
        }

        suspend fun sendCmd14WithAck(
            cmdPkt: ByteArray,
            firstTimeoutMs: Long,
            retryTimeoutMs: Long = 900L,
            maxRejectRetries: Int = 2,
        ): String {
            val cmdId = cmdPkt[0].toInt() and 0xFF
            val subId = if (cmdPkt.size >= 4) cmdPkt[3].toInt() and 0xFF else null
            var lastStatus = "timeout"

            for (attempt in 0..maxRejectRetries) {
                if (!linkAlive.get()) return "disconnected"
                val waiter = CmdWaiter(cmdId, subId, CompletableDeferred())
                synchronized(opMutex) {
                    cmdWaiter = waiter
                }
                val wrote = writeCharChecked(Jc2Uuid.CMD_WRITE_UUID, cmdPkt, withResponse = false)
                if (!wrote) {
                    synchronized(opMutex) {
                        if (cmdWaiter === waiter) cmdWaiter = null
                    }
                    return "error"
                }
                val timeout = if (attempt > 0 || resp1Seen.get()) retryTimeoutMs else firstTimeoutMs
                val res = withTimeoutOrNull(timeout) { waiter.deferred.await() } ?: "timeout"
                synchronized(opMutex) {
                    if (cmdWaiter === waiter) cmdWaiter = null
                }
                lastStatus = res
                if (res == "ack") return "ack"
                if (res == "reject" && attempt < maxRejectRetries) {
                    delay(150L)
                    continue
                }
                break
            }
            return lastStatus
        }

        try {
            gatt = device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
            val isConn = withTimeoutOrNull(12_000L) { connectedDef.await() } ?: false
            if (!isConn) throw RuntimeException("BLE 连接超时或已断开 (status=${lastDisconnectStatus.get()})")

            delay(250)
            ensureConnected("连接后准备")

            if (!gatt.discoverServices()) {
                throw RuntimeException("发起 GATT 服务发现失败")
            }
            val hasServices = withTimeoutOrNull(8_000L) { servicesDef.await() } ?: false
            ensureConnected("服务发现")
            if (!hasServices) throw RuntimeException("GATT 服务发现失败")

            gatt.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_HIGH)
            awaitGattOp(800L) { it.requestMtu(128) }
            ensureConnected("MTU 协商")

            var subscribedResp1 = false
            var subscribedReport05 = false

            // Stage A: Official Switch 2 Joy-Con 2 (Report 0x05 on 0x000A + commands on 0x0014 with ACK/retry)
            val hasReport05Char = findChar(gatt, Jc2Uuid.REPORT_05_UUID) != null
            if (hasReport05Char) {
                ensureConnected("Stage A 订阅命令响应")
                if (findChar(gatt, Jc2Uuid.CMD_RESP_1_UUID) != null) {
                    subscribedResp1 = subscribeChar(Jc2Uuid.CMD_RESP_1_UUID)
                }
                subscribedReport05 = subscribeChar(Jc2Uuid.REPORT_05_UUID)

                if (findChar(gatt, Jc2Uuid.CMD_WRITE_UUID) != null) {
                    val cmds = Jc2Parser.buildOfficialCmd14InitCommands()
                    for ((idx, cmdPkt) in cmds.withIndex()) {
                        ensureConnected("Stage A 发送初始化命令")
                        val ft = if (idx == 0) 550L else if (resp1Seen.get()) 900L else 200L
                        sendCmd14WithAck(cmdPkt, firstTimeoutMs = ft, retryTimeoutMs = 900L, maxRejectRetries = 2)
                    }
                }

                val waitEnd = SystemClock.elapsedRealtime() + 750L
                while (running && linkAlive.get() && !report05Seen.get() && SystemClock.elapsedRealtime() < waitEnd) {
                    delay(50)
                }
                ensureConnected("Stage A 等待 Report 0x05")
            }

            // Stage B: Fallback to third-party Report 0x07/0x08 (0x000E + 0x0016)
            if (!report05Seen.get()) {
                if (subscribedReport05) {
                    runCatching { unsubscribeChar(Jc2Uuid.REPORT_05_UUID) }
                }
                ensureConnected("Stage B 回退初始化")
                onLog("[$side] 未收到 Report 0x05，回退至 Report 0x07·0x08 协议...")

                writeCharChecked(Jc2Uuid.INIT_CHAR_UUID, byteArrayOf(0x01, 0x00), withResponse = true)

                if (!subscribedResp1 && findChar(gatt, Jc2Uuid.CMD_RESP_1_UUID) != null) {
                    subscribeChar(Jc2Uuid.CMD_RESP_1_UUID)
                }
                subscribeChar(uuids.resp2)
                subscribeChar(Jc2Uuid.OTHER_NOTIFY_1_UUID)
                subscribeChar(Jc2Uuid.OTHER_NOTIFY_2_UUID)

                for (cmdPkt in Jc2Parser.buildSwitch2InitCommands()) {
                    ensureConnected("Stage B 发送初始化命令")
                    writeCharChecked(uuids.vibCmd, cmdPkt, withResponse = false)
                    delay(60)
                }

                val reportCh = findChar(gatt, uuids.report) ?: throw RuntimeException("未找到输入报告特征")
                val rateDesc = reportCh.getDescriptor(Jc2Uuid.RATE_DESC_UUID)
                if (rateDesc != null) {
                    writeDescChecked(rateDesc, byteArrayOf(0x85.toByte(), 0x00))
                }

                if (!subscribeChar(uuids.report)) {
                    ensureConnected("Stage B 订阅输入报告")
                    throw RuntimeException("订阅输入报告失败")
                }
                ensureConnected("Stage B 完成")
            }

            val isReport05 = report05Seen.get()
            useReport05.set(isReport05)
            officialBatteryPct[side] = -1
            officialCharging[side] = false
            officialBatteryAtMs[side] = 0L
            imuAlive[side] = false
            imuRetryCount[side] = 0
            imuLastRetryAtMs[side] = 0L
            prevMouseAbs.remove(side)

            findChar(gatt, uuids.vib)?.let { vibCharBySide[side] = it }
            val session = SideSession(
                side = side,
                gatt = gatt,
                uuids = uuids,
                isReport05 = isReport05,
                opMutex = opMutex,
                getPendingOp = { pendingOp },
                setPendingOp = { pendingOp = it },
                getCmdWaiter = { cmdWaiter },
                setCmdWaiter = { cmdWaiter = it },
                getPowerWaiter = { powerWaiter },
                setPowerWaiter = { powerWaiter = it },
                linkAlive = linkAlive,
                resp1Seen = resp1Seen,
            )
            sessionBySide[side] = session
            gattBySide[side] = gatt
            connectedSides[side] = true
            connectingSides[side] = false
            packetCounts[side] = 0
            lastPktAtMs[side] = SystemClock.elapsedRealtime()
            hzWindowBaseCount[side] = 0
            hzWindowStartMs[side] = SystemClock.elapsedRealtime()
            sideHz[side] = 0f
            val modeLabel = if (isReport05) "官方 Joy-Con 2 · 0x05" else "第三方兼容 · 0x07/0x08"
            sideProtocol[side] = modeLabel
            established.set(true)
            publishStatus(side)
            onLog("[$side] 连接成功！模式：$modeLabel (${device.address})")

            if (isReport05) {
                scope.launch {
                    delay(550L)
                    if (sessionBySide[side] === session && session.linkAlive.get()) {
                        sampleOfficialPowerInfo(session)
                        delay(300L)
                        if (sessionBySide[side] === session && session.linkAlive.get() && imuAlive[side] != true) {
                            imuRetryCount[side] = 1
                            imuLastRetryAtMs[side] = SystemClock.elapsedRealtime()
                            ensureOfficialImuEnabled(session)
                        }
                    }
                }
            }
        } catch (t: Throwable) {
            established.set(false)
            cooldownUntilMs[side] = SystemClock.elapsedRealtime() + 2000L
            cleanupSideState(side, gatt)
            onLog("[$side] 连接失败: ${t.message}")
        }
    }

    private suspend fun awaitSessionOp(session: SideSession, timeoutMs: Long = 800L, block: (BluetoothGatt) -> Boolean): Boolean {
        if (!session.linkAlive.get()) return false
        val def = CompletableDeferred<Boolean>()
        synchronized(session.opMutex) {
            session.setPendingOp(def)
        }
        if (!block(session.gatt)) {
            synchronized(session.opMutex) {
                if (session.getPendingOp() === def) session.setPendingOp(null)
            }
            return false
        }
        val ok = withTimeoutOrNull(timeoutMs) { def.await() } ?: false
        if (!ok) {
            synchronized(session.opMutex) {
                if (session.getPendingOp() === def) session.setPendingOp(null)
            }
        }
        return ok && session.linkAlive.get()
    }

    private fun findSessionChar(gatt: BluetoothGatt, uuid: UUID): BluetoothGattCharacteristic? {
        for (svc in gatt.services) {
            for (ch in svc.characteristics) {
                if (ch.uuid == uuid) return ch
            }
        }
        return null
    }

    private suspend fun sampleOfficialPowerInfo(session: SideSession): Boolean {
        val side = session.side
        if (!session.isReport05 || !session.linkAlive.get() || sessionBySide[side] !== session) return false
        val ch = findSessionChar(session.gatt, session.uuids.report) ?: return false
        val cccd = ch.getDescriptor(Jc2Uuid.CCCD_UUID) ?: return false

        officialBatteryAtMs[side] = SystemClock.elapsedRealtime()
        return session.gattSerializeMutex.withLock {
            if (!session.linkAlive.get() || sessionBySide[side] !== session) return@withLock false
            session.maintenanceBusy.set(true)
            var subscribed = false
            try {
                val pwrDef = CompletableDeferred<Pair<Int, Boolean>>()
                synchronized(session.opMutex) {
                    session.setPowerWaiter(pwrDef)
                }
                if (!session.gatt.setCharacteristicNotification(ch, true)) {
                    return@withLock false
                }
                subscribed = awaitSessionOp(session, 600L) { g ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        g.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) == BluetoothStatusCodes.SUCCESS
                    } else {
                        @Suppress("DEPRECATION")
                        run {
                            cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                            g.writeDescriptor(cccd)
                        }
                    }
                }
                if (!subscribed) return@withLock false
                withTimeoutOrNull(550L) { pwrDef.await() } != null
            } finally {
                synchronized(session.opMutex) {
                    session.setPowerWaiter(null)
                }
                if (subscribed && session.linkAlive.get()) {
                    awaitSessionOp(session, 600L) { g ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            g.writeDescriptor(cccd, BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE) == BluetoothStatusCodes.SUCCESS
                        } else {
                            @Suppress("DEPRECATION")
                            run {
                                cccd.value = BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE
                                g.writeDescriptor(cccd)
                            }
                        }
                    }
                }
                runCatching { session.gatt.setCharacteristicNotification(ch, false) }
                session.maintenanceBusy.set(false)
            }
        }
    }

    private suspend fun ensureOfficialImuEnabled(session: SideSession): Boolean {
        val side = session.side
        if (!session.isReport05 || !session.linkAlive.get() || sessionBySide[side] !== session) return false
        val ch = findSessionChar(session.gatt, Jc2Uuid.CMD_WRITE_UUID) ?: return false

        onLog("[$side] 检测到官方 Joy-Con 2 体感 IMU 未激活，正在重新下发 0x0C (0x37) 使能指令...")
        return session.gattSerializeMutex.withLock {
            if (!session.linkAlive.get() || sessionBySide[side] !== session) return@withLock false
            session.maintenanceBusy.set(true)
            try {
                var allAck = true
                for (cmdPkt in Jc2Parser.buildOfficialImuEnableCommands()) {
                    val cmdId = cmdPkt[0].toInt() and 0xFF
                    val subId = cmdPkt[3].toInt() and 0xFF
                    var acked = false
                    for (attempt in 0..2) {
                        if (!session.linkAlive.get()) break
                        val waiter = CmdWaiter(cmdId, subId, CompletableDeferred())
                        synchronized(session.opMutex) {
                            session.setCmdWaiter(waiter)
                        }
                        val wrote = awaitSessionOp(session, 700L) { g ->
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                g.writeCharacteristic(ch, cmdPkt, BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE) ==
                                    BluetoothStatusCodes.SUCCESS
                            } else {
                                @Suppress("DEPRECATION")
                                run {
                                    ch.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                                    ch.value = cmdPkt
                                    g.writeCharacteristic(ch)
                                }
                            }
                        }
                        if (!wrote) {
                            synchronized(session.opMutex) {
                                if (session.getCmdWaiter() === waiter) session.setCmdWaiter(null)
                            }
                            break
                        }
                        val res = withTimeoutOrNull(900L) { waiter.deferred.await() } ?: "timeout"
                        synchronized(session.opMutex) {
                            if (session.getCmdWaiter() === waiter) session.setCmdWaiter(null)
                        }
                        if (res == "ack") {
                            acked = true
                            break
                        }
                        if (res == "reject" && attempt < 2) {
                            delay(150L)
                            continue
                        }
                        break
                    }
                    if (!acked) allAck = false
                    delay(80L)
                }
                allAck
            } finally {
                session.maintenanceBusy.set(false)
            }
        }
    }

    private fun writeCharNoResponse(g: BluetoothGatt, ch: BluetoothGattCharacteristic, bytes: ByteArray): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                g.writeCharacteristic(ch, bytes, BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE) ==
                    BluetoothStatusCodes.SUCCESS
            } else {
                @Suppress("DEPRECATION")
                run {
                    ch.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                    ch.value = bytes
                    g.writeCharacteristic(ch)
                }
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun cleanupSideState(side: String, g: BluetoothGatt?) {
        connectedSides[side] = false
        connectingSides[side] = false
        sessionBySide.remove(side)
        gattBySide.remove(side)
        vibCharBySide.remove(side)
        sideHz[side] = 0f
        sideBattery[side] = -1
        sideCharging[side] = false
        sideProtocol[side] = ""
        officialBatteryPct[side] = -1
        officialCharging[side] = false
        officialBatteryAtMs[side] = 0L
        imuAlive[side] = false
        imuRetryCount[side] = 0
        imuLastRetryAtMs[side] = 0L
        prevMouseAbs.remove(side)
        decoders[side]?.reset()
        try {
            g?.disconnect()
        } catch (_: Throwable) {
        }
        try {
            g?.close()
        } catch (_: Throwable) {
        }
        publishStatus(side)
    }

    private fun publishStatus(side: String) {
        onStatusChanged(
            side,
            connectedSides[side] == true,
            connectingSides[side] == true,
            sideAddress[side] ?: "",
            sideProtocol[side] ?: "",
            sideHz[side] ?: 0f,
            sideBattery[side] ?: -1,
            sideCharging[side] == true,
        )
    }

    private fun disconnectAll() {
        for (side in listOf("L", "R")) {
            val g = gattBySide.remove(side)
            cleanupSideState(side, g)
        }
    }
}
