package com.hyperion3.android.model

import com.hyperion3.android.protocol.ImuRaw
import com.hyperion3.android.shizuku.ShizukuStatus
import java.util.Locale

enum class AppLanguage {
    SYSTEM,
    ZH,
    EN;

    fun resolve(systemLocale: Locale = Locale.getDefault()): AppLanguage = when (this) {
        SYSTEM -> if (systemLocale.language.equals("zh", ignoreCase = true)) ZH else EN
        ZH -> ZH
        EN -> EN
    }
}

enum class UiTheme(val shortLabel: String, val fullLabel: String) {
    LIQUID_GLASS("液态玻璃", "Apple 液态玻璃"),
    STEAM("Steam", "Steam 经典"),
}

enum class ColorMode(val shortLabel: String, val fullLabel: String) {
    LIGHT("浅色", "浅色模式"),
    DARK("深色", "深色模式"),
    SYSTEM("跟随系统", "跟随系统"),
}

enum class GlassVariant(val shortLabel: String, val fullLabel: String) {
    CLEAR("通透 (Clear)", "通透 (Clear)"),
    TINTED("柔和 (Tinted)", "柔和对比 (Tinted)"),
}

enum class OutputMode(val title: String, val subtitle: String) {
    SHIZUKU_GAMEPAD("Shizuku 虚拟原生手柄 (Xbox)", "内核 /dev/uhid 创建真实 Xbox 手柄：Azahar / melonDS / Winlator 与原生游戏即插即用"),
    SHIZUKU_TOUCH("Shizuku 触屏映射", "原生注入多点触控与右摇杆无限视角（兼容原神/鸣潮/FPS/MOBA）"),
    DSU_ONLY("仅 DSU 体感直通", "通过 127.0.0.1:26760 UDP 输出 6 轴陀螺仪与全按键给 Dolphin/Citra/Switch 模拟器"),
}

data class SideTelemetry(
    val connected: Boolean = false,
    val connecting: Boolean = false,
    val address: String = "",
    val protocolLabel: String = "",
    val hz: Float = 0f,
    val batteryPct: Int = -1,
    val charging: Boolean = false,
    val rawX: Int = 2048,
    val rawY: Int = 2048,
    val outX: Float = 0f,
    val outY: Float = 0f,
    val buttons: Int = 0,
    val imu: ImuRaw = ImuRaw(),
    val hasImu: Boolean = false,
)

data class LiveTelemetryState(
    val left: SideTelemetry = SideTelemetry(),
    val right: SideTelemetry = SideTelemetry(),
)

data class AppConfig(
    val outputMode: OutputMode = OutputMode.SHIZUKU_GAMEPAD,
    val dsuEnabled: Boolean = true,
    val enableRumble: Boolean = true,
    val physTravel: Float = 900f,
    val deadzone: Float = 0.02f,
    val responseCurve: Float = 1.0f,
    val nintendoLayout: Boolean = false,
    val leftStickAsDpad: Boolean = false,
    val activeProfileId: String = "action_rpg",
    val cameraSpeedPx: Float = 26f,
    val uiTheme: UiTheme = UiTheme.LIQUID_GLASS,
    val colorMode: ColorMode = ColorMode.DARK,
    val glassVariant: GlassVariant = GlassVariant.CLEAR,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
)

data class BridgeUiState(
    val serviceRunning: Boolean = false,
    val virtualGamepadActive: Boolean = false,
    val overlayEditing: Boolean = false,
    val dsuSubscribers: Int = 0,
    val shizuku: ShizukuStatus = ShizukuStatus(),
    val left: SideTelemetry = SideTelemetry(),
    val right: SideTelemetry = SideTelemetry(),
    val config: AppConfig = AppConfig(),
    val activeProfileName: String = "开放世界 / 动作手游",
    val logs: List<String> = emptyList(),
)
