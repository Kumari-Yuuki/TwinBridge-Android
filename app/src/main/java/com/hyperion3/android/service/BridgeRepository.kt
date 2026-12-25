package com.hyperion3.android.service

import android.content.Context
import android.os.SystemClock
import android.view.WindowManager
import com.hyperion3.android.ble.SplitBleManager
import com.hyperion3.android.data.AppConfigStore
import com.hyperion3.android.model.AppConfig
import com.hyperion3.android.model.BridgeUiState
import com.hyperion3.android.model.LiveTelemetryState
import com.hyperion3.android.model.OutputMode
import com.hyperion3.android.model.SideTelemetry
import com.hyperion3.android.output.DsuUdpServer
import com.hyperion3.android.output.GamepadKeyEngine
import com.hyperion3.android.output.OutputRouter
import com.hyperion3.android.output.TouchMappingEngine
import com.hyperion3.android.output.TouchProfile
import com.hyperion3.android.output.TouchProfileStore
import com.hyperion3.android.overlay.OverlayEditorController
import com.hyperion3.android.protocol.ParsedSideFrame
import com.hyperion3.android.protocol.StickCalibrator
import com.hyperion3.android.shizuku.ShizukuBridge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Central application repository coordinating BLE input, Shizuku privileged injection,
 * virtual gamepad output routing, DSU motion streaming, config persistence, and UI state.
 * High-frequency telemetry (60Hz / 16ms) is exposed via a dedicated [telemetry] flow so
 * chrome and non-test screens avoid unnecessary recompositions.
 */
class BridgeRepository private constructor(private val appContext: Context) {
    private val configStore = AppConfigStore(appContext)
    private val profileStore = TouchProfileStore(appContext)
    private var profiles: MutableMap<String, TouchProfile> = profileStore.loadAll()

    private val calibrator = StickCalibrator()
    private val logBuffer = ArrayDeque<String>(MAX_LOG_ENTRIES)
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    private val _state = MutableStateFlow(BridgeUiState(config = configStore.load()))
    val state: StateFlow<BridgeUiState> = _state.asStateFlow()

    private val _telemetry = MutableStateFlow(LiveTelemetryState())
    val telemetry: StateFlow<LiveTelemetryState> = _telemetry.asStateFlow()

    private var leftState = SideTelemetry()
    private var rightState = SideTelemetry()
    private var cachedLogs: List<String> = emptyList()
    private var lastTelemetryPushMs = 0L
    private var lastSlowSyncMs = 0L

    val shizuku = ShizukuBridge(appContext, ::appendLog) { bound ->
        if (bound) {
            ensureVirtualGamepadSynced()
        } else {
            publishUiSnapshot(force = true, refreshShizuku = true)
        }
    }

    private val dsu = DsuUdpServer(onLog = ::appendLog)

    private val touchEngine = TouchMappingEngine { action, count, ids, xs, ys ->
        shizuku.currentInjector()?.let { inj ->
            runCatching { inj.injectTouch(action, count, ids, xs, ys) }
        }
    }

    private val gamepadEngine = GamepadKeyEngine(
        injectKey = { action, keyCode, src ->
            shizuku.currentInjector()?.let { inj ->
                runCatching { inj.injectKey(action, keyCode, src) }
            }
        },
        injectJoystick = { lx, ly, rx, ry, lt, rt, hatX, hatY ->
            shizuku.currentInjector()?.let { inj ->
                runCatching { inj.injectJoystick(lx, ly, rx, ry, lt, rt, hatX, hatY) }
            }
        },
    )

    val bleManager = SplitBleManager(
        context = appContext,
        onFrame = ::handleFrame,
        onStatusChanged = ::handleBleStatus,
        onLog = ::appendLog,
    )

    private val outputRouter = OutputRouter(
        touchEngine = touchEngine,
        gamepadEngine = gamepadEngine,
        screenBoundsProvider = {
            val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val b = wm.currentWindowMetrics.bounds
            b.width() to b.height()
        },
        profileProvider = { id -> profiles[id] ?: profiles.values.first() },
        uhidActiveProvider = {
            runCatching { shizuku.currentInjector()?.isVirtualGamepadActive == true }.getOrDefault(false)
        },
        uhidUpdate = { packed ->
            shizuku.currentInjector()?.let { inj ->
                runCatching {
                    inj.updateVirtualGamepad(
                        packed.hidButtons,
                        packed.selectPressed,
                        packed.lx,
                        packed.ly,
                        packed.rx,
                        packed.ry,
                        packed.lt,
                        packed.rt,
                        packed.hatCode,
                    )
                }
            }
        },
        uhidStop = {
            shizuku.currentInjector()?.let { inj ->
                runCatching { inj.stopVirtualGamepad() }
            }
        },
        rumblePoll = {
            runCatching { shizuku.currentInjector()?.pollRumble() ?: -1 }.getOrDefault(-1)
        },
        rumbleSend = { side, frame17 ->
            bleManager.sendRumbleFrame(side, frame17)
        },
        dsuPublish = { connected, buttons, lx, ly, rx, ry, imu, batteryPct, charging, timestampUs ->
            if (dsu.isRunning()) {
                dsu.publishState(
                    connected = connected,
                    buttons = buttons,
                    lx = lx,
                    ly = ly,
                    rx = rx,
                    ry = ry,
                    imu = imu,
                    batteryPct = batteryPct,
                    charging = charging,
                    timestampUs = timestampUs,
                )
            }
        },
    )

    private val overlayEditor = OverlayEditorController(
        context = appContext,
        onSaveProfile = { updated ->
            profiles[updated.id] = updated
            profileStore.saveAll(profiles)
            appendLog("[悬浮窗] 已保存键位方案: ${updated.name}")
            updateConfig { copy(activeProfileId = updated.id) }
        },
        onCyclePreset = {
            val keys = profiles.keys.toList()
            val curIdx = keys.indexOf(_state.value.config.activeProfileId)
            val nextId = keys[(curIdx + 1) % keys.size]
            updateConfig { copy(activeProfileId = nextId) }
            profiles[nextId]!!
        },
        onEditorClosed = {
            publishUiSnapshot(force = true, overlayEditing = false)
        },
    )

    init {
        val cfg = _state.value.config
        applyCalibrationConfig(cfg)
        shizuku.register()
        appendLog("TwinBridge Android 桥接器已就绪")
    }

    private fun applyCalibrationConfig(cfg: AppConfig) {
        calibrator.physTravel = cfg.physTravel
        calibrator.deadzone = cfg.deadzone
        calibrator.gamma = cfg.responseCurve
    }

    fun updateConfig(transform: AppConfig.() -> AppConfig) {
        val next = AppConfigStore.sanitize(_state.value.config.transform())
        configStore.save(next)
        applyCalibrationConfig(next)
        outputRouter.onModeChanged(next.outputMode)

        if (_state.value.serviceRunning) {
            if (next.dsuEnabled && !dsu.isRunning()) dsu.start()
            else if (!next.dsuEnabled && dsu.isRunning()) dsu.stop()
            ensureVirtualGamepadSynced(next)
        }
        publishUiSnapshot(force = true, nextConfig = next)
    }

    private fun ensureVirtualGamepadSynced(cfg: AppConfig = _state.value.config) {
        val inj = shizuku.currentInjector() ?: return
        val wantGamepad = _state.value.serviceRunning && cfg.outputMode == OutputMode.SHIZUKU_GAMEPAD
        try {
            if (wantGamepad) {
                if (!inj.isVirtualGamepadActive) {
                    val ok = inj.startVirtualGamepad()
                    if (ok) {
                        appendLog("[UHID] 内核级虚拟 Xbox 无线手柄已创建 (045E:02FD)")
                    } else {
                        appendLog("[UHID] 虚拟手柄创建失败，回退事件注入: ${inj.lastError}")
                    }
                }
            } else if (inj.isVirtualGamepadActive) {
                inj.stopVirtualGamepad()
                appendLog("[UHID] 虚拟 Xbox 手柄已卸载")
            }
        } catch (t: Throwable) {
            appendLog("[UHID] 同步虚拟手柄失败: ${t.message}")
        }
        publishUiSnapshot(force = true, nextConfig = cfg)
    }

    fun allProfiles(): List<TouchProfile> = profiles.values.toList()

    fun startBridge() {
        val cfg = _state.value.config
        if (cfg.dsuEnabled) dsu.start()
        val sz = shizuku.refreshStatus()
        if (sz.permissionGranted) shizuku.bindService()
        bleManager.start()
        publishUiSnapshot(force = true, serviceRunning = true, refreshShizuku = true)
        ensureVirtualGamepadSynced(cfg)
    }

    fun stopBridge() {
        outputRouter.resetAll(stopVirtualGamepad = true)
        bleManager.stop()
        dsu.stop()
        publishUiSnapshot(force = true, serviceRunning = false, refreshShizuku = true)
    }

    fun refreshSystemStatus() {
        publishUiSnapshot(force = true, refreshShizuku = true)
    }

    fun clearLogs() {
        synchronized(logBuffer) {
            logBuffer.clear()
            cachedLogs = emptyList()
        }
        publishUiSnapshot(force = true)
    }

    fun recalibrateSticks() {
        calibrator.resetAll()
        appendLog("已重置左右摇杆归零中心，回中瞬间自动重锁")
    }

    fun sendRumbleTest(kind: String) {
        if (!_state.value.config.enableRumble) {
            appendLog("[震动] 请先开启 HD 震动 2 开关")
            return
        }
        bleManager.sendRumbleTest(kind)
    }

    fun toggleOverlayEditor(): Boolean {
        if (overlayEditor.isShowing()) {
            overlayEditor.dismiss()
            return true
        }
        val active = profiles[_state.value.config.activeProfileId] ?: profiles.values.first()
        val ok = overlayEditor.show(active)
        if (ok) {
            publishUiSnapshot(force = true, overlayEditing = true)
        } else {
            appendLog("[悬浮窗] 请先授予“在其他应用上层显示”权限")
        }
        return ok
    }

    fun appendLog(msg: String) {
        val line = "[${timeFmt.format(Date())}] ${msg.trim()}"
        synchronized(logBuffer) {
            if (logBuffer.size >= MAX_LOG_ENTRIES) logBuffer.removeFirst()
            logBuffer.addLast(line)
            cachedLogs = logBuffer.toList()
        }
        publishUiSnapshot(force = true)
    }

    private fun handleBleStatus(
        side: String,
        connected: Boolean,
        connecting: Boolean,
        address: String,
        protocolLabel: String,
        hz: Float,
        battery: Int,
        charging: Boolean,
    ) {
        if (side == "L") {
            leftState = leftState.copy(
                connected = connected,
                connecting = connecting,
                address = address,
                protocolLabel = protocolLabel,
                hz = hz,
                batteryPct = battery,
                charging = charging,
                hasImu = if (connected) leftState.hasImu else false,
            )
        } else {
            rightState = rightState.copy(
                connected = connected,
                connecting = connecting,
                address = address,
                protocolLabel = protocolLabel,
                hz = hz,
                batteryPct = battery,
                charging = charging,
                hasImu = if (connected) rightState.hasImu else false,
            )
        }
        if (!connected) {
            calibrator.resetSide(side)
            if (!leftState.connected && !rightState.connected) {
                outputRouter.resetAll(stopVirtualGamepad = false)
            }
        }
        _telemetry.value = LiveTelemetryState(left = leftState, right = rightState)
        publishUiSnapshot(force = true)
    }

    private fun handleFrame(frame: ParsedSideFrame) {
        val (ox, oy) = calibrator.normalize(frame.side, frame.rawX, frame.rawY)
        var statusChanged = false
        if (frame.side == "L") {
            val nextBat = if (frame.batteryPct >= 0) frame.batteryPct else leftState.batteryPct
            if (nextBat != leftState.batteryPct || frame.charging != leftState.charging || !leftState.connected) {
                statusChanged = true
            }
            leftState = leftState.copy(
                connected = true,
                rawX = frame.rawX,
                rawY = frame.rawY,
                outX = ox,
                outY = oy,
                buttons = frame.buttons,
                imu = if (frame.hasImu) frame.imuRaw else leftState.imu,
                hasImu = leftState.hasImu || frame.hasImu,
                batteryPct = nextBat,
                charging = frame.charging,
            )
        } else {
            val nextBat = if (frame.batteryPct >= 0) frame.batteryPct else rightState.batteryPct
            if (nextBat != rightState.batteryPct || frame.charging != rightState.charging || !rightState.connected) {
                statusChanged = true
            }
            rightState = rightState.copy(
                connected = true,
                rawX = frame.rawX,
                rawY = frame.rawY,
                outX = ox,
                outY = oy,
                buttons = frame.buttons,
                imu = if (frame.hasImu) frame.imuRaw else rightState.imu,
                hasImu = rightState.hasImu || frame.hasImu,
                batteryPct = nextBat,
                charging = frame.charging,
            )
        }

        val imuSrc = if (rightState.connected && (rightState.hasImu || !leftState.hasImu)) {
            rightState.imu
        } else {
            leftState.imu
        }
        val bat = if (rightState.batteryPct >= 0) rightState.batteryPct else leftState.batteryPct
        outputRouter.dispatch(
            config = _state.value.config,
            anyConnected = leftState.connected || rightState.connected,
            buttons = leftState.buttons or rightState.buttons,
            lx = if (leftState.connected) leftState.outX else 0f,
            ly = if (leftState.connected) leftState.outY else 0f,
            rx = if (rightState.connected) rightState.outX else 0f,
            ry = if (rightState.connected) rightState.outY else 0f,
            imu = imuSrc,
            batteryPct = bat,
            charging = rightState.charging || leftState.charging,
            timestampUs = SystemClock.elapsedRealtimeNanos() / 1000L,
        )

        val now = SystemClock.elapsedRealtime()
        if (now - lastTelemetryPushMs >= TELEMETRY_INTERVAL_MS) {
            lastTelemetryPushMs = now
            _telemetry.value = LiveTelemetryState(left = leftState, right = rightState)
        }
        if (statusChanged || (now - lastSlowSyncMs >= SLOW_SYNC_INTERVAL_MS && dsu.isRunning() && dsu.subscriberCount() != _state.value.dsuSubscribers)) {
            lastSlowSyncMs = now
            publishUiSnapshot(force = false)
        }
    }

    private fun publishUiSnapshot(
        force: Boolean,
        nextConfig: AppConfig? = null,
        serviceRunning: Boolean? = null,
        overlayEditing: Boolean? = null,
        refreshShizuku: Boolean = false,
    ) {
        val cur = _state.value
        val cfg = nextConfig ?: cur.config
        val profileName = profiles[cfg.activeProfileId]?.name ?: cur.activeProfileName
        val shizukuSnap = if (refreshShizuku) shizuku.refreshStatus() else shizuku.status.value
        val uhidActive = runCatching { shizuku.currentInjector()?.isVirtualGamepadActive == true }.getOrDefault(false)
        val nextLeftSummary = cur.left.copy(
            connected = leftState.connected,
            connecting = leftState.connecting,
            address = leftState.address,
            protocolLabel = leftState.protocolLabel,
            hz = leftState.hz,
            batteryPct = leftState.batteryPct,
            charging = leftState.charging,
            hasImu = leftState.hasImu,
        )
        val nextRightSummary = cur.right.copy(
            connected = rightState.connected,
            connecting = rightState.connecting,
            address = rightState.address,
            protocolLabel = rightState.protocolLabel,
            hz = rightState.hz,
            batteryPct = rightState.batteryPct,
            charging = rightState.charging,
            hasImu = rightState.hasImu,
        )
        if (!force && cur.left == nextLeftSummary && cur.right == nextRightSummary) return

        _state.value = cur.copy(
            serviceRunning = serviceRunning ?: bleManager.isRunning(),
            virtualGamepadActive = uhidActive,
            overlayEditing = overlayEditing ?: overlayEditor.isShowing(),
            dsuSubscribers = if (dsu.isRunning()) dsu.subscriberCount() else 0,
            shizuku = shizukuSnap,
            left = nextLeftSummary,
            right = nextRightSummary,
            config = cfg,
            activeProfileName = profileName,
            logs = cachedLogs,
        )
    }

    companion object {
        private const val MAX_LOG_ENTRIES = 120
        private const val TELEMETRY_INTERVAL_MS = 16L
        private const val SLOW_SYNC_INTERVAL_MS = 1000L

        @Volatile
        private var instance: BridgeRepository? = null

        fun get(context: Context): BridgeRepository {
            return instance ?: synchronized(this) {
                instance ?: BridgeRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
