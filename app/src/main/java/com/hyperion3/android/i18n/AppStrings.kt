package com.hyperion3.android.i18n

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.hyperion3.android.model.AppLanguage
import com.hyperion3.android.model.ColorMode
import com.hyperion3.android.model.GlassVariant
import com.hyperion3.android.model.OutputMode
import com.hyperion3.android.model.UiTheme
import com.hyperion3.android.shizuku.ShizukuState
import com.hyperion3.android.shizuku.ShizukuStatus
import java.util.Locale

/**
 * Zero-restart in-memory bilingual string catalog (Simplified Chinese & English).
 * Follows official Nintendo Switch 2 / Xbox / Valve Steam / Apple Liquid Glass / Shizuku terms
 * and always presents explicit language options using native endonyms (no country flags).
 */
@Immutable
data class AppStrings(
    val language: AppLanguage,

    // Navigation destinations
    val navOverviewShort: String,
    val navOverviewWide: String,
    val navInputShort: String,
    val navInputWide: String,
    val navCalibrationShort: String,
    val navCalibrationWide: String,
    val navAppearanceShort: String,
    val navAppearanceWide: String,
    val navDiagnosticsShort: String,
    val navDiagnosticsWide: String,
    val railSubtitleSteam: String,

    // Header banner
    val headerTitle: String,
    val headerSubtitleWide: String,
    val headerSubtitleCompact: String,
    val statusDualReady: String,
    val statusSingleSide: String,
    val statusWaitingWake: String,
    val statusStopped: String,
    val cdToggleLight: String,
    val cdToggleDark: String,
    val cdToggleLanguage: String,

    // Theme & appearance tokens
    val themeGlassShort: String,
    val themeGlassFull: String,
    val themeSteamShort: String,
    val themeSteamFull: String,
    val modeLightShort: String,
    val modeLightFull: String,
    val modeDarkShort: String,
    val modeDarkFull: String,
    val modeSystemShort: String,
    val modeSystemFull: String,
    val glassClearShort: String,
    val glassClearFull: String,
    val glassTintedShort: String,
    val glassTintedFull: String,
    val langSystemOption: String,

    // Overview screen
    val leftControllerTitle: String,
    val rightControllerTitle: String,
    val sideConnected: String,
    val sideConnecting: String,
    val sideWaiting: String,
    val protocolOfficial05: String,
    val protocolCompatible0708: String,
    val batteryAndRateFormat: String,
    val coreServiceTitle: String,
    val coreServiceSubtitle: String,
    val btnGrantBleAndNotif: String,
    val btnStopBridge: String,
    val btnStartBridge: String,
    val shizukuStatusPrefix: String,
    val virtualXboxActiveHint: String,
    val btnOpenShizuku: String,
    val btnReconnectInjector: String,
    val btnAuthorizeShizuku: String,
    val outputModeCardTitle: String,
    val outputModeCardSubtitle: String,
    val modeXboxTitle: String,
    val modeXboxSubtitle: String,
    val modeTouchTitle: String,
    val modeTouchSubtitle: String,
    val modeDsuTitle: String,
    val modeDsuSubtitle: String,
    val dsuSwitchTitle: String,
    val dsuSwitchSubtitlePrefix: String,
    val btnGrantOverlay: String,
    val btnCloseOverlayEditor: String,
    val btnOpenOverlayEditorPrefix: String,

    // Input test screen
    val stickScopeTitle: String,
    val stickScopeSubtitle: String,
    val leftStickLabel: String,
    val rightStickLabel: String,
    val buttonMatrixTitle: String,
    val buttonMatrixSubtitle: String,
    val imuCardTitle: String,
    val imuCardSubtitle: String,
    val imuSourceRight: String,
    val imuSourceLeft: String,
    val imuSourceWaiting: String,
    val imuSourceDisconnected: String,
    val imuSourcePrefix: String,

    // Calibration & rumble screen
    val stickTuningTitle: String,
    val stickTuningSubtitle: String,
    val sliderPhysTravel: String,
    val sliderDeadzone: String,
    val sliderGamma: String,
    val btnRecalibrateCenter: String,
    val presetsCardTitle: String,
    val presetsCardSubtitle: String,
    val presetsLabel: String,
    val sliderCameraSpeed: String,
    val cameraSpeedUnit: String,
    val switchNintendoLayoutTitle: String,
    val switchNintendoLayoutSubtitle: String,
    val switchLeftStickDpadTitle: String,
    val switchLeftStickDpadSubtitle: String,
    val rumbleCardTitle: String,
    val rumbleCardSubtitle: String,
    val switchRumbleTitle: String,
    val switchRumbleSubtitle: String,
    val rumbleLeftPulse: String,
    val rumbleRightPulse: String,
    val rumbleStereo: String,
    val rumbleClick: String,

    // Appearance & language screen
    val appearanceStyleTitle: String,
    val appearanceStyleSubtitle: String,
    val styleGlassSubtitle: String,
    val styleSteamSubtitle: String,
    val appearanceModeTitle: String,
    val appearanceModeSubtitle: String,
    val modeLightSubtitle: String,
    val modeDarkSubtitle: String,
    val modeSystemCurrentPrefix: String,
    val languageCardTitle: String,
    val languageCardSubtitle: String,
    val languageActivePrefix: String,
    val languageFollowSystemNote: String,
    val glassMaterialTitle: String,
    val glassMaterialSubtitle: String,
    val glassOpacityHeading: String,
    val glassOpacityDescGlass: String,
    val glassOpacityDescSteam: String,
    val activeConfigPrefix: String,
    val activeConfigFollowSystemPrefix: String,

    // Diagnostics & about screen
    val diagEnvTitle: String,
    val diagEnvSubtitle: String,
    val chipBleNotif: String,
    val chipOverlay: String,
    val chipBleService: String,
    val chipShizukuService: String,
    val chipUhidXbox: String,
    val chipDsuUdp: String,
    val btnRefreshStatus: String,
    val diagTipsTitle: String,
    val diagTipsSubtitle: String,
    val tipKeepPairing: String,
    val tipBatteryImu: String,
    val tipDisconnectLoop: String,
    val tipBluetoothRestart: String,
    val tipFoldableAdapt: String,
    val diagLogsTitle: String,
    val diagLogsSubtitle: String,
    val logsEmpty: String,
    val btnClearLogs: String,
    val aboutTitle: String,
    val aboutSubtitle: String,
    val aboutDesc: String,
    val btnGithubHome: String,
    val btnReportIssue: String,
    val btnSupportProject: String,
    val sponsorTitle: String,
    val sponsorDesc: String,
    val sponsorWechat: String,
    val sponsorAlipay: String,
    val sponsorKofiBtn: String,
    val sponsorGithubBtn: String,
    val btnClose: String,

    // Profiles & overlay editor
    val profileActionRpg: String,
    val profileFps: String,
    val profileMoba: String,
    val overlayInnerLayout: String,
    val overlayOuterLayout: String,
    val overlayDragHint: String,
    val overlayBtnSwitchPreset: String,
    val overlayBtnSaveLayout: String,
    val overlayBtnExit: String,

    // Foreground notification
    val notifChannelName: String,
    val notifTitle: String,
    val notifText: String,

    // Shizuku status summaries
    val shizukuNotInstalled: String,
    val shizukuNotRunning: String,
    val shizukuWaitingAuth: String,
    val shizukuBinding: String,
    val shizukuBoundPrefix: String,

    // Runtime logs
    val logRepoReady: String,
    val logOverlayGrantFirst: String,
    val logOverlaySavedPrefix: String,
    val logUhidCreated: String,
    val logUhidFailedPrefix: String,
    val logUhidStopped: String,
    val logUhidSyncFailedPrefix: String,
    val logRecalibrated: String,
    val logRumbleEnableFirst: String,
    val logServiceStartFailedPrefix: String,
    val logDsuListeningPrefix: String,
    val logDsuErrorPrefix: String,
    val logShizukuDisconnected: String,
    val logShizukuStartFirst: String,
    val logShizukuPermissionGranted: String,
    val logShizukuPermissionDenied: String,
    val logShizukuReqFailedPrefix: String,
    val logShizukuBindFailedPrefix: String,
    val logBleOffCleaning: String,
    val logBleOnRescan: String,
    val logBleStartScan: String,
    val logBleStopped: String,
    val logBlePulseLeft: String,
    val logBlePulseRight: String,
    val logBlePulseClick: String,
    val logBlePulseStereo: String,
    val logBlePulseDisconnectedSuffix: String,
    val logBlePulseSentPrefix: String,
    val logBleFoundPrefix: String,
    val logBleScanFailedPrefix: String,
    val logBleWaitPowerOn: String,
    val logBleConnectingPrefix: String,
    val logBleBondHintSuffix: String,
    val logBleTimeoutOrDisconnect: String,
    val logBleStagePrep: String,
    val logBleStageDiscoverStartFailed: String,
    val logBleStageDiscover: String,
    val logBleStageDiscoverFailed: String,
    val logBleStageMtu: String,
    val logBleStageASubscribe: String,
    val logBleStageACmd: String,
    val logBleStageAWait05: String,
    val logBleStageBFallbackInit: String,
    val logBleFallbackMsgSuffix: String,
    val logBleStageBCmd: String,
    val logBleReportCharMissing: String,
    val logBleStageBSubscribe: String,
    val logBleSubscribeFailed: String,
    val logBleStageBComplete: String,
    val logBleConnectedPrefix: String,
    val logBleConnectFailedPrefix: String,
    val logBleImuReenableSuffix: String,
) {
    fun themeShortLabel(theme: UiTheme): String = when (theme) {
        UiTheme.LIQUID_GLASS -> themeGlassShort
        UiTheme.STEAM -> themeSteamShort
    }

    fun themeFullLabel(theme: UiTheme): String = when (theme) {
        UiTheme.LIQUID_GLASS -> themeGlassFull
        UiTheme.STEAM -> themeSteamFull
    }

    fun colorModeShortLabel(mode: ColorMode): String = when (mode) {
        ColorMode.LIGHT -> modeLightShort
        ColorMode.DARK -> modeDarkShort
        ColorMode.SYSTEM -> modeSystemShort
    }

    fun colorModeFullLabel(mode: ColorMode): String = when (mode) {
        ColorMode.LIGHT -> modeLightFull
        ColorMode.DARK -> modeDarkFull
        ColorMode.SYSTEM -> modeSystemFull
    }

    fun glassVariantShortLabel(variant: GlassVariant): String = when (variant) {
        GlassVariant.CLEAR -> glassClearShort
        GlassVariant.TINTED -> glassTintedShort
    }

    fun glassVariantFullLabel(variant: GlassVariant): String = when (variant) {
        GlassVariant.CLEAR -> glassClearFull
        GlassVariant.TINTED -> glassTintedFull
    }

    fun outputModeTitle(mode: OutputMode): String = when (mode) {
        OutputMode.SHIZUKU_GAMEPAD -> modeXboxTitle
        OutputMode.SHIZUKU_TOUCH -> modeTouchTitle
        OutputMode.DSU_ONLY -> modeDsuTitle
    }

    fun outputModeSubtitle(mode: OutputMode): String = when (mode) {
        OutputMode.SHIZUKU_GAMEPAD -> modeXboxSubtitle
        OutputMode.SHIZUKU_TOUCH -> modeTouchSubtitle
        OutputMode.DSU_ONLY -> modeDsuSubtitle
    }

    /** Native endonyms for explicit languages; localized label for System default. */
    fun languageOptionLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.SYSTEM -> langSystemOption
        AppLanguage.ZH -> "简体中文"
        AppLanguage.EN -> "English"
    }

    fun resolvedLanguageName(resolved: AppLanguage): String = when (resolved) {
        AppLanguage.ZH -> "简体中文"
        AppLanguage.EN -> "English"
        AppLanguage.SYSTEM -> langSystemOption
    }

    fun shizukuSummary(status: ShizukuStatus): String = when (status.state) {
        ShizukuState.NOT_INSTALLED -> shizukuNotInstalled
        ShizukuState.NOT_RUNNING -> shizukuNotRunning
        ShizukuState.PERMISSION_REQUIRED -> shizukuWaitingAuth
        ShizukuState.BINDING -> shizukuBinding
        ShizukuState.BOUND -> "$shizukuBoundPrefix (UID=${status.uid})"
    }

    fun protocolLabel(raw: String): String = when {
        raw.isBlank() -> ""
        raw.contains("0x05") -> protocolOfficial05
        raw.contains("0x07") || raw.contains("0x08") -> protocolCompatible0708
        else -> raw
    }

    fun profileName(profileId: String, fallbackName: String): String = when (profileId) {
        "action_rpg" -> profileActionRpg
        "fps" -> profileFps
        "moba" -> profileMoba
        else -> fallbackName
    }

    fun touchWidgetLabel(profileId: String, widgetId: String, fallbackLabel: String): String {
        if (language == AppLanguage.ZH) return fallbackLabel
        return when (profileId) {
            "action_rpg" -> when (widgetId) {
                "ls" -> "L-Stick"
                "cam" -> "Camera"
                "atk" -> "B / Atk"
                "dodge" -> "A / Dash"
                "skill" -> "X / Skill"
                "burst" -> "Y / Burst"
                "jump" -> "R / Jump"
                "heavy" -> "ZR / Heavy"
                "l_btn" -> "L / Quick"
                "zl_btn" -> "ZL / Use"
                else -> fallbackLabel
            }
            "fps" -> when (widgetId) {
                "ls" -> "Move"
                "cam" -> "Aim"
                "fire" -> "ZR / Fire"
                "ads" -> "ZL / ADS"
                "jump" -> "B / Jump"
                "crouch" -> "A / Crouch"
                "reload" -> "X / Reload"
                "swap" -> "Y / Swap"
                "nade" -> "R / Throw"
                "sprint" -> "L / Sprint"
                else -> fallbackLabel
            }
            "moba" -> when (widgetId) {
                "ls" -> "Move"
                "rs" -> "Skill Aim"
                "atk" -> "B / Atk"
                "s1" -> "X / S1"
                "s2" -> "Y / S2"
                "s3" -> "A / Ult"
                "flash" -> "R / Spell"
                "recall" -> "L / Recall"
                "shop" -> "- / Shop"
                else -> fallbackLabel
            }
            else -> fallbackLabel
        }
    }

    fun logShizukuConnected(uid: Int, ready: Boolean): String = if (language == AppLanguage.ZH) {
        "[Shizuku] 注入服务已连接 (UID=$uid, ready=$ready)"
    } else {
        "[Shizuku] Input injector connected (UID=$uid, ready=$ready)"
    }

    fun logShizukuPermissionResult(granted: Boolean): String = if (language == AppLanguage.ZH) {
        "[Shizuku] 授权结果: ${if (granted) "已允许" else "已拒绝"}"
    } else {
        "[Shizuku] Permission result: ${if (granted) "granted" else "denied"}"
    }

    fun logShizukuRequestFailed(msg: String?): String = "$logShizukuReqFailedPrefix${msg.orEmpty()}"
    fun logShizukuBindFailed(msg: String?): String = "$logShizukuBindFailedPrefix${msg.orEmpty()}"

    fun logBleStageDisconnected(stage: String, status: Int): String = if (language == AppLanguage.ZH) {
        "$stage 时 BLE 已断开 (status=$status)"
    } else {
        "BLE disconnected during $stage (status=$status)"
    }

    fun logBleDisconnected(side: String, status: Int, addr: String): String = if (language == AppLanguage.ZH) {
        "[$side] BLE 已断开 (status=$status, $addr)，等待重连..."
    } else {
        "[$side] BLE disconnected (status=$status, $addr), waiting to reconnect..."
    }

    fun logBleConnected(side: String, modeLabel: String, addr: String): String = if (language == AppLanguage.ZH) {
        "[$side] 连接成功！模式：$modeLabel ($addr)"
    } else {
        "[$side] Connected! Mode: $modeLabel ($addr)"
    }
}

val ZhStrings = AppStrings(
    language = AppLanguage.ZH,
    navOverviewShort = "概览",
    navOverviewWide = "连接与概览",
    navInputShort = "测试",
    navInputWide = "输入与体感",
    navCalibrationShort = "调校",
    navCalibrationWide = "手感与震动",
    navAppearanceShort = "外观",
    navAppearanceWide = "外观与语言",
    navDiagnosticsShort = "日志",
    navDiagnosticsWide = "诊断与日志",
    railSubtitleSteam = "Steam 经典",

    headerTitle = "TwinBridge · 分体手柄桥接中心",
    headerSubtitleWide = "折叠屏宽屏自适应 · 双协议 0x05 / 0x07·0x08 · Shizuku UHID / DSU",
    headerSubtitleCompact = "Switch 2 BLE + Shizuku UHID / DSU",
    statusDualReady = "双手柄就绪",
    statusSingleSide = "单侧已连",
    statusWaitingWake = "等待唤醒",
    statusStopped = "未启动",
    cdToggleLight = "切换浅色模式",
    cdToggleDark = "切换深色模式",
    cdToggleLanguage = "切换界面语言 (中/EN)",

    themeGlassShort = "液态玻璃",
    themeGlassFull = "Apple 液态玻璃",
    themeSteamShort = "Steam",
    themeSteamFull = "Steam 经典",
    modeLightShort = "浅色",
    modeLightFull = "浅色模式",
    modeDarkShort = "深色",
    modeDarkFull = "深色模式",
    modeSystemShort = "跟随系统",
    modeSystemFull = "跟随系统",
    glassClearShort = "通透 (Clear)",
    glassClearFull = "通透 (Clear)",
    glassTintedShort = "柔和 (Tinted)",
    glassTintedFull = "柔和对比 (Tinted)",
    langSystemOption = "跟随系统",

    leftControllerTitle = "左手柄 (L)",
    rightControllerTitle = "右手柄 (R)",
    sideConnected = "● 已连接",
    sideConnecting = "◐ 握手中",
    sideWaiting = "○ 等待唤醒",
    protocolOfficial05 = "官方 Joy-Con 2 · 0x05",
    protocolCompatible0708 = "第三方兼容 · 0x07/0x08",
    batteryAndRateFormat = "电量: %s  |  回报率: %s",
    coreServiceTitle = "核心服务与 Shizuku 权限状态",
    coreServiceSubtitle = "建议先打开 Shizuku（无线调试激活）再授权本应用，免 Root 享受内核级 UHID 低延迟注入。",
    btnGrantBleAndNotif = "第一步：授予蓝牙扫描与通知权限",
    btnStopBridge = "停止 BLE 桥接服务",
    btnStartBridge = "启动 BLE 扫描与手柄连接",
    shizukuStatusPrefix = "Shizuku 状态：",
    virtualXboxActiveHint = "✓ 虚拟 Xbox 无线手柄 (045E:02FD) 已注册到内核，模拟器可直接识别",
    btnOpenShizuku = "打开 Shizuku",
    btnReconnectInjector = "重连注入服务",
    btnAuthorizeShizuku = "授权 Shizuku",
    outputModeCardTitle = "游戏输出模式选择（复古模拟器 / 现代手游）",
    outputModeCardSubtitle = "可随时热切换；Shizuku 模式下也能同时开启 DSU 体感服务。",
    modeXboxTitle = "Shizuku 虚拟原生手柄 (Xbox)",
    modeXboxSubtitle = "内核 /dev/uhid 创建真实 Xbox 手柄：Azahar / melonDS / Winlator 与原生游戏即插即用",
    modeTouchTitle = "Shizuku 触屏映射",
    modeTouchSubtitle = "原生注入多点触控与右摇杆无限视角（兼容原神/鸣潮/FPS/MOBA）",
    modeDsuTitle = "仅 DSU 体感直通",
    modeDsuSubtitle = "通过 127.0.0.1:26760 UDP 输出 6 轴陀螺仪与全按键给 Dolphin/Citra/Switch 模拟器",
    dsuSwitchTitle = "启用 DSU 体感服务器 (127.0.0.1:26760)",
    dsuSwitchSubtitlePrefix = "已连接模拟器订阅数: ",
    btnGrantOverlay = "授予悬浮窗权限（编辑触屏键位）",
    btnCloseOverlayEditor = "关闭悬浮窗键位编辑",
    btnOpenOverlayEditorPrefix = "打开悬浮窗键位编辑器",

    stickScopeTitle = "双摇杆 2D 校准示波器",
    stickScopeSubtitle = "虚线黄圈 = 死区范围，黄点 = 原始 12-bit 读数，主色圆点 = 校准后输出",
    leftStickLabel = "左摇杆 (L)",
    rightStickLabel = "右摇杆 (R)",
    buttonMatrixTitle = "全按键实时触发状态",
    buttonMatrixSubtitle = "包含肩键、滑轨侧键、C 键与 GL / GR 背键",
    imuCardTitle = "6 轴陀螺仪 & 加速度实时监视",
    imuCardSubtitle = "DSU 启用时会同步直通至 Dolphin / Citra / Switch 模拟器",
    imuSourceRight = "右手柄（实时）",
    imuSourceLeft = "左手柄（实时）",
    imuSourceWaiting = "等待陀螺仪激活（自动重发 0x0C）",
    imuSourceDisconnected = "未连接手柄",
    imuSourcePrefix = "数据源：",

    stickTuningTitle = "摇杆手感与校准",
    stickTuningSubtitle = "严格按设定 phys_travel 满幅缩放（已避免回弹行程锁死），默认低死区 0.02。",
    sliderPhysTravel = "物理行程标定 (phys_travel)",
    sliderDeadzone = "2D 圆形径向死区 (Deadzone)",
    sliderGamma = "响应曲线指数 (Gamma)",
    btnRecalibrateCenter = "重新捕获静止中心",
    presetsCardTitle = "按键、触屏映射预设与模拟器选项",
    presetsCardSubtitle = "GL / GR 背键请使用手柄板载 T + GL/GR 或 KeyLinker 映射到任意常规键。",
    presetsLabel = "触屏预设方案 (Shizuku 触屏模式)",
    sliderCameraSpeed = "右摇杆视角滑动速度",
    cameraSpeedUnit = "px/帧",
    switchNintendoLayoutTitle = "任天堂 ABXY 文字位置 (A=A / B=B)",
    switchNintendoLayoutSubtitle = "关闭时按 Xbox 手柄物理键位布局（下=确认 A / 右=返回 B）",
    switchLeftStickDpadTitle = "左摇杆同步映射十字键（复古街机模式）",
    switchLeftStickDpadSubtitle = "仅在 Shizuku 模拟器按键模式生效：方便老式 2D 游戏用摇杆走位",
    rumbleCardTitle = "HD 震动 2 测试工坊",
    rumbleCardSubtitle = "GATT 0x0012 3 子帧高频/低频独立调制测试",
    switchRumbleTitle = "启用 HD 震动 2",
    switchRumbleSubtitle = "支持测试脉冲和清脆 LRA 触觉点击",
    rumbleLeftPulse = "左手脉冲",
    rumbleRightPulse = "右手脉冲",
    rumbleStereo = "双侧立体声",
    rumbleClick = "LRA 清脆点击",

    appearanceStyleTitle = "界面设计语言",
    appearanceStyleSubtitle = "两种风格拥有各自完整的层级结构、控件质感与同心圆角体系，切换后立即生效并自动保存。",
    styleGlassSubtitle = "WWDC25 / iOS 26 规范：悬浮玻璃导航 + 柔雾卡片，\n告别多层叠玻璃眩光",
    styleSteamSubtitle = "客户端设置风格：停靠式直角侧栏与高对比锐利卡片",
    appearanceModeTitle = "明暗外观",
    appearanceModeSubtitle = "浅色、深色与跟随系统同时适用于「Apple 液态玻璃」与「Steam 经典」，并同步系统状态栏。",
    modeLightSubtitle = "日光浅雾画布",
    modeDarkSubtitle = "石墨暗色低眩光",
    modeSystemCurrentPrefix = "当前：",
    languageCardTitle = "界面语言",
    languageCardSubtitle = "支持简体中文与 English 实时无重启切换；顶部快捷按钮也可随时一键切换。",
    languageActivePrefix = "当前生效：",
    languageFollowSystemNote = "跟随系统",
    glassMaterialTitle = "液态玻璃材质与实时状态",
    glassMaterialSubtitle = "对应 iOS 26 / macOS Tahoe 26.1 外观设置中的通透 (Clear) 与柔和对比 (Tinted) 档位。",
    glassOpacityHeading = "悬浮导航与卡片通透度",
    glassOpacityDescGlass = "通透模式保留更多背景极光折射；柔和对比模式提高文字与按钮可读性。",
    glassOpacityDescSteam = "当前处于 Steam 经典风格；切换回「Apple 液态玻璃」后材质档位立即呈现。",
    activeConfigPrefix = "当前生效：",
    activeConfigFollowSystemPrefix = "跟随系统 -> ",

    diagEnvTitle = "运行环境与权限自检",
    diagEnvSubtitle = "开箱即用状态面板：绿色表示已就绪，琥珀色表示需按提示授予权限或启动服务。",
    chipBleNotif = "蓝牙与通知权限",
    chipOverlay = "悬浮窗权限",
    chipBleService = "BLE 后台桥接",
    chipShizukuService = "Shizuku 注入服务",
    chipUhidXbox = "UHID 虚拟 Xbox",
    chipDsuUdp = "DSU UDP :26760",
    btnRefreshStatus = "刷新系统状态",
    diagTipsTitle = "官方 Joy-Con 2 与折叠屏使用贴士",
    diagTipsSubtitle = "协议安全保障与常见连接排障",
    tipKeepPairing = "• 保留 Switch 2 配对：本应用绝不发送 0x15 蓝牙配对指令，随时可无缝切回主机。",
    tipBatteryImu = "• 电量与陀螺仪修复：官方 Joy-Con 2 连接后每 90s 短采样 0x000E 校准 0..8 档真实电量与充电状态；检测到全零体感帧会自动重发 0x0C (0x37)。",
    tipDisconnectLoop = "• 若反复断开：请在 Android 系统蓝牙设置中取消官方 Joy-Con 2 的历史配对记录（无需与手机配对，由本应用直连 BLE）。",
    tipBluetoothRestart = "• 蓝牙重启自愈：系统蓝牙关闭/开启时自动释放旧 GATT 会话并在恢复后重新扫描。",
    tipFoldableAdapt = "• vivo X Fold 5 适配：外屏自动使用底部悬浮胶囊导航，展开内屏自动切换左侧悬浮玻璃侧栏；触屏映射预设自动区分内外屏。",
    diagLogsTitle = "BLE & Shizuku 实时诊断日志",
    diagLogsSubtitle = "保留最近 120 条运行记录",
    logsEmpty = "暂无日志",
    btnClearLogs = "清空日志",
    aboutTitle = "关于 TwinBridge",
    aboutSubtitle = "免 Root · 低延迟 Android 分体手柄桥接中心 · 基于 GPL-3.0 协议免费开源",
    aboutDesc = "开源免费软件。如果 TwinBridge 对你有帮助，欢迎给项目点 Star 或自愿赞赏支持持续维护。",
    btnGithubHome = "GitHub 主页",
    btnReportIssue = "反馈问题",
    btnSupportProject = "支持项目 ☕",
    sponsorTitle = "支持 TwinBridge ☕",
    sponsorDesc = "TwinBridge 基于 GPL-3.0 协议完全免费开源。赞赏纯属自愿，全部功能始终免费开放；如果它帮到了你，欢迎扫码或通过 Ko-fi 支持后续维护。",
    sponsorWechat = "微信支付",
    sponsorAlipay = "支付宝",
    sponsorKofiBtn = "前往 Ko-fi 赞赏 ☕",
    sponsorGithubBtn = "GitHub 赞赏页",
    btnClose = "关闭",

    profileActionRpg = "开放世界 / 动作手游",
    profileFps = "FPS 射击手游",
    profileMoba = "MOBA / 双摇杆",
    overlayInnerLayout = "内屏布局",
    overlayOuterLayout = "外屏布局",
    overlayDragHint = "拖动键位到游戏按钮上",
    overlayBtnSwitchPreset = "切换预设",
    overlayBtnSaveLayout = "保存布局",
    overlayBtnExit = "退出",

    notifChannelName = "TwinBridge 手柄桥接服务",
    notifTitle = "TwinBridge 分体手柄运行中",
    notifText = "Switch 2 BLE + Shizuku/DSU 后台低延迟桥接",

    shizukuNotInstalled = "未安装 Shizuku（建议安装后免 Root 激活触屏/手柄映射）",
    shizukuNotRunning = "Shizuku 未运行（请在 Shizuku App 内通过无线调试启动）",
    shizukuWaitingAuth = "Shizuku 运行中，等待授权给本应用",
    shizukuBinding = "已授权 Shizuku，正在绑定低延迟输入服务...",
    shizukuBoundPrefix = "Shizuku 已激活并绑定输入注入服务",

    logRepoReady = "TwinBridge Android 桥接器已就绪",
    logOverlayGrantFirst = "[悬浮窗] 请先授予“在其他应用上层显示”权限",
    logOverlaySavedPrefix = "[悬浮窗] 已保存键位方案: ",
    logUhidCreated = "[UHID] 内核级虚拟 Xbox 无线手柄已创建 (045E:02FD)",
    logUhidFailedPrefix = "[UHID] 虚拟手柄创建失败，回退事件注入: ",
    logUhidStopped = "[UHID] 虚拟 Xbox 手柄已卸载",
    logUhidSyncFailedPrefix = "[UHID] 同步虚拟手柄失败: ",
    logRecalibrated = "已重置左右摇杆归零中心，回中瞬间自动重锁",
    logRumbleEnableFirst = "[震动] 请先开启 HD 震动 2 开关",
    logServiceStartFailedPrefix = "[服务] 前台启动失败（请确认蓝牙权限）: ",
    logDsuListeningPrefix = "[DSU] UDP 服务已监听 127.0.0.1:",
    logDsuErrorPrefix = "[DSU] UDP 服务错误: ",
    logShizukuDisconnected = "[Shizuku] 注入服务已断开",
    logShizukuStartFirst = "[Shizuku] 请先打开 Shizuku 并通过无线调试启动服务",
    logShizukuPermissionGranted = "已允许",
    logShizukuPermissionDenied = "已拒绝",
    logShizukuReqFailedPrefix = "[Shizuku] 请求权限失败: ",
    logShizukuBindFailedPrefix = "[Shizuku] 绑定 UserService 失败: ",
    logBleOffCleaning = "[BLE] 检测到系统蓝牙关闭，正在清理会话...",
    logBleOnRescan = "[BLE] 系统蓝牙已重新开启，恢复扫描...",
    logBleStartScan = "[BLE] 启动扫描与自动连接服务...",
    logBleStopped = "[BLE] 服务已停止",
    logBlePulseLeft = "左手柄 HD 震动脉冲",
    logBlePulseRight = "右手柄 HD 震动脉冲",
    logBlePulseClick = "已发送双侧 LRA 清脆触觉点击",
    logBlePulseStereo = "双侧立体声 HD 震动测试",
    logBlePulseDisconnectedSuffix = "] 未连接，无法发送震动",
    logBlePulseSentPrefix = "已发送",
    logBleFoundPrefix = "[BLE] 发现手柄 ",
    logBleScanFailedPrefix = "[BLE] 扫描启动失败: ",
    logBleWaitPowerOn = "[BLE] 手机蓝牙未开启，等待开启后自动扫描...",
    logBleConnectingPrefix = "正在连接 ",
    logBleBondHintSuffix = " 提示：设备在系统蓝牙中存在配对记录，若官方 Joy-Con 2 拒绝加密握手导致断开，请在系统蓝牙中取消配对",
    logBleTimeoutOrDisconnect = "BLE 连接超时或已断开",
    logBleStagePrep = "连接后准备",
    logBleStageDiscoverStartFailed = "发起 GATT 服务发现失败",
    logBleStageDiscover = "服务发现",
    logBleStageDiscoverFailed = "GATT 服务发现失败",
    logBleStageMtu = "MTU 协商",
    logBleStageASubscribe = "Stage A 订阅命令响应",
    logBleStageACmd = "Stage A 发送初始化命令",
    logBleStageAWait05 = "Stage A 等待 Report 0x05",
    logBleStageBFallbackInit = "Stage B 回退初始化",
    logBleFallbackMsgSuffix = " 未收到 Report 0x05，回退至 Report 0x07·0x08 协议...",
    logBleStageBCmd = "Stage B 发送初始化命令",
    logBleReportCharMissing = "未找到输入报告特征",
    logBleStageBSubscribe = "Stage B 订阅输入报告",
    logBleSubscribeFailed = "订阅输入报告失败",
    logBleStageBComplete = "Stage B 完成",
    logBleConnectedPrefix = "连接成功！模式：",
    logBleConnectFailedPrefix = "连接失败: ",
    logBleImuReenableSuffix = " 检测到官方 Joy-Con 2 体感 IMU 未激活，正在重新下发 0x0C (0x37) 使能指令...",
)

val EnStrings = AppStrings(
    language = AppLanguage.EN,
    navOverviewShort = "Overview",
    navOverviewWide = "Overview",
    navInputShort = "Test",
    navInputWide = "Input & Motion",
    navCalibrationShort = "Tuning",
    navCalibrationWide = "Sticks & Rumble",
    navAppearanceShort = "Style",
    navAppearanceWide = "Appearance",
    navDiagnosticsShort = "Logs",
    navDiagnosticsWide = "Diagnostics",
    railSubtitleSteam = "Steam Classic",

    headerTitle = "TwinBridge · Controller Bridge",
    headerSubtitleWide = "Foldable Adaptive · Report 0x05 / 0x07·0x08 · Shizuku UHID / DSU",
    headerSubtitleCompact = "Switch 2 BLE + Shizuku UHID / DSU",
    statusDualReady = "Dual Ready",
    statusSingleSide = "Single Side",
    statusWaitingWake = "Waiting",
    statusStopped = "Stopped",
    cdToggleLight = "Switch to Light mode",
    cdToggleDark = "Switch to Dark mode",
    cdToggleLanguage = "Switch language (中/EN)",

    themeGlassShort = "Glass",
    themeGlassFull = "Apple Liquid Glass",
    themeSteamShort = "Steam",
    themeSteamFull = "Steam Classic",
    modeLightShort = "Light",
    modeLightFull = "Light",
    modeDarkShort = "Dark",
    modeDarkFull = "Dark",
    modeSystemShort = "System",
    modeSystemFull = "System",
    glassClearShort = "Clear",
    glassClearFull = "Clear",
    glassTintedShort = "Tinted",
    glassTintedFull = "Tinted",
    langSystemOption = "System",

    leftControllerTitle = "Left Controller (L)",
    rightControllerTitle = "Right Controller (R)",
    sideConnected = "● Connected",
    sideConnecting = "◐ Connecting",
    sideWaiting = "○ Waiting",
    protocolOfficial05 = "Official Joy-Con 2 · 0x05",
    protocolCompatible0708 = "Compatible · 0x07/0x08",
    batteryAndRateFormat = "Battery: %s  |  Rate: %s",
    coreServiceTitle = "Bridge Service & Shizuku",
    coreServiceSubtitle = "Start Shizuku via Wireless Debugging, then authorize this app for rootless kernel-level UHID input injection.",
    btnGrantBleAndNotif = "Step 1: Grant Bluetooth & Notification Permissions",
    btnStopBridge = "Stop BLE Bridge Service",
    btnStartBridge = "Start BLE Scan & Connect",
    shizukuStatusPrefix = "Shizuku: ",
    virtualXboxActiveHint = "✓ Virtual Xbox Wireless Controller (045E:02FD) registered via /dev/uhid",
    btnOpenShizuku = "Open Shizuku",
    btnReconnectInjector = "Reconnect Service",
    btnAuthorizeShizuku = "Authorize Shizuku",
    outputModeCardTitle = "Output Mode (Emulators / Mobile Games)",
    outputModeCardSubtitle = "Hot-swap anytime. The DSU motion server can run alongside either Shizuku mode.",
    modeXboxTitle = "Shizuku Virtual Gamepad (Xbox)",
    modeXboxSubtitle = "Kernel /dev/uhid Xbox Wireless Controller for Azahar, melonDS, Winlator, and native gamepad titles",
    modeTouchTitle = "Shizuku Touch Mapping",
    modeTouchSubtitle = "Native multi-touch with infinite right-stick camera pan for Genshin Impact, Wuthering Waves, FPS & MOBA",
    modeDsuTitle = "DSU Motion Only",
    modeDsuSubtitle = "Streams 6-axis gyro and buttons over UDP 127.0.0.1:26760 to Dolphin, Citra, and Switch emulators",
    dsuSwitchTitle = "Enable DSU Motion Server (127.0.0.1:26760)",
    dsuSwitchSubtitlePrefix = "Connected emulator subscribers: ",
    btnGrantOverlay = "Grant Overlay Permission (Touch Editor)",
    btnCloseOverlayEditor = "Close Overlay Touch Editor",
    btnOpenOverlayEditorPrefix = "Open Overlay Touch Editor",

    stickScopeTitle = "2D Stick Calibration Scope",
    stickScopeSubtitle = "Dashed amber ring = deadzone, amber dot = raw 12-bit input, accent dot = calibrated output",
    leftStickLabel = "Left Stick (L)",
    rightStickLabel = "Right Stick (R)",
    buttonMatrixTitle = "Live Button Matrix",
    buttonMatrixSubtitle = "Includes shoulder, rail side (SL/SR), C, and GL / GR back buttons",
    imuCardTitle = "6-Axis Gyro & Accelerometer",
    imuCardSubtitle = "Streamed directly to Dolphin / Citra / Switch emulators when DSU is enabled",
    imuSourceRight = "Right (Live)",
    imuSourceLeft = "Left (Live)",
    imuSourceWaiting = "Waiting for IMU (auto-retrying 0x0C)",
    imuSourceDisconnected = "Disconnected",
    imuSourcePrefix = "Source: ",

    stickTuningTitle = "Stick Tuning & Calibration",
    stickTuningSubtitle = "Full-range scaling from physical travel (rim-shrinkage safe). Default low deadzone: 0.02.",
    sliderPhysTravel = "Physical Travel (phys_travel)",
    sliderDeadzone = "2D Radial Deadzone",
    sliderGamma = "Response Curve (Gamma)",
    btnRecalibrateCenter = "Recalibrate Neutral Center",
    presetsCardTitle = "Layout, Touch Presets & Emulator Options",
    presetsCardSubtitle = "Configure GL / GR back buttons onboard via T + GL/GR or KeyLinker.",
    presetsLabel = "Touch Mapping Preset (Shizuku Touch)",
    sliderCameraSpeed = "Right-Stick Camera Speed",
    cameraSpeedUnit = "px/frame",
    switchNintendoLayoutTitle = "Nintendo ABXY Layout (A=A / B=B)",
    switchNintendoLayoutSubtitle = "When off, uses Xbox physical face-button positions (Bottom=A, Right=B)",
    switchLeftStickDpadTitle = "Mirror Left Stick to D-Pad (Arcade)",
    switchLeftStickDpadSubtitle = "Applies in Shizuku gamepad mode for classic 2D D-Pad titles",
    rumbleCardTitle = "HD Rumble 2 Workshop",
    rumbleCardSubtitle = "GATT 0x0012 3-subframe high/low-frequency modulation tests",
    switchRumbleTitle = "Enable HD Rumble 2",
    switchRumbleSubtitle = "Enables test pulses and crisp LRA haptic clicks",
    rumbleLeftPulse = "Left Pulse",
    rumbleRightPulse = "Right Pulse",
    rumbleStereo = "Stereo Pulse",
    rumbleClick = "LRA Click",

    appearanceStyleTitle = "Design Language",
    appearanceStyleSubtitle = "Two distinct UI architectures with matched chrome, hierarchy, and corner radii. Changes apply instantly.",
    styleGlassSubtitle = "WWDC25 / iOS 26 hierarchy: floating glass chrome + calm frosted cards without layered glare",
    styleSteamSubtitle = "Desktop Settings style: docked right-angled rail with crisp high-contrast cards",
    appearanceModeTitle = "Appearance",
    appearanceModeSubtitle = "Light, Dark, and System apply to both Apple Liquid Glass and Steam Classic, syncing system bars.",
    modeLightSubtitle = "Bright canvas",
    modeDarkSubtitle = "Dark canvas",
    modeSystemCurrentPrefix = "Now: ",
    languageCardTitle = "App Language",
    languageCardSubtitle = "Switch between 简体中文 and English live without restarting. Also available in the top bar.",
    languageActivePrefix = "Active: ",
    languageFollowSystemNote = "Follow System",
    glassMaterialTitle = "Liquid Glass Material & Status",
    glassMaterialSubtitle = "Matches Clear and Tinted options in iOS 26 / macOS Tahoe 26.1 Appearance settings.",
    glassOpacityHeading = "Chrome & Card Translucency",
    glassOpacityDescGlass = "Clear preserves more aurora refraction; Tinted increases text and control contrast.",
    glassOpacityDescSteam = "Steam Classic is active. Switch to Apple Liquid Glass to preview Clear / Tinted materials.",
    activeConfigPrefix = "Active: ",
    activeConfigFollowSystemPrefix = "System -> ",

    diagEnvTitle = "Environment & Permissions",
    diagEnvSubtitle = "At-a-glance status: green means ready, amber means action or permission is required.",
    chipBleNotif = "Bluetooth & Notifications",
    chipOverlay = "Overlay Permission",
    chipBleService = "BLE Bridge Service",
    chipShizukuService = "Shizuku Injector",
    chipUhidXbox = "UHID Virtual Xbox",
    chipDsuUdp = "DSU UDP :26760",
    btnRefreshStatus = "Refresh Status",
    diagTipsTitle = "Joy-Con 2 & Foldable Tips",
    diagTipsSubtitle = "Pairing safety and common troubleshooting",
    tipKeepPairing = "• Keep Switch 2 Pairing: TwinBridge never sends 0x15 Bluetooth pairing commands, so your console pairing stays intact.",
    tipBatteryImu = "• Battery & IMU Fix: Official Joy-Con 2 samples 0x000E every 90s for calibrated 0–8 battery & charging state, and auto-resends 0x0C (0x37) on zeroed IMU frames.",
    tipDisconnectLoop = "• Frequent disconnects: Forget any previous Joy-Con 2 bond in Android Bluetooth settings (TwinBridge connects directly over BLE).",
    tipBluetoothRestart = "• Bluetooth recovery: Automatically releases stale GATT sessions when Bluetooth toggles off and resumes scanning when turned back on.",
    tipFoldableAdapt = "• Foldable support: Compact cover screens use a floating bottom bar; unfolded screens (>=600dp) switch to a left rail with separate outer/inner touch layouts.",
    diagLogsTitle = "Live BLE & Shizuku Logs",
    diagLogsSubtitle = "Keeping the latest 120 runtime entries",
    logsEmpty = "No logs yet",
    btnClearLogs = "Clear Logs",
    aboutTitle = "About TwinBridge",
    aboutSubtitle = "Rootless · Low-latency Android split controller bridge · Open-source under GPL-3.0",
    aboutDesc = "Free and open-source software. If TwinBridge helps you, consider starring the repo or offering voluntary support.",
    btnGithubHome = "GitHub",
    btnReportIssue = "Report Issue",
    btnSupportProject = "Support ☕",
    sponsorTitle = "Support TwinBridge ☕",
    sponsorDesc = "TwinBridge is free and open-source under GPL-3.0. Sponsorship is entirely voluntary and all features remain free. Scan a QR code or visit Ko-fi to support development.",
    sponsorWechat = "WeChat Pay",
    sponsorAlipay = "Alipay",
    sponsorKofiBtn = "Support on Ko-fi ☕",
    sponsorGithubBtn = "GitHub Sponsor",
    btnClose = "Close",

    profileActionRpg = "Action RPG / Open World",
    profileFps = "FPS Shooter",
    profileMoba = "MOBA / Twin-Stick",
    overlayInnerLayout = "Inner Layout",
    overlayOuterLayout = "Outer Layout",
    overlayDragHint = "Drag controls onto in-game buttons",
    overlayBtnSwitchPreset = "Preset",
    overlayBtnSaveLayout = "Save",
    overlayBtnExit = "Close",

    notifChannelName = "TwinBridge Controller Bridge",
    notifTitle = "TwinBridge is running",
    notifText = "Switch 2 BLE + Shizuku / DSU low-latency bridge",

    shizukuNotInstalled = "Shizuku not installed (install to enable rootless Xbox/touch mapping)",
    shizukuNotRunning = "Shizuku not running (start it via Wireless Debugging in Shizuku)",
    shizukuWaitingAuth = "Shizuku running — waiting for app authorization",
    shizukuBinding = "Shizuku authorized — binding input injector service...",
    shizukuBoundPrefix = "Shizuku active & input injector bound",

    logRepoReady = "TwinBridge Android bridge ready",
    logOverlayGrantFirst = "[Overlay] Grant \"Display over other apps\" permission first",
    logOverlaySavedPrefix = "[Overlay] Saved touch layout: ",
    logUhidCreated = "[UHID] Virtual Xbox Wireless Controller created (045E:02FD)",
    logUhidFailedPrefix = "[UHID] Creation failed, falling back to event injection: ",
    logUhidStopped = "[UHID] Virtual Xbox controller stopped",
    logUhidSyncFailedPrefix = "[UHID] Failed to sync virtual controller: ",
    logRecalibrated = "Recalibrated stick neutral centers (re-locks on next rest)",
    logRumbleEnableFirst = "[Rumble] Enable HD Rumble 2 first",
    logServiceStartFailedPrefix = "[Service] Foreground start failed (check Bluetooth permissions): ",
    logDsuListeningPrefix = "[DSU] UDP server listening on 127.0.0.1:",
    logDsuErrorPrefix = "[DSU] UDP server error: ",
    logShizukuDisconnected = "[Shizuku] Input injector disconnected",
    logShizukuStartFirst = "[Shizuku] Open Shizuku and start it via Wireless Debugging first",
    logShizukuPermissionGranted = "granted",
    logShizukuPermissionDenied = "denied",
    logShizukuReqFailedPrefix = "[Shizuku] Permission request failed: ",
    logShizukuBindFailedPrefix = "[Shizuku] Failed to bind UserService: ",
    logBleOffCleaning = "[BLE] Bluetooth turned off — cleaning up sessions...",
    logBleOnRescan = "[BLE] Bluetooth turned back on — resuming scan...",
    logBleStartScan = "[BLE] Starting scan and auto-connect service...",
    logBleStopped = "[BLE] Service stopped",
    logBlePulseLeft = "left HD Rumble pulse",
    logBlePulseRight = "right HD Rumble pulse",
    logBlePulseClick = "Sent stereo LRA haptic click",
    logBlePulseStereo = "stereo HD Rumble test",
    logBlePulseDisconnectedSuffix = "] Disconnected — cannot send rumble",
    logBlePulseSentPrefix = "Sent ",
    logBleFoundPrefix = "[BLE] Discovered controller ",
    logBleScanFailedPrefix = "[BLE] Scan failed to start: ",
    logBleWaitPowerOn = "[BLE] Bluetooth is off — waiting to auto-scan...",
    logBleConnectingPrefix = "Connecting to ",
    logBleBondHintSuffix = " Hint: Existing system Bluetooth bond found; if official Joy-Con 2 disconnects during handshake, forget it in system settings",
    logBleTimeoutOrDisconnect = "BLE connection timed out or disconnected",
    logBleStagePrep = "post-connect setup",
    logBleStageDiscoverStartFailed = "Failed to start GATT service discovery",
    logBleStageDiscover = "service discovery",
    logBleStageDiscoverFailed = "GATT service discovery failed",
    logBleStageMtu = "MTU negotiation",
    logBleStageASubscribe = "Stage A command notify",
    logBleStageACmd = "Stage A init command",
    logBleStageAWait05 = "Stage A wait Report 0x05",
    logBleStageBFallbackInit = "Stage B fallback init",
    logBleFallbackMsgSuffix = " No Report 0x05 received, falling back to Report 0x07/0x08...",
    logBleStageBCmd = "Stage B init command",
    logBleReportCharMissing = "Input report characteristic not found",
    logBleStageBSubscribe = "Stage B report notify",
    logBleSubscribeFailed = "Failed to subscribe to input report",
    logBleStageBComplete = "Stage B complete",
    logBleConnectedPrefix = "Connected! Mode: ",
    logBleConnectFailedPrefix = "Connection failed: ",
    logBleImuReenableSuffix = " Official Joy-Con 2 IMU inactive, resending 0x0C (0x37) enable command...",
)

fun stringsFor(language: AppLanguage, systemLocale: Locale = Locale.getDefault()): AppStrings =
    when (language.resolve(systemLocale)) {
        AppLanguage.ZH -> ZhStrings
        AppLanguage.EN -> EnStrings
        AppLanguage.SYSTEM -> ZhStrings
    }

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { ZhStrings }

/**
 * Thread-safe holder exposing the active [AppStrings] to non-Compose layers
 * (foreground service, BLE manager, Shizuku bridge, DSU server, overlay editor).
 */
object AppLocaleHolder {
    @Volatile
    var currentLanguage: AppLanguage = AppLanguage.SYSTEM

    @Volatile
    var systemLocaleOverride: Locale? = null

    fun currentStrings(systemLocale: Locale = systemLocaleOverride ?: Locale.getDefault()): AppStrings =
        stringsFor(currentLanguage, systemLocale)

    /**
     * Reads the Android 13+ per-app language override configured in System Settings.
     * Returns `null` on Android 12 and below or if [LocaleManager] is unavailable.
     */
    fun readSystemPerAppLocale(context: Context): AppLanguage? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        return runCatching {
            val lm = context.getSystemService(LocaleManager::class.java) ?: return null
            val locales = lm.applicationLocales
            if (locales.isEmpty) {
                AppLanguage.SYSTEM
            } else {
                val first = locales.get(0) ?: return AppLanguage.SYSTEM
                if (first.language.equals("zh", ignoreCase = true)) AppLanguage.ZH else AppLanguage.EN
            }
        }.getOrNull()
    }

    /**
     * Mirrors the in-app [AppLanguage] selection into Android 13+ [LocaleManager]
     * only when the OS value differs, preventing redundant writes or sync loops.
     */
    fun syncSystemPerAppLocale(context: Context, language: AppLanguage) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val currentMapped = readSystemPerAppLocale(context) ?: return
        if (currentMapped == language) return
        runCatching {
            val lm = context.getSystemService(LocaleManager::class.java) ?: return
            lm.applicationLocales = when (language) {
                AppLanguage.SYSTEM -> LocaleList.getEmptyLocaleList()
                AppLanguage.ZH -> LocaleList.forLanguageTags("zh-CN")
                AppLanguage.EN -> LocaleList.forLanguageTags("en")
            }
        }
    }
}
