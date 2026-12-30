package com.hyperion3.android.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.hyperion3.android.model.AppConfig
import com.hyperion3.android.model.AppLanguage
import com.hyperion3.android.model.BridgeUiState
import com.hyperion3.android.model.ColorMode
import com.hyperion3.android.model.GlassVariant
import com.hyperion3.android.model.LiveTelemetryState
import com.hyperion3.android.model.SideTelemetry
import com.hyperion3.android.model.UiTheme
import com.hyperion3.android.output.TouchProfilePresets
import com.hyperion3.android.protocol.ImuRaw
import com.hyperion3.android.protocol.Ns2Bit
import com.hyperion3.android.shizuku.ShizukuState
import com.hyperion3.android.shizuku.ShizukuStatus
import com.hyperion3.android.ui.theme.HyperionTheme
import kotlinx.coroutines.flow.MutableStateFlow

private fun mockUiState(
    uiTheme: UiTheme,
    colorMode: ColorMode,
    glassVariant: GlassVariant = GlassVariant.CLEAR,
    appLanguage: AppLanguage = AppLanguage.ZH,
): BridgeUiState = BridgeUiState(
    serviceRunning = true,
    virtualGamepadActive = true,
    dsuSubscribers = 1,
    shizuku = ShizukuStatus(
        installed = true,
        running = true,
        permissionGranted = true,
        serviceBound = true,
        uid = 2000,
        summary = "已授权并绑定注入服务 (UID 2000)",
        state = ShizukuState.BOUND,
    ),
    left = SideTelemetry(
        connected = true,
        address = "D4:F0:57:11:22:33",
        protocolLabel = "官方 Joy-Con 2 · 0x05",
        hz = 125.0f,
        batteryPct = 96,
        charging = false,
        hasImu = true,
    ),
    right = SideTelemetry(
        connected = true,
        address = "D4:F0:57:44:55:66",
        protocolLabel = "官方 Joy-Con 2 · 0x05",
        hz = 125.0f,
        batteryPct = 100,
        charging = true,
        hasImu = true,
    ),
    config = AppConfig(
        uiTheme = uiTheme,
        colorMode = colorMode,
        glassVariant = glassVariant,
        appLanguage = appLanguage,
    ),
    logs = listOf(
        "[17:20:01] [L] 连接成功！模式：官方 Joy-Con 2 · 0x05",
        "[17:20:02] [R] 连接成功！模式：官方 Joy-Con 2 · 0x05",
        "[17:20:03] [UHID] 内核级虚拟 Xbox 无线手柄已创建 (045E:02FD)",
    ),
)

@Composable
private fun PreviewHost(
    uiTheme: UiTheme,
    colorMode: ColorMode,
    glassVariant: GlassVariant = GlassVariant.CLEAR,
    initialTab: Int = 0,
    appLanguage: AppLanguage = AppLanguage.ZH,
) {
    val state = remember(uiTheme, colorMode, glassVariant, appLanguage) {
        mockUiState(uiTheme, colorMode, glassVariant, appLanguage)
    }
    val telemetry = remember {
        MutableStateFlow(
            LiveTelemetryState(
                left = state.left.copy(rawX = 2520, rawY = 2320, outX = 0.52f, outY = 0.30f, buttons = Ns2Bit.L or Ns2Bit.UP),
                right = state.right.copy(
                    rawX = 1850,
                    rawY = 2490,
                    outX = -0.22f,
                    outY = 0.49f,
                    buttons = Ns2Bit.A or Ns2Bit.ZR,
                    imu = ImuRaw(ax = 210, ay = -140, az = 4080, gx = 620, gy = -310, gz = 140),
                ),
            )
        )
    }
    val profiles = remember { TouchProfilePresets.builtInProfiles() }

    HyperionTheme(
        uiTheme = uiTheme,
        colorMode = colorMode,
        glassVariant = glassVariant,
        appLanguage = appLanguage,
    ) {
        MainScreenContent(
            uiState = state,
            telemetryFlow = telemetry,
            profiles = profiles,
            hasBlePermissions = true,
            hasOverlayPermission = true,
            onRequestBlePermissions = {},
            onRequestOverlayPermission = {},
            onToggleService = {},
            onUpdateConfig = {},
            onRecalibrateSticks = {},
            onRumbleTest = {},
            onToggleOverlayEditor = {},
            onLaunchShizuku = {},
            onRequestShizukuPermission = {},
            onRefreshStatus = {},
            onClearLogs = {},
            initialTab = initialTab,
        )
    }
}

@Preview(name = "Folded Liquid Glass Dark Clear", widthDp = 412, heightDp = 892)
@Composable
fun PreviewFoldedLiquidGlassDarkClear() {
    PreviewHost(UiTheme.LIQUID_GLASS, ColorMode.DARK, GlassVariant.CLEAR, initialTab = 0)
}

@Preview(name = "Folded Appearance Light Clear", widthDp = 412, heightDp = 892)
@Composable
fun PreviewFoldedAppearanceLightClear() {
    PreviewHost(UiTheme.LIQUID_GLASS, ColorMode.LIGHT, GlassVariant.CLEAR, initialTab = 3)
}

@Preview(name = "Unfolded Liquid Glass Dark Clear", widthDp = 880, heightDp = 760)
@Composable
fun PreviewUnfoldedLiquidGlassDarkClear() {
    PreviewHost(UiTheme.LIQUID_GLASS, ColorMode.DARK, GlassVariant.CLEAR, initialTab = 0)
}

@Preview(name = "Unfolded Steam Dark", widthDp = 880, heightDp = 760)
@Composable
fun PreviewUnfoldedSteamDark() {
    PreviewHost(UiTheme.STEAM, ColorMode.DARK, GlassVariant.CLEAR, initialTab = 0)
}

@Preview(name = "Folded English Appearance Light", widthDp = 412, heightDp = 892)
@Composable
fun PreviewFoldedEnglishAppearanceLight() {
    PreviewHost(UiTheme.LIQUID_GLASS, ColorMode.LIGHT, GlassVariant.CLEAR, initialTab = 3, appLanguage = AppLanguage.EN)
}

@Preview(name = "Unfolded English Steam Dark", widthDp = 880, heightDp = 760)
@Composable
fun PreviewUnfoldedEnglishSteamDark() {
    PreviewHost(UiTheme.STEAM, ColorMode.DARK, GlassVariant.CLEAR, initialTab = 0, appLanguage = AppLanguage.EN)
}
