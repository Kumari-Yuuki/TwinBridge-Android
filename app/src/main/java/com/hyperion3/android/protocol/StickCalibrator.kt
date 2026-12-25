package com.hyperion3.android.protocol

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class StickCalibrator(
    var physTravel: Float = 900f,
    var deadzone: Float = 0.02f,
    var gamma: Float = 1.0f,
) {
    private data class SideCenter(
        var cx: Float = 2048f,
        var cy: Float = 2048f,
        var locked: Boolean = false,
    )

    private val centers = mapOf(
        "L" to SideCenter(),
        "R" to SideCenter(),
    )

    fun resetSide(side: String) {
        val c = centers[if (side.uppercase().startsWith("L")) "L" else "R"] ?: return
        c.cx = 2048f
        c.cy = 2048f
        c.locked = false
    }

    fun resetAll() {
        resetSide("L")
        resetSide("R")
    }

    fun normalize(side: String, rawX: Int, rawY: Int): Pair<Float, Float> {
        val key = if (side.uppercase().startsWith("L")) "L" else "R"
        val c = centers[key]!!
        if (!c.locked) {
            if (rawX in 1800..2300 && rawY in 1800..2300) {
                c.cx = rawX.toFloat()
                c.cy = rawY.toFloat()
            }
            c.locked = true
        }

        val span = max(200f, physTravel)
        val dz = deadzone.coerceIn(0f, 0.4f)
        val g = gamma.coerceIn(0.2f, 3.0f)

        val nx = (rawX - c.cx) / span
        val ny = (rawY - c.cy) / span
        val r = hypot(nx.toDouble(), ny.toDouble()).toFloat()
        if (r <= dz || r < 1e-6f) {
            return 0f to 0f
        }

        val rClamped = min(1f, r)
        var scaledR = (rClamped - dz) / max(1e-5f, 1f - dz)
        if (g != 1f) {
            scaledR = scaledR.toDouble().pow(g.toDouble()).toFloat()
        }
        val ux = nx / r
        val uy = ny / r
        return (ux * scaledR).coerceIn(-1f, 1f) to (uy * scaledR).coerceIn(-1f, 1f)
    }
}
