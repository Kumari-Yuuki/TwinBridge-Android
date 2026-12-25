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
    private var prevPressed = HashSet<Int>()
    private var lastAxesSig: String = ""

    @Synchronized
    fun reset() {
        for (kc in prevPressed.toList()) {
            injectKey(KeyEvent.ACTION_UP, kc, InputDevice.SOURCE_GAMEPAD)
        }
        prevPressed.clear()
        injectJoystick(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
        lastAxesSig = ""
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
        val nextPressed = HashSet<Int>(16)

        fun addIf(bit: Int, keyCode: Int) {
            if ((buttons and bit) != 0) nextPressed.add(keyCode)
        }

        if (nintendoLayout) {
            addIf(Ns2Bit.A, KeyEvent.KEYCODE_BUTTON_A)
            addIf(Ns2Bit.B, KeyEvent.KEYCODE_BUTTON_B)
            addIf(Ns2Bit.X, KeyEvent.KEYCODE_BUTTON_X)
            addIf(Ns2Bit.Y, KeyEvent.KEYCODE_BUTTON_Y)
        } else {
            // Standard Xbox layout (South=A, East=B, West=X, North=Y)
            addIf(Ns2Bit.B, KeyEvent.KEYCODE_BUTTON_A)
            addIf(Ns2Bit.A, KeyEvent.KEYCODE_BUTTON_B)
            addIf(Ns2Bit.Y, KeyEvent.KEYCODE_BUTTON_X)
            addIf(Ns2Bit.X, KeyEvent.KEYCODE_BUTTON_Y)
        }

        addIf(Ns2Bit.L or Ns2Bit.SL_L, KeyEvent.KEYCODE_BUTTON_L1)
        addIf(Ns2Bit.R or Ns2Bit.SL_R, KeyEvent.KEYCODE_BUTTON_R1)
        addIf(Ns2Bit.ZL, KeyEvent.KEYCODE_BUTTON_L2)
        addIf(Ns2Bit.ZR, KeyEvent.KEYCODE_BUTTON_R2)
        addIf(Ns2Bit.LS, KeyEvent.KEYCODE_BUTTON_THUMBL)
        addIf(Ns2Bit.RS, KeyEvent.KEYCODE_BUTTON_THUMBR)
        addIf(Ns2Bit.PLUS, KeyEvent.KEYCODE_BUTTON_START)
        addIf(Ns2Bit.MINUS, KeyEvent.KEYCODE_BUTTON_SELECT)
        addIf(Ns2Bit.HOME, KeyEvent.KEYCODE_BUTTON_MODE)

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

        if (up) nextPressed.add(KeyEvent.KEYCODE_DPAD_UP)
        if (down) nextPressed.add(KeyEvent.KEYCODE_DPAD_DOWN)
        if (left) nextPressed.add(KeyEvent.KEYCODE_DPAD_LEFT)
        if (right) nextPressed.add(KeyEvent.KEYCODE_DPAD_RIGHT)

        for (kc in prevPressed) {
            if (!nextPressed.contains(kc)) {
                val src = if (kc in DPAD_KEYS) InputDevice.SOURCE_DPAD else InputDevice.SOURCE_GAMEPAD
                injectKey(KeyEvent.ACTION_UP, kc, src)
            }
        }
        for (kc in nextPressed) {
            if (!prevPressed.contains(kc)) {
                val src = if (kc in DPAD_KEYS) InputDevice.SOURCE_DPAD else InputDevice.SOURCE_GAMEPAD
                injectKey(KeyEvent.ACTION_DOWN, kc, src)
            }
        }
        prevPressed = nextPressed

        val hatX = (if (right) 1f else 0f) - (if (left) 1f else 0f)
        val hatY = (if (down) 1f else 0f) - (if (up) 1f else 0f)
        val lt = if ((buttons and Ns2Bit.ZL) != 0) 1f else 0f
        val rt = if ((buttons and Ns2Bit.ZR) != 0) 1f else 0f
        // Android joystick Y axis is -1=UP, +1=DOWN
        val jLx = if (leftStickAsDpad) 0f else lx
        val jLy = if (leftStickAsDpad) 0f else -ly
        val jRx = rx
        val jRy = -ry

        val sig = "${(jLx * 200).toInt()},${(jLy * 200).toInt()},${(jRx * 200).toInt()},${(jRy * 200).toInt()},$lt,$rt,$hatX,$hatY"
        if (sig != lastAxesSig || abs(jLx) > 0.01f || abs(jRx) > 0.01f) {
            lastAxesSig = sig
            injectJoystick(jLx, jLy, jRx, jRy, lt, rt, hatX, hatY)
        }
    }

    companion object {
        private val DPAD_KEYS = setOf(
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
        )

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
