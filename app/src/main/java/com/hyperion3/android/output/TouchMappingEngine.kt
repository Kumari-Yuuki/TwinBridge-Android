package com.hyperion3.android.output

import android.view.MotionEvent
import kotlin.math.abs
import kotlin.math.hypot

class TouchMappingEngine(
    private val injectTouch: (action: Int, pointerCount: Int, pointerIds: IntArray, xs: FloatArray, ys: FloatArray) -> Unit,
) {
    private data class ActivePointer(
        val id: Int,
        var x: Float,
        var y: Float,
    )

    private val active = ArrayList<ActivePointer>(10)
    private var leftStickDown = false
    private var rightStickDown = false
    private var camDown = false
    private var camX = 0f
    private var camY = 0f
    private var prevButtons = 0
    private var lastProfileId: String? = null

    @Synchronized
    fun reset() {
        while (active.isNotEmpty()) {
            val last = active.last()
            emitPointerUp(last.id)
        }
        leftStickDown = false
        rightStickDown = false
        camDown = false
        prevButtons = 0
    }

    @Synchronized
    fun update(
        profile: TouchProfile,
        widthPx: Int,
        heightPx: Int,
        lx: Float,
        ly: Float,
        rx: Float,
        ry: Float,
        buttons: Int,
        cameraSpeedPx: Float = 26f,
    ) {
        if (widthPx <= 0 || heightPx <= 0) return
        if (lastProfileId != null && lastProfileId != profile.id) {
            reset()
        }
        lastProfileId = profile.id
        val w = widthPx.toFloat()
        val h = heightPx.toFloat()
        val minDim = minOf(w, h)
        val widgets = profile.widgetsForScreen(widthPx, heightPx)

        // Single pass: process buttons and locate stick/camera widgets
        var lsWidget: TouchWidget? = null
        var rsWidget: TouchWidget? = null
        var camWidget: TouchWidget? = null
        for (idx in widgets.indices) {
            val widget = widgets[idx]
            when (widget.kind) {
                WidgetKind.BUTTON -> {
                    if (widget.buttonBit != 0) {
                        val pid = BUTTON_PID_BASE + idx
                        val isDown = (buttons and widget.buttonBit) != 0
                        val wasDown = (prevButtons and widget.buttonBit) != 0
                        val tx = widget.xNorm * w
                        val ty = widget.yNorm * h
                        if (isDown && !wasDown) {
                            emitPointerDown(pid, tx, ty)
                        } else if (!isDown && wasDown) {
                            emitPointerUp(pid)
                        }
                    }
                }
                WidgetKind.LEFT_STICK -> if (lsWidget == null) lsWidget = widget
                WidgetKind.RIGHT_STICK -> if (rsWidget == null) rsWidget = widget
                WidgetKind.RIGHT_CAMERA -> if (camWidget == null) camWidget = widget
            }
        }
        prevButtons = buttons

        // 2. Left stick drag
        if (lsWidget != null) {
            val mag = hypot(lx.toDouble(), ly.toDouble()).toFloat()
            val cx = lsWidget.xNorm * w
            val cy = lsWidget.yNorm * h
            val rad = lsWidget.radiusNorm * minDim
            if (mag > 0.02f) {
                val tx = (cx + lx * rad).coerceIn(8f, w - 8f)
                val ty = (cy - ly * rad).coerceIn(8f, h - 8f)
                if (!leftStickDown) {
                    emitPointerDown(LS_PID, cx, cy)
                    leftStickDown = true
                }
                setPointerPos(LS_PID, tx, ty)
            } else if (leftStickDown) {
                emitPointerUp(LS_PID)
                leftStickDown = false
            }
        } else if (leftStickDown) {
            emitPointerUp(LS_PID)
            leftStickDown = false
        }

        // 3. Right stick direct drag (MOBA etc.)
        if (rsWidget != null) {
            val mag = hypot(rx.toDouble(), ry.toDouble()).toFloat()
            val cx = rsWidget.xNorm * w
            val cy = rsWidget.yNorm * h
            val rad = rsWidget.radiusNorm * minDim
            if (mag > 0.02f) {
                val tx = (cx + rx * rad).coerceIn(8f, w - 8f)
                val ty = (cy - ry * rad).coerceIn(8f, h - 8f)
                if (!rightStickDown) {
                    emitPointerDown(RS_PID, cx, cy)
                    rightStickDown = true
                }
                setPointerPos(RS_PID, tx, ty)
            } else if (rightStickDown) {
                emitPointerUp(RS_PID)
                rightStickDown = false
            }
        } else if (rightStickDown) {
            emitPointerUp(RS_PID)
            rightStickDown = false
        }

        // 4. Right stick continuous camera pan with auto-recenter at boundary
        if (camWidget != null) {
            val mag = hypot(rx.toDouble(), ry.toDouble()).toFloat()
            val anchorX = camWidget.xNorm * w
            val anchorY = camWidget.yNorm * h
            if (mag > 0.02f) {
                if (!camDown) {
                    camX = anchorX
                    camY = anchorY
                    emitPointerDown(CAM_PID, camX, camY)
                    camDown = true
                }
                val nextX = camX + rx * cameraSpeedPx
                val nextY = camY - ry * cameraSpeedPx
                val nearEdge = nextX < w * 0.05f || nextX > w * 0.95f || nextY < h * 0.08f || nextY > h * 0.92f
                if (nearEdge) {
                    // Lift & re-anchor cleanly for continuous 360-degree camera rotation
                    emitPointerUp(CAM_PID)
                    camX = anchorX
                    camY = anchorY
                    emitPointerDown(CAM_PID, camX, camY)
                } else {
                    camX = nextX
                    camY = nextY
                    setPointerPos(CAM_PID, camX, camY)
                }
            } else if (camDown) {
                emitPointerUp(CAM_PID)
                camDown = false
            }
        } else if (camDown) {
            emitPointerUp(CAM_PID)
            camDown = false
        }

        // 5. Commit single batched MOVE if pointers remain active and moved
        if (active.isNotEmpty() && dirtyMove) {
            emitBatch(MotionEvent.ACTION_MOVE)
            dirtyMove = false
        }
    }

    private var dirtyMove = false

    private fun setPointerPos(pid: Int, x: Float, y: Float) {
        val p = active.firstOrNull { it.id == pid } ?: return
        if (abs(p.x - x) > 0.3f || abs(p.y - y) > 0.3f) {
            p.x = x
            p.y = y
            dirtyMove = true
        }
    }

    private fun emitPointerDown(pid: Int, x: Float, y: Float) {
        if (active.any { it.id == pid }) return
        active.add(ActivePointer(pid, x, y))
        if (active.size == 1) {
            emitBatch(MotionEvent.ACTION_DOWN)
        } else {
            val idx = active.size - 1
            val action = MotionEvent.ACTION_POINTER_DOWN or (idx shl MotionEvent.ACTION_POINTER_INDEX_SHIFT)
            emitBatch(action)
        }
    }

    private fun emitPointerUp(pid: Int) {
        val idx = active.indexOfFirst { it.id == pid }
        if (idx < 0) return
        if (active.size == 1) {
            emitBatch(MotionEvent.ACTION_UP)
            active.removeAt(0)
        } else {
            val action = MotionEvent.ACTION_POINTER_UP or (idx shl MotionEvent.ACTION_POINTER_INDEX_SHIFT)
            emitBatch(action)
            active.removeAt(idx)
        }
    }

    private fun emitBatch(action: Int) {
        val n = active.size
        if (n <= 0) return
        val ids = IntArray(n)
        val xs = FloatArray(n)
        val ys = FloatArray(n)
        for (i in 0 until n) {
            ids[i] = active[i].id
            xs[i] = active[i].x
            ys[i] = active[i].y
        }
        injectTouch(action, n, ids, xs, ys)
    }

    companion object {
        private const val LS_PID = 0
        private const val RS_PID = 1
        private const val CAM_PID = 2
        private const val BUTTON_PID_BASE = 3
    }
}
