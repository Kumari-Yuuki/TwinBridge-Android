package com.hyperion3.android.output

import com.hyperion3.android.i18n.AppLocaleHolder
import com.hyperion3.android.protocol.ImuRaw
import com.hyperion3.android.protocol.Ns2Bit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.CRC32
import kotlin.math.roundToInt

class DsuUdpServer(
    private val port: Int = DEFAULT_PORT,
    private val onLog: (String) -> Unit = {},
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    private var socket: DatagramSocket? = null
    private var recvJob: Job? = null
    private val subscribers = ConcurrentHashMap<SocketAddress, Long>()
    private val packetCounter = AtomicInteger(0)
    private val sendLock = Any()
    private val padBuf = ByteArray(100)
    private val padBb: ByteBuffer = ByteBuffer.wrap(padBuf).order(ByteOrder.LITTLE_ENDIAN)
    private val padCrc = CRC32()
    private val padPkt = DatagramPacket(padBuf, padBuf.size)

    @Volatile
    private var running = false

    fun start() {
        if (running) return
        running = true
        recvJob = scope.launch {
            var sock: DatagramSocket? = null
            try {
                sock = DatagramSocket(port, InetAddress.getByName("127.0.0.1"))
                sock.soTimeout = 1000
                socket = sock
                onLog("${AppLocaleHolder.currentStrings().logDsuListeningPrefix}$port")
                val buf = ByteArray(512)
                while (running && isActive) {
                    val pkt = DatagramPacket(buf, buf.size)
                    try {
                        sock.receive(pkt)
                        handleIncoming(pkt.address, pkt.port, pkt.data, pkt.length, sock)
                    } catch (_: java.net.SocketTimeoutException) {
                    }
                }
            } catch (t: Throwable) {
                onLog("${AppLocaleHolder.currentStrings().logDsuErrorPrefix}${t.message}")
            } finally {
                if (sock != null && socket === sock) {
                    socket = null
                    running = false
                }
                runCatching { sock?.close() }
            }
        }
    }

    fun stop() {
        running = false
        recvJob?.cancel()
        recvJob = null
        subscribers.clear()
        socket?.close()
        socket = null
    }

    fun isRunning(): Boolean = running

    fun subscriberCount(): Int {
        val now = System.currentTimeMillis()
        subscribers.entries.removeIf { it.value < now }
        return subscribers.size
    }

    private fun handleIncoming(
        addr: InetAddress,
        srcPort: Int,
        data: ByteArray,
        len: Int,
        sock: DatagramSocket,
    ) {
        if (len < 20) return
        if (data[0] != 'D'.code.toByte() || data[1] != 'S'.code.toByte() ||
            data[2] != 'U'.code.toByte() || data[3] != 'C'.code.toByte()
        ) {
            return
        }
        val bb = ByteBuffer.wrap(data, 0, len).order(ByteOrder.LITTLE_ENDIAN)
        val msgType = bb.getInt(16)
        val remote = java.net.InetSocketAddress(addr, srcPort)

        when (msgType) {
            0x100000 -> {
                val resp = buildHeaderedPacket(0x100000, 4) { p ->
                    p.putShort(PROTOCOL_VERSION.toShort())
                    p.putShort(0)
                }
                sock.send(DatagramPacket(resp, resp.size, remote))
            }
            0x100001 -> {
                if (len < 24) return
                val count = bb.getInt(20).coerceIn(0, 4)
                for (i in 0 until count) {
                    if (24 + i >= len) break
                    val slot = data[24 + i].toInt() and 0xFF
                    val resp = buildHeaderedPacket(0x100001, 12) { p ->
                        p.put(slot.toByte())
                        p.put(if (slot == 0) 2.toByte() else 0.toByte())
                        p.put(2.toByte())
                        p.put(2.toByte())
                        p.put(DEFAULT_MAC)
                        p.put(if (slot == 0) 0x05.toByte() else 0x00.toByte())
                        p.put(0.toByte())
                    }
                    sock.send(DatagramPacket(resp, resp.size, remote))
                }
            }
            0x100002 -> {
                subscribers[remote] = System.currentTimeMillis() + 5000L
            }
        }
    }

    fun publishState(
        connected: Boolean,
        buttons: Int,
        lx: Float,
        ly: Float,
        rx: Float,
        ry: Float,
        imu: ImuRaw,
        batteryPct: Int,
        charging: Boolean,
        timestampUs: Long,
    ) {
        val sock = socket ?: return
        if (!running || subscribers.isEmpty()) return

        val nowMs = System.currentTimeMillis()
        val pktNum = packetCounter.incrementAndGet()
        synchronized(sendLock) {
            fillPadDataPacket(
                buf = padBuf,
                bb = padBb,
                crc = padCrc,
                connected = connected,
                packetNumber = pktNum,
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
            val it = subscribers.entries.iterator()
            while (it.hasNext()) {
                val (remote, expiry) = it.next()
                if (expiry < nowMs) {
                    it.remove()
                    continue
                }
                try {
                    padPkt.socketAddress = remote
                    sock.send(padPkt)
                } catch (_: Throwable) {
                }
            }
        }
    }

    companion object {
        const val DEFAULT_PORT = 26760
        private const val PROTOCOL_VERSION = 1001
        private const val SERVER_ID = 0x48595033
        private val DEFAULT_MAC = byteArrayOf(0x98.toByte(), 0xB6.toByte(), 0x1C, 0x04, 0xE1.toByte(), 0xD0.toByte())

        private fun buildHeaderedPacket(msgType: Int, extraPayloadLen: Int, writer: (ByteBuffer) -> Unit): ByteArray {
            val totalLen = 20 + extraPayloadLen
            val payloadLenAfterHeader = 4 + extraPayloadLen
            val buf = ByteArray(totalLen)
            val bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN)
            buf[0] = 'D'.code.toByte()
            buf[1] = 'S'.code.toByte()
            buf[2] = 'U'.code.toByte()
            buf[3] = 'S'.code.toByte()
            bb.putShort(4, PROTOCOL_VERSION.toShort())
            bb.putShort(6, payloadLenAfterHeader.toShort())
            bb.putInt(8, 0)
            bb.putInt(12, SERVER_ID)
            bb.putInt(16, msgType)
            bb.position(20)
            writer(bb)
            val crc = CRC32().apply { update(buf) }.value.toInt()
            bb.putInt(8, crc)
            return buf
        }

        private fun fillPadDataPacket(
            buf: ByteArray,
            bb: ByteBuffer,
            crc: CRC32,
            connected: Boolean,
            packetNumber: Int,
            buttons: Int,
            lx: Float,
            ly: Float,
            rx: Float,
            ry: Float,
            imu: ImuRaw,
            batteryPct: Int,
            charging: Boolean,
            timestampUs: Long,
        ) {
            buf[0] = 'D'.code.toByte()
            buf[1] = 'S'.code.toByte()
            buf[2] = 'U'.code.toByte()
            buf[3] = 'S'.code.toByte()
            bb.putShort(4, PROTOCOL_VERSION.toShort())
            bb.putShort(6, 84.toShort())
            bb.putInt(8, 0)
            bb.putInt(12, SERVER_ID)
            bb.putInt(16, 0x100002)
            bb.position(20)
            bb.put(0.toByte()) // slot 0
            bb.put(if (connected) 2.toByte() else 0.toByte())
            bb.put(2.toByte()) // model: full gyro DS4
            bb.put(2.toByte()) // connection: BT
            bb.put(DEFAULT_MAC)
            val batCode = when {
                charging -> 0xEE
                batteryPct < 0 -> 0x05
                batteryPct >= 85 -> 0x05
                batteryPct >= 60 -> 0x04
                batteryPct >= 35 -> 0x03
                batteryPct >= 15 -> 0x02
                else -> 0x01
            }
            bb.put(batCode.toByte())
            bb.put(if (connected) 1.toByte() else 0.toByte()) // isActive
            bb.putInt(packetNumber)

            var b1 = 0
            if ((buttons and Ns2Bit.MINUS) != 0) b1 = b1 or (1 shl 0)
            if ((buttons and Ns2Bit.LS) != 0) b1 = b1 or (1 shl 1)
            if ((buttons and Ns2Bit.RS) != 0) b1 = b1 or (1 shl 2)
            if ((buttons and Ns2Bit.PLUS) != 0) b1 = b1 or (1 shl 3)
            if ((buttons and Ns2Bit.UP) != 0) b1 = b1 or (1 shl 4)
            if ((buttons and Ns2Bit.RIGHT) != 0) b1 = b1 or (1 shl 5)
            if ((buttons and Ns2Bit.DOWN) != 0) b1 = b1 or (1 shl 6)
            if ((buttons and Ns2Bit.LEFT) != 0) b1 = b1 or (1 shl 7)

            var b2 = 0
            if ((buttons and Ns2Bit.ZL) != 0) b2 = b2 or (1 shl 0)
            if ((buttons and Ns2Bit.ZR) != 0) b2 = b2 or (1 shl 1)
            if ((buttons and Ns2Bit.L) != 0) b2 = b2 or (1 shl 2)
            if ((buttons and Ns2Bit.R) != 0) b2 = b2 or (1 shl 3)
            if ((buttons and Ns2Bit.X) != 0) b2 = b2 or (1 shl 4)
            if ((buttons and Ns2Bit.A) != 0) b2 = b2 or (1 shl 5)
            if ((buttons and Ns2Bit.B) != 0) b2 = b2 or (1 shl 6)
            if ((buttons and Ns2Bit.Y) != 0) b2 = b2 or (1 shl 7)

            bb.put(b1.toByte())
            bb.put(b2.toByte())
            bb.put(if ((buttons and Ns2Bit.HOME) != 0) 1.toByte() else 0.toByte())
            bb.put(if ((buttons and Ns2Bit.CAPTURE) != 0) 1.toByte() else 0.toByte())

            fun stickU8(v: Float): Byte = (128 + (v.coerceIn(-1f, 1f) * 127f).roundToInt()).coerceIn(0, 255).toByte()
            bb.put(stickU8(lx))
            bb.put(stickU8(ly))
            bb.put(stickU8(rx))
            bb.put(stickU8(ry))

            bb.put(if ((buttons and Ns2Bit.LEFT) != 0) 255.toByte() else 0)
            bb.put(if ((buttons and Ns2Bit.DOWN) != 0) 255.toByte() else 0)
            bb.put(if ((buttons and Ns2Bit.RIGHT) != 0) 255.toByte() else 0)
            bb.put(if ((buttons and Ns2Bit.UP) != 0) 255.toByte() else 0)
            bb.put(if ((buttons and Ns2Bit.Y) != 0) 255.toByte() else 0)
            bb.put(if ((buttons and Ns2Bit.B) != 0) 255.toByte() else 0)
            bb.put(if ((buttons and Ns2Bit.A) != 0) 255.toByte() else 0)
            bb.put(if ((buttons and Ns2Bit.X) != 0) 255.toByte() else 0)
            bb.put(if ((buttons and Ns2Bit.R) != 0) 255.toByte() else 0)
            bb.put(if ((buttons and Ns2Bit.L) != 0) 255.toByte() else 0)
            bb.put(if ((buttons and Ns2Bit.ZR) != 0) 255.toByte() else 0)
            bb.put(if ((buttons and Ns2Bit.ZL) != 0) 255.toByte() else 0)

            // Two unused touch slots (12 bytes)
            for (i in 0 until 12) bb.put(0)

            bb.putLong(timestampUs)
            bb.putFloat(imu.ax / 4096f)
            bb.putFloat(imu.ay / 4096f)
            bb.putFloat(imu.az / 4096f)
            bb.putFloat(imu.gx / 16.384f)
            bb.putFloat(imu.gy / 16.384f)
            bb.putFloat(imu.gz / 16.384f)

            crc.reset()
            crc.update(buf)
            bb.putInt(8, crc.value.toInt())
        }

        fun buildPadDataPacket(
            connected: Boolean,
            packetNumber: Int,
            buttons: Int,
            lx: Float,
            ly: Float,
            rx: Float,
            ry: Float,
            imu: ImuRaw,
            batteryPct: Int,
            charging: Boolean,
            timestampUs: Long,
        ): ByteArray {
            val buf = ByteArray(100)
            val bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN)
            fillPadDataPacket(buf, bb, CRC32(), connected, packetNumber, buttons, lx, ly, rx, ry, imu, batteryPct, charging, timestampUs)
            return buf
        }
    }
}
