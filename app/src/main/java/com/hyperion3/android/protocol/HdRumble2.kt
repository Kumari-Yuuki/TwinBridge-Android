package com.hyperion3.android.protocol

import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt

object HdRumble2 {
    const val JC2_RUMBLE_MAX = 29000
    const val JC2_HF_FREQ = 0x187
    const val JC2_LF_FREQ = 0x112
    const val FRAME_LEN = 17

    private val seq = AtomicInteger(0)

    fun encodeJc2(
        hfAmp16: Float,
        lfAmp16: Float,
        hfFreq: Int = JC2_HF_FREQ,
        lfFreq: Int = JC2_LF_FREQ,
    ): ByteArray {
        val hf = (hfAmp16.coerceIn(0f, 65535f) * JC2_RUMBLE_MAX / 65535f).roundToInt()
        val lf = (lfAmp16.coerceIn(0f, 65535f) * JC2_RUMBLE_MAX / 65535f).roundToInt()
        val hfF = hfFreq and 0x3FF
        val lfF = lfFreq and 0x3FF
        return byteArrayOf(
            (hfF and 0xFF).toByte(),
            (((hf ushr 4) and 0xFC) or ((hfF ushr 8) and 0x03)).toByte(),
            (((hf ushr 12) and 0xFF) or ((lfF shl 4) and 0xF0)).toByte(),
            ((lf and 0xC0) or ((lfF ushr 4) and 0x3F)).toByte(),
            ((lf ushr 8) and 0xFF).toByte(),
        )
    }

    fun neutralJc2(): ByteArray = encodeJc2(0f, 0f)

    fun buildFrame3Sub(sub0: ByteArray, sub1: ByteArray, sub2: ByteArray): ByteArray {
        val s = seq.getAndUpdate { (it + 1) and 0x0F } and 0x0F
        val out = ByteArray(FRAME_LEN)
        out[0] = 0x00
        out[1] = (0x50 or s).toByte()
        sub0.copyInto(out, destinationOffset = 2, startIndex = 0, endIndex = minOf(5, sub0.size))
        sub1.copyInto(out, destinationOffset = 7, startIndex = 0, endIndex = minOf(5, sub1.size))
        sub2.copyInto(out, destinationOffset = 12, startIndex = 0, endIndex = minOf(5, sub2.size))
        return out
    }

    fun buildSolidFrame(sub: ByteArray): ByteArray = buildFrame3Sub(sub, sub, sub)

    fun buildLeftPulse(): ByteArray {
        val s0 = encodeJc2(0.45f * 65535f, 0.85f * 65535f, JC2_HF_FREQ, 0x108)
        val s1 = encodeJc2(0.25f * 65535f, 0.70f * 65535f, JC2_HF_FREQ, 0x102)
        val s2 = encodeJc2(0.15f * 65535f, 0.50f * 65535f, JC2_HF_FREQ, JC2_LF_FREQ)
        return buildFrame3Sub(s0, s1, s2)
    }

    fun buildRightPulse(): ByteArray {
        val s0 = encodeJc2(0.85f * 65535f, 0.40f * 65535f, 0x19B, JC2_LF_FREQ)
        val s1 = encodeJc2(0.70f * 65535f, 0.25f * 65535f, 0x18B, JC2_LF_FREQ)
        val s2 = encodeJc2(0.50f * 65535f, 0.15f * 65535f, JC2_HF_FREQ, JC2_LF_FREQ)
        return buildFrame3Sub(s0, s1, s2)
    }

    fun buildClickCue(): ByteArray {
        val hi = encodeJc2(0.72f * 65535f, 0.25f * 65535f, 0x1AB, 0x120)
        val n = neutralJc2()
        return buildFrame3Sub(hi, n, n)
    }

    fun buildNeutralFrame(): ByteArray = buildSolidFrame(neutralJc2())
}
