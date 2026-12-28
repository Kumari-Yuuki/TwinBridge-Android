package com.hyperion3.android.output

import com.hyperion3.android.model.AppConfig
import com.hyperion3.android.model.OutputMode
import com.hyperion3.android.protocol.HdRumble2
import com.hyperion3.android.protocol.ImuRaw

/**
 * Pure Kotlin routing layer dispatching merged L/R controller state to the active output
 * backend (Shizuku kernel UHID Xbox gamepad, Shizuku key/joystick fallback, multi-touch
 * mapper, and concurrent DSU UDP 6-axis motion server).
 */
class OutputRouter(
    private val touchEngine: TouchMappingEngine,
    private val gamepadEngine: GamepadKeyEngine,
    private val screenBoundsProvider: () -> Pair<Int, Int>,
    private val profileProvider: (String) -> TouchProfile,
    private val uhidActiveProvider: () -> Boolean,
    private val uhidUpdate: (XboxHidState) -> Unit,
    private val uhidStop: () -> Unit,
    private val rumblePoll: () -> Int,
    private val rumbleSend: (side: String, frame17: ByteArray) -> Unit,
    private val dsuPublish: (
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
    ) -> Unit,
    private val uhidDispatch: ((packed: XboxHidState, pollRumble: Boolean) -> Int)? = null,
) {
    fun onModeChanged(nextMode: OutputMode) {
        if (nextMode != OutputMode.SHIZUKU_TOUCH) {
            touchEngine.reset()
        }
        if (nextMode != OutputMode.SHIZUKU_GAMEPAD) {
            gamepadEngine.reset()
            uhidStop()
        }
    }

    fun resetAll(stopVirtualGamepad: Boolean = false) {
        touchEngine.reset()
        gamepadEngine.reset()
        if (stopVirtualGamepad) {
            uhidStop()
        }
    }

    fun dispatch(
        config: AppConfig,
        anyConnected: Boolean,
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
        when (config.outputMode) {
            OutputMode.SHIZUKU_TOUCH -> {
                val (widthPx, heightPx) = screenBoundsProvider()
                val profile = profileProvider(config.activeProfileId)
                touchEngine.update(
                    profile = profile,
                    widthPx = widthPx,
                    heightPx = heightPx,
                    lx = lx,
                    ly = ly,
                    rx = rx,
                    ry = ry,
                    buttons = buttons,
                    cameraSpeedPx = config.cameraSpeedPx,
                )
            }
            OutputMode.SHIZUKU_GAMEPAD -> {
                if (uhidDispatch != null) {
                    val packed = GamepadKeyEngine.packXboxHidState(
                        buttons = buttons,
                        lx = lx,
                        ly = ly,
                        rx = rx,
                        ry = ry,
                        nintendoLayout = config.nintendoLayout,
                        leftStickAsDpad = config.leftStickAsDpad,
                    )
                    val res = uhidDispatch.invoke(packed, config.enableRumble)
                    if (res == -2) {
                        gamepadEngine.update(
                            buttons = buttons,
                            lx = lx,
                            ly = ly,
                            rx = rx,
                            ry = ry,
                            nintendoLayout = config.nintendoLayout,
                            leftStickAsDpad = config.leftStickAsDpad,
                        )
                    } else if (config.enableRumble && res >= 0) {
                        forwardRumbleCue(res)
                    }
                } else if (uhidActiveProvider()) {
                    val packed = GamepadKeyEngine.packXboxHidState(
                        buttons = buttons,
                        lx = lx,
                        ly = ly,
                        rx = rx,
                        ry = ry,
                        nintendoLayout = config.nintendoLayout,
                        leftStickAsDpad = config.leftStickAsDpad,
                    )
                    uhidUpdate(packed)
                    if (config.enableRumble) {
                        forwardRumbleCue(rumblePoll())
                    }
                } else {
                    gamepadEngine.update(
                        buttons = buttons,
                        lx = lx,
                        ly = ly,
                        rx = rx,
                        ry = ry,
                        nintendoLayout = config.nintendoLayout,
                        leftStickAsDpad = config.leftStickAsDpad,
                    )
                }
            }
            OutputMode.DSU_ONLY -> Unit
        }

        if (config.dsuEnabled) {
            dsuPublish(anyConnected, buttons, lx, ly, rx, ry, imu, batteryPct, charging, timestampUs)
        }
    }

    private fun forwardRumbleCue(packedRumble: Int) {
        if (packedRumble == 0) {
            val neutral = HdRumble2.buildNeutralFrame()
            rumbleSend("L", neutral)
            rumbleSend("R", neutral)
        } else if (packedRumble > 0) {
            val strong = ((packedRumble ushr 8) and 0xFF) * 257f
            val weak = (packedRumble and 0xFF) * 257f
            rumbleSend("L", HdRumble2.buildSolidFrame(HdRumble2.encodeJc2(weak * 0.35f, strong)))
            rumbleSend("R", HdRumble2.buildSolidFrame(HdRumble2.encodeJc2(weak, strong * 0.35f)))
        }
    }
}
