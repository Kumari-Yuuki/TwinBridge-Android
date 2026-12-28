package com.hyperion3.android.shizuku

import android.annotation.SuppressLint
import android.hardware.input.InputManager
import android.os.SystemClock
import android.system.Os
import android.view.InputDevice
import android.view.InputEvent
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.annotation.Keep
import java.lang.reflect.Method
import kotlin.system.exitProcess

@Keep
class InputInjectorService() : IInputInjector.Stub() {
    @Volatile
    private var inputManagerObj: Any? = null

    @Volatile
    private var injectMethod: Method? = null

    @Volatile
    private var initAttempted = false

    private val injectLock = Any()

    @Volatile
    private var touchDownTimeMs: Long = 0L

    private val touchProps = Array(MAX_POINTERS) {
        MotionEvent.PointerProperties().apply {
            toolType = MotionEvent.TOOL_TYPE_FINGER
        }
    }
    private val touchCoords = Array(MAX_POINTERS) {
        MotionEvent.PointerCoords().apply {
            pressure = 1.0f
            size = 1.0f
        }
    }
    private val joyProps = arrayOf(
        MotionEvent.PointerProperties().apply {
            id = 0
            toolType = MotionEvent.TOOL_TYPE_UNKNOWN
        }
    )
    private val joyCoords = arrayOf(MotionEvent.PointerCoords())
    private val uhidGamepad = UhidXboxGamepad()

    init {
        initInjector()
    }

    @SuppressLint("PrivateApi", "DiscouragedPrivateApi")
    private fun initInjector() {
        initAttempted = true
        try {
            // Android 14/15 moved getInstance()/injectInputEvent to InputManagerGlobal
            val imgClass = Class.forName("android.hardware.input.InputManagerGlobal")
            val getInstance = imgClass.getMethod("getInstance")
            val instance = getInstance.invoke(null)
            val method = imgClass.getMethod(
                "injectInputEvent",
                InputEvent::class.java,
                Int::class.javaPrimitiveType,
            )
            inputManagerObj = instance
            injectMethod = method
            return
        } catch (_: Throwable) {
        }

        try {
            val imClass = InputManager::class.java
            val getInstance = imClass.getMethod("getInstance")
            val instance = getInstance.invoke(null)
            val method = imClass.getMethod(
                "injectInputEvent",
                InputEvent::class.java,
                Int::class.javaPrimitiveType,
            )
            inputManagerObj = instance
            injectMethod = method
        } catch (_: Throwable) {
        }
    }

    private fun ensureInjector(): Boolean {
        if (inputManagerObj != null && injectMethod != null) return true
        synchronized(injectLock) {
            if (!initAttempted) {
                initInjector()
            }
            return inputManagerObj != null && injectMethod != null
        }
    }

    override fun ping(): Boolean = ensureInjector()

    override fun getUid(): Int = Os.getuid()

    override fun injectKey(action: Int, keyCode: Int, source: Int) {
        if (!ensureInjector()) return
        val now = SystemClock.uptimeMillis()
        val ev = KeyEvent(
            now,
            now,
            action,
            keyCode,
            0,
            0,
            KeyCharacterMap.VIRTUAL_KEYBOARD,
            0,
            0,
            source,
        )
        try {
            injectMethod?.invoke(inputManagerObj, ev, INJECT_MODE_ASYNC)
        } catch (_: Throwable) {
        }
    }

    override fun injectTouch(
        action: Int,
        pointerCount: Int,
        pointerIds: IntArray,
        xs: FloatArray,
        ys: FloatArray,
    ) {
        if (!ensureInjector() || pointerCount <= 0) return
        val n = minOf(pointerCount, pointerIds.size, xs.size, ys.size, MAX_POINTERS)
        if (n <= 0) return

        synchronized(injectLock) {
            val now = SystemClock.uptimeMillis()
            val masked = action and MotionEvent.ACTION_MASK
            if (masked == MotionEvent.ACTION_DOWN || touchDownTimeMs <= 0L) {
                touchDownTimeMs = now
            }

            for (idx in 0 until n) {
                touchProps[idx].id = pointerIds[idx]
                touchCoords[idx].x = xs[idx]
                touchCoords[idx].y = ys[idx]
            }

            val ev = MotionEvent.obtain(
                touchDownTimeMs,
                now,
                action,
                n,
                touchProps,
                touchCoords,
                0,
                0,
                1.0f,
                1.0f,
                0,
                0,
                InputDevice.SOURCE_TOUCHSCREEN,
                0,
            ) ?: return
            try {
                injectMethod?.invoke(inputManagerObj, ev, INJECT_MODE_ASYNC)
            } catch (_: Throwable) {
            } finally {
                ev.recycle()
                if (masked == MotionEvent.ACTION_UP || masked == MotionEvent.ACTION_CANCEL) {
                    touchDownTimeMs = 0L
                }
            }
        }
    }

    override fun injectJoystick(
        lx: Float,
        ly: Float,
        rx: Float,
        ry: Float,
        lt: Float,
        rt: Float,
        hatX: Float,
        hatY: Float,
    ) {
        if (!ensureInjector()) return
        synchronized(injectLock) {
            val now = SystemClock.uptimeMillis()
            val jc = joyCoords[0]
            jc.setAxisValue(MotionEvent.AXIS_X, lx)
            jc.setAxisValue(MotionEvent.AXIS_Y, ly)
            jc.setAxisValue(MotionEvent.AXIS_Z, rx)
            jc.setAxisValue(MotionEvent.AXIS_RZ, ry)
            jc.setAxisValue(MotionEvent.AXIS_LTRIGGER, lt)
            jc.setAxisValue(MotionEvent.AXIS_RTRIGGER, rt)
            jc.setAxisValue(MotionEvent.AXIS_BRAKE, lt)
            jc.setAxisValue(MotionEvent.AXIS_GAS, rt)
            jc.setAxisValue(MotionEvent.AXIS_HAT_X, hatX)
            jc.setAxisValue(MotionEvent.AXIS_HAT_Y, hatY)

            val ev = MotionEvent.obtain(
                now,
                now,
                MotionEvent.ACTION_MOVE,
                1,
                joyProps,
                joyCoords,
                0,
                0,
                1.0f,
                1.0f,
                0,
                0,
                InputDevice.SOURCE_JOYSTICK,
                0,
            ) ?: return
            try {
                injectMethod?.invoke(inputManagerObj, ev, INJECT_MODE_ASYNC)
            } catch (_: Throwable) {
            } finally {
                ev.recycle()
            }
        }
    }

    override fun startVirtualGamepad(): Boolean = uhidGamepad.start()

    override fun stopVirtualGamepad() {
        uhidGamepad.stop()
    }

    override fun isVirtualGamepadActive(): Boolean = uhidGamepad.isActive()

    override fun getLastError(): String = uhidGamepad.lastError

    override fun updateVirtualGamepad(
        hidButtons: Int,
        selectPressed: Boolean,
        lx: Float,
        ly: Float,
        rx: Float,
        ry: Float,
        lt: Float,
        rt: Float,
        hatCode: Int,
    ) {
        uhidGamepad.update(hidButtons, selectPressed, lx, ly, rx, ry, lt, rt, hatCode)
    }

    override fun updateVirtualGamepadAndPollRumble(
        hidButtons: Int,
        selectPressed: Boolean,
        lx: Float,
        ly: Float,
        rx: Float,
        ry: Float,
        lt: Float,
        rt: Float,
        hatCode: Int,
        pollRumble: Boolean,
    ): Int = uhidGamepad.updateAndPollRumble(
        hidButtons,
        selectPressed,
        lx,
        ly,
        rx,
        ry,
        lt,
        rt,
        hatCode,
        pollRumble,
    )

    override fun pollRumble(): Int = uhidGamepad.pollRumble()

    override fun destroy() {
        uhidGamepad.stop()
        exitProcess(0)
    }

    companion object {
        private const val INJECT_MODE_ASYNC = 0
        private const val MAX_POINTERS = 10
    }
}
