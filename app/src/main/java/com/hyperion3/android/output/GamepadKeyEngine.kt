package com.hyperion3.android.output

import android.view.InputDevice
import android.view.KeyEvent
import com.hyperion3.android.protocol.Ns2Bit
import kotlin.math.abs

data class XboxHidState(
    val hidButtons: Int,
    val selectPressed: Boolean,
    val hatCode: Int,
    val lx: Float,
    val ly: Float,
    val rx: Float,
    val ry: Float,
    val lt: Float,
    val rt: Float,
)

class GamepadKeyEngine(
    private val injectKey: (action: Int, keyCode: Int, source: Int) -> Unit,
    private val injectJoystick: (lx: Float, ly: Float, rx: Float, ry: Float, lt: Float, rt: Float, hatX: Float, hatY: Float) -> Unit,
) {
    private var prevMask = 0
    private var hasAxes = false
    private var lastLxQ = 0
    private var lastLyQ = 0
    private var lastRxQ = 0
    private var lastRyQ = 0
    private var lastLt = 0f
    private var lastRt = 0f
    private var lastHatX = 0f
    private var lastHatY = 0f

    @Synchronized
    fun reset() {
        val old = prevMask
        if (old != 0) {
            for (i in KEY_CODES.indices) {
                if ((old and (1 shl i)) != 0) {
                    injectKey(KeyEvent.ACTION_UP, KEY_CODES[i], KEY_SOURCES[i])
                }
            }
        }
        prevMask = 0
        hasAxes = false
        injectJoystick(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
    }

    @Synchronized
    fun update(
        buttons: Int,
        lx: Float,
        ly: Float,
        rx: Float,
        ry: Float,
        nintendoLayout: Boolean,
        leftStickAsDpad: Boolean,
    ) {
        var nextMask = 0

        if (nintendoLayout) {
            if ((buttons and Ns2Bit.A) != 0) nextMask = nextMask or MASK_BTN_A
            if ((buttons and Ns2Bit.B) != 0) nextMask = nextMask or MASK_BTN_B
            if ((buttons and Ns2Bit.X) != 0) nextMask = nextMask or MASK_BTN_X
            if ((buttons and Ns2Bit.Y) != 0) nextMask = nextMask or MASK_BTN_Y
        } else {
            // Standard Xbox layout (South=A, East=B, West=X, North=Y)
            if ((buttons and Ns2Bit.B) != 0) nextMask = nextMask or MASK_BTN_A
            if ((buttons and Ns2Bit.A) != 0) nextMask = nextMask or MASK_BTN_B
            if ((buttons and Ns2Bit.Y) != 0) nextMask = nextMask or MASK_BTN_X
            if ((buttons and Ns2Bit.X) != 0) nextMask = nextMask or MASK_BTN_Y
        }

        if ((buttons and (Ns2Bit.L or Ns2Bit.SL_L)) != 0) nextMask = nextMask or MASK_L1
        if ((buttons and (Ns2Bit.R or Ns2Bit.SL_R)) != 0) nextMask = nextMask or MASK_R1
        if ((buttons and Ns2Bit.ZL) != 0) nextMask = nextMask or MASK_L2
        if ((buttons and Ns2Bit.ZR) != 0) nextMask = nextMask or MASK_R2
        if ((buttons and Ns2Bit.LS) != 0) nextMask = nextMask or MASK_THUMBL
        if ((buttons and Ns2Bit.RS) != 0) nextMask = nextMask or MASK_THUMBR
        if ((buttons and Ns2Bit.PLUS) != 0) nextMask = nextMask or MASK_START
        if ((buttons and Ns2Bit.MINUS) != 0) nextMask = nextMask or MASK_SELECT
        if ((buttons and Ns2Bit.HOME) != 0) nextMask = nextMask or MASK_MODE

        var up = (buttons and Ns2Bit.UP) != 0
        var down = (buttons and Ns2Bit.DOWN) != 0
        var left = (buttons and Ns2Bit.LEFT) != 0
        var right = (buttons and Ns2Bit.RIGHT) != 0

        if (leftStickAsDpad) {
            if (ly > 0.45f) up = true
            if (ly < -0.45f) down = true
            if (lx < -0.45f) left = true
            if (lx > 0.45f) right = true
        }

        if (up) nextMask = nextMask or MASK_DPAD_UP
        if (down) nextMask = nextMask or MASK_DPAD_DOWN
        if (left) nextMask = nextMask or MASK_DPAD_LEFT
        if (right) nextMask = nextMask or MASK_DPAD_RIGHT

        val released = prevMask and nextMask.inv()
        val pressed = nextMask and prevMask.inv()
        if (released != 0) {
            for (i in KEY_CODES.indices) {
                if ((released and (1 shl i)) != 0) {
                    injectKey(KeyEvent.ACTION_UP, KEY_CODES[i], KEY_SOURCES[i])
                }
            }
        }
        if (pressed != 0) {
            for (i in KEY_CODES.indices) {
                if ((pressed and (1 shl i)) != 0) {
                    injectKey(KeyEvent.ACTION_DOWN, KEY_CODES[i], KEY_SOURCES[i])
                }
            }
        }
        prevMask = nextMask

        val hatX = (if (right) 1f else 0f) - (if (left) 1f else 0f)
        val hatY = (if (down) 1f else 0f) - (if (up) 1f else 0f)
        val lt = if ((buttons and Ns2Bit.ZL) != 0) 1f else 0f
        val rt = if ((buttons and Ns2Bit.ZR) != 0) 1f else 0f
        // Android joystick Y axis is -1=UP, +1=DOWN
        val jLx = if (leftStickAsDpad) 0f else lx
        val jLy = if (leftStickAsDpad) 0f else -ly
        val jRx = rx
        val jRy = -ry

        val lxQ = (jLx * 200).toInt()
        val lyQ = (jLy * 200).toInt()
        val rxQ = (jRx * 200).toInt()
        val ryQ = (jRy * 200).toInt()
        val axesChanged = !hasAxes || lxQ != lastLxQ || lyQ != lastLyQ || rxQ != lastRxQ || ryQ != lastRyQ ||
            lt != lastLt || rt != lastRt || hatX != lastHatX || hatY != lastHatY
        val stickActive = abs(jLx) > 0.01f || abs(jLy) > 0.01f || abs(jRx) > 0.01f || abs(jRy) > 0.01f
        if (axesChanged || stickActive) {
            hasAxes = true
            lastLxQ = lxQ
            lastLyQ = lyQ
            lastRxQ = rxQ
            lastRyQ = ryQ
            lastLt = lt
            lastRt = rt
            lastHatX = hatX
            lastHatY = hatY
            injectJoystick(jLx, jLy, jRx, jRy, lt, rt, hatX, hatY)
        }
    }

    companion object {
        private val KEY_CODES = intArrayOf(
            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_BUTTON_X,
            KeyEvent.KEYCODE_BUTTON_Y,
            KeyEvent.KEYCODE_BUTTON_L1,
            KeyEvent.KEYCODE_BUTTON_R1,
            KeyEvent.KEYCODE_BUTTON_L2,
            KeyEvent.KEYCODE_BUTTON_R2,
            KeyEvent.KEYCODE_BUTTON_THUMBL,
            KeyEvent.KEYCODE_BUTTON_THUMBR,
            KeyEvent.KEYCODE_BUTTON_START,
            KeyEvent.KEYCODE_BUTTON_SELECT,
            KeyEvent.KEYCODE_BUTTON_MODE,
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
        )
        private val KEY_SOURCES = intArrayOf(
            InputDevice.SOURCE_GAMEPAD,
            InputDevice.SOURCE_GAMEPAD,
            InputDevice.SOURCE_GAMEPAD,
            InputDevice.SOURCE_GAMEPAD,
            InputDevice.SOURCE_GAMEPAD,
            InputDevice.SOURCE_GAMEPAD,
            InputDevice.SOURCE_GAMEPAD,
            InputDevice.SOURCE_GAMEPAD,
            InputDevice.SOURCE_GAMEPAD,
            InputDevice.SOURCE_GAMEPAD,
            InputDevice.SOURCE_GAMEPAD,
            InputDevice.SOURCE_GAMEPAD,
            InputDevice.SOURCE_GAMEPAD,
            InputDevice.SOURCE_DPAD,
            InputDevice.SOURCE_DPAD,
            InputDevice.SOURCE_DPAD,
            InputDevice.SOURCE_DPAD,
        )
        private const val MASK_BTN_A = 1 shl 0
        private const val MASK_BTN_B = 1 shl 1
        private const val MASK_BTN_X = 1 shl 2
        private const val MASK_BTN_Y = 1 shl 3
        private const val MASK_L1 = 1 shl 4
        private const val MASK_R1 = 1 shl 5
        private const val MASK_L2 = 1 shl 6
        private const val MASK_R2 = 1 shl 7
        private const val MASK_THUMBL = 1 shl 8
        private const val MASK_THUMBR = 1 shl 9
        private const val MASK_START = 1 shl 10
        private const val MASK_SELECT = 1 shl 11
        private const val MASK_MODE = 1 shl 12
        private const val MASK_DPAD_UP = 1 shl 13
        private const val MASK_DPAD_DOWN = 1 shl 14
        private const val MASK_DPAD_LEFT = 1 shl 15
        private const val MASK_DPAD_RIGHT = 1 shl 16

        /**
         * Packs Switch 2 inputs into Xbox One S BT HID bits matching
         * Android /system/usr/keylayout/Vendor_045e_Product_02fd.kl.
         */
        fun packXboxHidState(
            buttons: Int,
            lx: Float,
            ly: Float,
            rx: Float,
            ry: Float,
            nintendoLayout: Boolean,
            leftStickAsDpad: Boolean,
        ): XboxHidState {
            var hb = 0
            if (nintendoLayout) {
                if ((buttons and Ns2Bit.A) != 0) hb = hb or (1 shl 0)
                if ((buttons and Ns2Bit.B) != 0) hb = hb or (1 shl 1)
                if ((buttons and Ns2Bit.X) != 0) hb = hb or (1 shl 3)
                if ((buttons and Ns2Bit.Y) != 0) hb = hb or (1 shl 4)
            } else {
                if ((buttons and Ns2Bit.B) != 0) hb = hb or (1 shl 0) // A
                if ((buttons and Ns2Bit.A) != 0) hb = hb or (1 shl 1) // B
                if ((buttons and Ns2Bit.Y) != 0) hb = hb or (1 shl 3) // X
                if ((buttons and Ns2Bit.X) != 0) hb = hb or (1 shl 4) // Y
            }
            if ((buttons and (Ns2Bit.L or Ns2Bit.SL_L)) != 0) hb = hb or (1 shl 6)
            if ((buttons and (Ns2Bit.R or Ns2Bit.SL_R)) != 0) hb = hb or (1 shl 7)
            if ((buttons and Ns2Bit.PLUS) != 0) hb = hb or (1 shl 11)
            if ((buttons and Ns2Bit.HOME) != 0) hb = hb or (1 shl 12)
            if ((buttons and Ns2Bit.LS) != 0) hb = hb or (1 shl 13)
            if ((buttons and Ns2Bit.RS) != 0) hb = hb or (1 shl 14)

            val selectPressed = (buttons and Ns2Bit.MINUS) != 0

            var up = (buttons and Ns2Bit.UP) != 0
            var down = (buttons and Ns2Bit.DOWN) != 0
            var left = (buttons and Ns2Bit.LEFT) != 0
            var right = (buttons and Ns2Bit.RIGHT) != 0
            if (leftStickAsDpad) {
                if (ly > 0.45f) up = true
                if (ly < -0.45f) down = true
                if (lx < -0.45f) left = true
                if (lx > 0.45f) right = true
            }
            val hatCode = when {
                up && right -> 2
                right && down -> 4
                down && left -> 6
                left && up -> 8
                up -> 1
                right -> 3
                down -> 5
                left -> 7
                else -> 0
            }

            return XboxHidState(
                hidButtons = hb,
                selectPressed = selectPressed,
                hatCode = hatCode,
                lx = if (leftStickAsDpad) 0f else lx,
                ly = if (leftStickAsDpad) 0f else ly,
                rx = rx,
                ry = ry,
                lt = if ((buttons and Ns2Bit.ZL) != 0) 1f else 0f,
                rt = if ((buttons and Ns2Bit.ZR) != 0) 1f else 0f,
            )
        }
    }
}
