package com.hyperion3.android.protocol

import java.util.UUID
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

object Jc2Uuid {
    const val NINTENDO_BLE_MFG_ID = 0x0553
    const val NINTENDO_VID = 0x057E
    const val PID_JOYCON2_R = 0x2066
    const val PID_JOYCON2_L = 0x2067

    val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    val INIT_CHAR_UUID: UUID = UUID.fromString("00c5af5d-1964-4e30-8f51-1956f96bd282")
    val RATE_DESC_UUID: UUID = UUID.fromString("679d5510-5a24-4dee-9557-95df80486ecb")
    val CMD_WRITE_UUID: UUID = UUID.fromString("649d4ac9-8eb7-4e6c-af44-1ea54fe5f005")
    val CMD_RESP_1_UUID: UUID = UUID.fromString("c765a961-d9d8-4d36-a20a-5315b111836a")
    val OTHER_NOTIFY_1_UUID: UUID = UUID.fromString("d3bd69d2-841c-4241-ab15-f86f406d2a80")
    val OTHER_NOTIFY_2_UUID: UUID = UUID.fromString("ab7de9be-89fe-49ad-828f-118f09df7fde")
    val REPORT_05_UUID: UUID = UUID.fromString("ab7de9be-89fe-49ad-828f-118f09df7fd2")

    data class SideUuids(
        val report: UUID,
        val vib: UUID,
        val vibCmd: UUID,
        val resp2: UUID,
    )

    val LEFT = SideUuids(
        report = UUID.fromString("cc1bbbb5-7354-4d32-a716-a81cb241a32a"),
        vib = UUID.fromString("289326cb-a471-485d-a8f4-240c14f18241"),
        vibCmd = UUID.fromString("ce49a830-dced-48ae-931e-c8cf88aadbea"),
        resp2 = UUID.fromString("63a3810f-aec7-474b-9010-3d52403cb996"),
    )

    val RIGHT = SideUuids(
        report = UUID.fromString("d5a9e01e-2ffc-4cca-b20c-8b67142bf442"),
        vib = UUID.fromString("fa19b0fb-cd1f-46a7-84a1-bbb09e00c149"),
        vibCmd = UUID.fromString("65a724b3-f1e7-4a61-8078-a342376b27ff"),
        resp2 = UUID.fromString("640ca58e-0e88-410c-a7f3-426faf2b690b"),
    )

    fun forSide(side: String): SideUuids = if (side == "L") LEFT else RIGHT
}

object Ns2Bit {
    const val B = 1 shl 0
    const val A = 1 shl 1
    const val Y = 1 shl 2
    const val X = 1 shl 3
    const val R = 1 shl 4
    const val ZR = 1 shl 5
    const val PLUS = 1 shl 6
    const val RS = 1 shl 7

    const val DOWN = 1 shl 8
    const val RIGHT = 1 shl 9
    const val LEFT = 1 shl 10
    const val UP = 1 shl 11
    const val L = 1 shl 12
    const val ZL = 1 shl 13
    const val MINUS = 1 shl 14
    const val LS = 1 shl 15

    const val HOME = 1 shl 16
    const val CAPTURE = 1 shl 17
    const val C = 1 shl 18
    const val SL_L = 1 shl 19
    const val SR_L = 1 shl 20
    const val SL_R = 1 shl 21
    const val SR_R = 1 shl 22
    const val GL = 1 shl 23
    const val GR = 1 shl 24
}

data class ImuRaw(
    val ax: Int = 0,
    val ay: Int = 0,
    val az: Int = 4096,
    val gx: Int = 0,
    val gy: Int = 0,
    val gz: Int = 0,
)

data class ParsedSideFrame(
    val side: String,
    val buttons: Int,
    val rawX: Int,
    val rawY: Int,
    val imuRaw: ImuRaw = ImuRaw(),
    val hasImu: Boolean = false,
    val batteryPct: Int = -1,
    val charging: Boolean = false,
    val reportType: String = "0x07",
    val mouseDx: Int = 0,
    val mouseDy: Int = 0,
    val mouseLift: Int = 0,
)

class QuatMotionDecoder {
    private var lastQuat: DoubleArray? = null

    fun reset() {
        lastQuat = null
    }

    fun decode(motionBytes: ByteArray, offset: Int = 0): Pair<Boolean, ImuRaw> {
        if (motionBytes.size - offset < 30) {
            return false to ImuRaw()
        }
        fun b(i: Int): Int = motionBytes[offset + i].toInt() and 0xFF
        fun i32le(i: Int): Int =
            b(i) or (b(i + 1) shl 8) or (b(i + 2) shl 16) or (b(i + 3) shl 24)

        val delta = (b(1) ushr 4) or (b(2) shl 4)
        val rawAx = clamp16((i32le(0x10) / 65536.0).roundToInt())
        val rawAy = clamp16((i32le(0x14) / 65536.0).roundToInt())
        val rawAz = clamp16((i32le(0x18) / 65536.0).roundToInt())

        val qi = b(4) and 0x03
        val sw = QUAT_SWIZ[qi]
        val q = DoubleArray(4)
        q[sw[0]] = 0x1FFFFFF.toDouble()
        q[sw[1]] = ((b(5) ushr 1) or (b(6) shl 7) or (b(7) shl 15) or ((b(8) and 0x03) shl 23)).toDouble()
        q[sw[2]] = (b(9) or (b(10) shl 8) or (b(11) shl 16) or ((b(12) and 0x01) shl 24)).toDouble()
        q[sw[3]] = ((b(12) ushr 7) or (b(13) shl 1) or (b(14) shl 9) or (b(15) shl 17)).toDouble()

        for (idx in 0 until 4) {
            q[idx] = q[idx] / 0x1FFFFFF.toDouble() * 2.0 - 1.0
        }
        if (q[0] < 0.0) {
            q[0] = -q[0]
            q[1] = -q[1]
            q[2] = -q[2]
            q[3] = -q[3]
        }

        val norm = sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2] + q[3] * q[3])
        if (norm < 1e-9) {
            return true to ImuRaw(rawAx, rawAy, rawAz, 0, 0, 0)
        }
        val inv = 1.0 / norm
        q[0] *= inv
        q[1] *= inv
        q[2] *= inv
        q[3] *= inv

        var rawGx = 0
        var rawGy = 0
        var rawGz = 0
        val lq = lastQuat
        if (lq != null && delta in 1..200) {
            var dq0 = +q[0] * lq[0] + q[1] * lq[1] + q[2] * lq[2] + q[3] * lq[3]
            var dq1 = +q[1] * lq[0] - q[0] * lq[1] - q[2] * lq[3] + q[3] * lq[2]
            var dq2 = -q[0] * lq[2] + q[1] * lq[3] + q[2] * lq[0] - q[3] * lq[1]
            var dq3 = -q[0] * lq[3] - q[1] * lq[2] + q[2] * lq[1] + q[3] * lq[0]

            if (dq0 < 0.0) {
                dq0 = -dq0
                dq1 = -dq1
                dq2 = -dq2
                dq3 = -dq3
            }

            val g0Rad = atan2(2.0 * (dq0 * dq3 + dq1 * dq2), 1.0 - 2.0 * (dq2 * dq2 + dq3 * dq3))
            val g1Rad = -atan2(2.0 * (dq0 * dq1 + dq2 * dq3), 1.0 - 2.0 * (dq1 * dq1 + dq2 * dq2))
            val g2Rad = asin(max(-1.0, min(1.0, 2.0 * (dq0 * dq2 - dq1 * dq3))))

            val rate = 800.0 / delta.toDouble()
            val g0Dps = Math.toDegrees(g0Rad * rate)
            val g1Dps = Math.toDegrees(g1Rad * rate)
            val g2Dps = Math.toDegrees(g2Rad * rate)

            rawGx = clamp16((+g0Dps * 16.384).roundToInt())
            rawGy = clamp16((-g2Dps * 16.384).roundToInt())
            rawGz = clamp16((+g1Dps * 16.384).roundToInt())
        }

        lastQuat = q
        return true to ImuRaw(rawAx, rawAy, rawAz, rawGx, rawGy, rawGz)
    }

    companion object {
        private val QUAT_SWIZ = arrayOf(
            intArrayOf(1, 2, 3, 0),
            intArrayOf(2, 3, 0, 1),
            intArrayOf(3, 0, 1, 2),
            intArrayOf(0, 1, 2, 3),
        )

        private fun clamp16(v: Int): Int = when {
            v > 32767 -> 32767
            v < -32767 -> -32767
            else -> v
        }
    }
}

object Jc2Parser {
    fun unpackStick12Bit(data: ByteArray, offset: Int): Pair<Int, Int> {
        if (data.size - offset < 3) return 2048 to 2048
        val b0 = data[offset].toInt() and 0xFF
        val b1 = data[offset + 1].toInt() and 0xFF
        val b2 = data[offset + 2].toInt() and 0xFF
        val x = b0 or ((b1 and 0x0F) shl 8)
        val y = (b1 ushr 4) or (b2 shl 4)
        return x to y
    }

    fun decodePowerByte(powerByte: Byte): Pair<Int, Boolean> {
        val power = powerByte.toInt() and 0xFF
        val charging = (power and 0x02) != 0
        val level = min(9, (power ushr 2) and 0x0F)
        val pct = min(100, (level * 100.0 / 9.0).roundToInt())
        return pct to charging
    }

    private fun s16le(data: ByteArray, offset: Int): Int {
        val lo = data[offset].toInt() and 0xFF
        val hi = data[offset + 1].toInt() and 0xFF
        return ((lo or (hi shl 8)).toShort()).toInt()
    }

    private fun u16le(data: ByteArray, offset: Int): Int {
        val lo = data[offset].toInt() and 0xFF
        val hi = data[offset + 1].toInt() and 0xFF
        return lo or (hi shl 8)
    }

    fun parseReport05(
        data: ByteArray,
        side: String,
        prevMouse: Pair<Int, Int>? = null,
    ): ParsedSideFrame? {
        if (data.size < 16) return null
        val b4 = data[4].toInt() and 0xFF
        val b5 = data[5].toInt() and 0xFF
        val b6 = data[6].toInt() and 0xFF
        val b7 = data[7].toInt() and 0xFF
        var btns = 0

        val stickOffset = if (side == "L") {
            if ((b6 and 0x01) != 0) btns = btns or Ns2Bit.DOWN
            if ((b6 and 0x02) != 0) btns = btns or Ns2Bit.UP
            if ((b6 and 0x04) != 0) btns = btns or Ns2Bit.RIGHT
            if ((b6 and 0x08) != 0) btns = btns or Ns2Bit.LEFT
            if ((b6 and 0x10) != 0) btns = btns or Ns2Bit.SR_L
            if ((b6 and 0x20) != 0) btns = btns or Ns2Bit.SL_L
            if ((b6 and 0x40) != 0) btns = btns or Ns2Bit.L
            if ((b6 and 0x80) != 0) btns = btns or Ns2Bit.ZL

            if ((b5 and 0x01) != 0) btns = btns or Ns2Bit.MINUS
            if ((b5 and 0x08) != 0) btns = btns or Ns2Bit.LS
            if ((b5 and 0x20) != 0) btns = btns or Ns2Bit.CAPTURE
            10
        } else {
            if ((b4 and 0x01) != 0) btns = btns or Ns2Bit.Y
            if ((b4 and 0x02) != 0) btns = btns or Ns2Bit.X
            if ((b4 and 0x04) != 0) btns = btns or Ns2Bit.B
            if ((b4 and 0x08) != 0) btns = btns or Ns2Bit.A
            if ((b4 and 0x10) != 0) btns = btns or Ns2Bit.SR_R
            if ((b4 and 0x20) != 0) btns = btns or Ns2Bit.SL_R
            if ((b4 and 0x40) != 0) btns = btns or Ns2Bit.R
            if ((b4 and 0x80) != 0) btns = btns or Ns2Bit.ZR

            if ((b5 and 0x02) != 0) btns = btns or Ns2Bit.PLUS
            if ((b5 and 0x04) != 0) btns = btns or Ns2Bit.RS
            if ((b5 and 0x10) != 0) btns = btns or Ns2Bit.HOME
            if ((b5 and 0x40) != 0) btns = btns or Ns2Bit.C
            13
        }

        if ((b7 and 0x02) != 0) btns = btns or Ns2Bit.GL
        if ((b7 and 0x01) != 0) btns = btns or Ns2Bit.GR

        val (rawX, rawY) = unpackStick12Bit(data, stickOffset)

        var mouseDx = 0
        var mouseDy = 0
        var mouseLift = 0
        if (data.size >= 24) {
            val mx = u16le(data, 16)
            val my = u16le(data, 18)
            val rough = u16le(data, 20)
            val dist = u16le(data, 22)
            if (dist in 1..999 && rough < 4000) {
                mouseLift = 0
                if (prevMouse != null) {
                    val dx = ((mx - prevMouse.first + 0x8000) and 0xFFFF) - 0x8000
                    val dy = ((my - prevMouse.second + 0x8000) and 0xFFFF) - 0x8000
                    if (kotlin.math.abs(dx) <= 2048 && kotlin.math.abs(dy) <= 2048) {
                        mouseDx = dx
                        mouseDy = dy
                    }
                }
            } else {
                mouseLift = 1
            }
        }

        var batteryPct = -1
        var charging = false
        if (data.size >= 34) {
            val mv = u16le(data, 31)
            if (mv in 2500..4500) {
                batteryPct = (((mv - 3400) * 100f) / (4150f - 3400f)).roundToInt().coerceIn(0, 100)
            }
            charging = (data[33].toInt() and 0xFF) >= 0x10
        }

        var hasImu = false
        var imu = ImuRaw()
        if (data.size >= 60) {
            val ax = s16le(data, 48)
            val ay = s16le(data, 50)
            val az = s16le(data, 52)
            val gx = s16le(data, 54)
            val gy = s16le(data, 56)
            val gz = s16le(data, 58)
            hasImu = (ax != 0 || ay != 0 || az != 0 || gx != 0 || gy != 0 || gz != 0)
            if (hasImu) {
                imu = ImuRaw(ax = ax, ay = ay, az = az, gx = gx, gy = gy, gz = gz)
            }
        }

        return ParsedSideFrame(
            side = if (side == "L") "L" else "R",
            buttons = btns,
            rawX = rawX,
            rawY = rawY,
            imuRaw = imu,
            hasImu = hasImu,
            batteryPct = batteryPct,
            charging = charging,
            reportType = "0x05",
            mouseDx = mouseDx,
            mouseDy = mouseDy,
            mouseLift = mouseLift,
        )
    }

    fun parseReport07Left(data: ByteArray, motionDecoder: QuatMotionDecoder? = null): ParsedSideFrame? {
        if (data.size < 8) return null
        val (batteryPct, charging) = decodePowerByte(data[1])
        val b0 = data[2].toInt() and 0xFF
        val b1 = data[3].toInt() and 0xFF
        var btns = 0
        if ((b0 and 0x01) != 0) btns = btns or Ns2Bit.DOWN
        if ((b0 and 0x02) != 0) btns = btns or Ns2Bit.RIGHT
        if ((b0 and 0x04) != 0) btns = btns or Ns2Bit.LEFT
        if ((b0 and 0x08) != 0) btns = btns or Ns2Bit.UP
        if ((b0 and 0x10) != 0) btns = btns or Ns2Bit.L
        if ((b0 and 0x20) != 0) btns = btns or Ns2Bit.ZL
        if ((b0 and 0x40) != 0) btns = btns or Ns2Bit.MINUS
        if ((b0 and 0x80) != 0) btns = btns or Ns2Bit.LS

        if ((b1 and 0x01) != 0) btns = btns or Ns2Bit.CAPTURE
        if ((b1 and 0x04) != 0) btns = btns or Ns2Bit.GL
        if ((b1 and 0x40) != 0) btns = btns or Ns2Bit.SR_L
        if ((b1 and 0x80) != 0) btns = btns or Ns2Bit.SL_L

        val (rawX, rawY) = unpackStick12Bit(data, 5)
        var mdx = 0
        var mdy = 0
        var mlift = 0
        if (data.size >= 14) {
            val dx = s16le(data, 9)
            val dy = s16le(data, 11)
            if (kotlin.math.abs(dx) <= 2048 && kotlin.math.abs(dy) <= 2048) {
                mdx = dx
                mdy = dy
            }
            mlift = data[13].toInt() and 0xFF
        }

        var hasImu = false
        var imu = ImuRaw()
        if (motionDecoder != null && data.size >= 15 + 30 && (data[0x0E].toInt() and 0xFF) == 30) {
            val res = motionDecoder.decode(data, 0x0F)
            hasImu = res.first
            imu = res.second
        }

        return ParsedSideFrame(
            side = "L",
            buttons = btns,
            rawX = rawX,
            rawY = rawY,
            imuRaw = imu,
            hasImu = hasImu,
            batteryPct = batteryPct,
            charging = charging,
            reportType = "0x07",
            mouseDx = mdx,
            mouseDy = mdy,
            mouseLift = mlift,
        )
    }

    fun parseReport08Right(data: ByteArray, motionDecoder: QuatMotionDecoder? = null): ParsedSideFrame? {
        if (data.size < 8) return null
        val (batteryPct, charging) = decodePowerByte(data[1])
        val b0 = data[2].toInt() and 0xFF
        val b1 = data[3].toInt() and 0xFF
        var btns = 0
        if ((b0 and 0x01) != 0) btns = btns or Ns2Bit.B
        if ((b0 and 0x02) != 0) btns = btns or Ns2Bit.A
        if ((b0 and 0x04) != 0) btns = btns or Ns2Bit.Y
        if ((b0 and 0x08) != 0) btns = btns or Ns2Bit.X
        if ((b0 and 0x10) != 0) btns = btns or Ns2Bit.R
        if ((b0 and 0x20) != 0) btns = btns or Ns2Bit.ZR
        if ((b0 and 0x40) != 0) btns = btns or Ns2Bit.PLUS
        if ((b0 and 0x80) != 0) btns = btns or Ns2Bit.RS

        if ((b1 and 0x01) != 0) btns = btns or Ns2Bit.HOME
        if ((b1 and 0x04) != 0) btns = btns or Ns2Bit.GR
        if ((b1 and 0x10) != 0) btns = btns or Ns2Bit.C
        if ((b1 and 0x40) != 0) btns = btns or Ns2Bit.SR_R
        if ((b1 and 0x80) != 0) btns = btns or Ns2Bit.SL_R

        val (rawX, rawY) = unpackStick12Bit(data, 5)
        var mdx = 0
        var mdy = 0
        var mlift = 0
        if (data.size >= 14) {
            val dx = s16le(data, 9)
            val dy = s16le(data, 11)
            if (kotlin.math.abs(dx) <= 2048 && kotlin.math.abs(dy) <= 2048) {
                mdx = dx
                mdy = dy
            }
            mlift = data[13].toInt() and 0xFF
        }

        var hasImu = false
        var imu = ImuRaw()
        if (motionDecoder != null && data.size >= 16 + 30 && (data[0x0F].toInt() and 0xFF) == 30) {
            val res = motionDecoder.decode(data, 0x10)
            hasImu = res.first
            imu = res.second
        }

        return ParsedSideFrame(
            side = "R",
            buttons = btns,
            rawX = rawX,
            rawY = rawY,
            imuRaw = imu,
            hasImu = hasImu,
            batteryPct = batteryPct,
            charging = charging,
            reportType = "0x08",
            mouseDx = mdx,
            mouseDy = mdy,
            mouseLift = mlift,
        )
    }

    /**
     * Official Switch 2 Joy-Con 2 init commands over handle 0x0014 (CMD_WRITE_UUID).
     * Uses 8-byte header + payload with NO 17-byte zero prefix.
     * Intentionally omits 0x15 Bluetooth pairing commands so console pairing is preserved.
     */
    private fun buildCmd14Packet(cmdId: Int, subId: Int, payload: ByteArray = ByteArray(0)): ByteArray {
        val buf = ByteArray(8 + payload.size)
        buf[0] = cmdId.toByte()
        buf[1] = 0x91.toByte()
        buf[2] = 0x01
        buf[3] = subId.toByte()
        buf[4] = 0x00
        buf[5] = payload.size.toByte()
        buf[6] = 0x00
        buf[7] = 0x00
        payload.copyInto(buf, destinationOffset = 8)
        return buf
    }

    /**
     * Official Switch 2 Joy-Con 2 init commands over handle 0x0014 (CMD_WRITE_UUID).
     * Uses 8-byte header + payload with NO 17-byte zero prefix, and full 0x37 feature mask
     * so official Joy-Con 2 6-axis IMU & optical mouse sensor activate reliably.
     * Intentionally omits 0x15 Bluetooth pairing commands so console pairing is preserved.
     */
    fun buildOfficialCmd14InitCommands(): List<ByteArray> {
        return listOf(
            buildCmd14Packet(0x09, 0x07, byteArrayOf(0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00)), // Player 1 LED
            buildCmd14Packet(0x0C, 0x02, byteArrayOf(0x37, 0x00, 0x00, 0x00)), // Init official feature flags (Motion + Mouse + 0x20)
            buildCmd14Packet(0x0C, 0x04, byteArrayOf(0x37, 0x00, 0x00, 0x00)), // Enable official feature flags
            buildCmd14Packet(0x0A, 0x02, byteArrayOf(0x03, 0x00, 0x00, 0x00)), // Connection haptic preset
        )
    }

    /**
     * Self-healing 0x0C (0x37) re-enable sequence when official Joy-Con 2 streams all-zero IMU bytes.
     */
    fun buildOfficialImuEnableCommands(): List<ByteArray> {
        return listOf(
            buildCmd14Packet(0x0C, 0x02, byteArrayOf(0x37, 0x00, 0x00, 0x00)),
            buildCmd14Packet(0x0C, 0x04, byteArrayOf(0x37, 0x00, 0x00, 0x00)),
        )
    }

    /**
     * Match CMD_RESP_1_UUID notification against an expected (cmdId, subId) command.
     * Returns "ack", "reject" (00000000 busy/not-ready response), or null if unrelated.
     */
    fun classifyCmd14Response(resp: ByteArray, expectedCmdId: Int, expectedSubId: Int?): String? {
        if (resp.size < 2) return null
        val b0 = resp[0].toInt() and 0xFF
        val b1 = resp[1].toInt() and 0xFF
        if (b0 == expectedCmdId && b1 == 0x01) {
            if (expectedSubId == null || resp.size < 4 || (resp[3].toInt() and 0xFF) == expectedSubId) {
                return "ack"
            }
        }
        if (resp.size >= 4 &&
            resp[0] == 0.toByte() &&
            resp[1] == 0.toByte() &&
            resp[2] == 0.toByte() &&
            resp[3] == 0.toByte()
        ) {
            return "reject"
        }
        return null
    }

    /**
     * Standard 9 Switch 2 init packets over handle 0x0016 (vibCmd).
     * Intentionally omits 0x15 Bluetooth pairing commands so console pairing is preserved.
     */
    fun buildSwitch2InitCommands(): List<ByteArray> {
        fun cmd(cmdId: Int, subId: Int, payload: ByteArray = ByteArray(0)): ByteArray {
            val buf = ByteArray(17 + 8 + payload.size)
            buf[17] = cmdId.toByte()
            buf[18] = 0x91.toByte()
            buf[19] = 0x01
            buf[20] = subId.toByte()
            buf[21] = 0x00
            buf[22] = payload.size.toByte()
            buf[23] = 0x00
            buf[24] = 0x00
            payload.copyInto(buf, destinationOffset = 25)
            return buf
        }
        return listOf(
            cmd(0x07, 0x01),
            cmd(0x10, 0x01),
            cmd(0x16, 0x01),
            cmd(0x0A, 0x02, byteArrayOf(0x03, 0x00, 0x00, 0x00)),
            cmd(0x09, 0x07, byteArrayOf(0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00)),
            cmd(0x0C, 0x02, byteArrayOf(0x37, 0x00, 0x00, 0x00)),
            cmd(0x11, 0x03),
            cmd(0x11, 0x01),
            cmd(0x0C, 0x04, byteArrayOf(0x37, 0x00, 0x00, 0x00)),
        )
    }

    fun parseManufacturerSide(mfgData: ByteArray?): String? {
        if (mfgData == null || mfgData.size < 7) return null
        val vid = (mfgData[3].toInt() and 0xFF) or ((mfgData[4].toInt() and 0xFF) shl 8)
        val pid = (mfgData[5].toInt() and 0xFF) or ((mfgData[6].toInt() and 0xFF) shl 8)
        if (vid != Jc2Uuid.NINTENDO_VID) return null
        return when (pid) {
            Jc2Uuid.PID_JOYCON2_L -> "L"
            Jc2Uuid.PID_JOYCON2_R -> "R"
            else -> null
        }
    }
}
