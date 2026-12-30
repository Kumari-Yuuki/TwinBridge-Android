package com.hyperion3.android.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import com.hyperion3.android.model.AppConfig
import com.hyperion3.android.model.AppLanguage
import com.hyperion3.android.model.BridgeUiState
import com.hyperion3.android.model.ColorMode
import com.hyperion3.android.model.LiveTelemetryState
import com.hyperion3.android.output.TouchProfile
import com.hyperion3.android.service.BridgeRepository
import com.hyperion3.android.ui.navigation.GlassBottomBar
import com.hyperion3.android.ui.navigation.GlassSideRail
import com.hyperion3.android.ui.navigation.HeaderBanner
import com.hyperion3.android.ui.navigation.NavDestination
import com.hyperion3.android.ui.navigation.SteamBottomBar
import com.hyperion3.android.ui.navigation.SteamSideRail
import com.hyperion3.android.ui.screens.AppearanceScreen
import com.hyperion3.android.ui.screens.CalibrationRumbleScreen
import com.hyperion3.android.ui.screens.DiagnosticsScreen
import com.hyperion3.android.ui.screens.InputTestScreen
import com.hyperion3.android.ui.screens.OverviewScreen
import com.hyperion3.android.ui.theme.HyperionBackdrop
import com.hyperion3.android.ui.theme.LocalHyperionStyle
import kotlinx.coroutines.flow.StateFlow

@Composable
fun MainScreen(
    repo: BridgeRepository,
    hasBlePermissions: Boolean,
    hasOverlayPermission: Boolean,
    onRequestBlePermissions: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onToggleService: (start: Boolean) -> Unit,
) {
    val uiState by repo.state.collectAsStateWithLifecycle()
    MainScreenContent(
        uiState = uiState,
        telemetryFlow = repo.telemetry,
        profiles = remember(repo) { repo.allProfiles() },
        hasBlePermissions = hasBlePermissions,
        hasOverlayPermission = hasOverlayPermission,
        onRequestBlePermissions = onRequestBlePermissions,
        onRequestOverlayPermission = onRequestOverlayPermission,
        onToggleService = onToggleService,
        onUpdateConfig = { transform -> repo.updateConfig(transform) },
        onRecalibrateSticks = { repo.recalibrateSticks() },
        onRumbleTest = { kind -> repo.sendRumbleTest(kind) },
        onToggleOverlayEditor = { repo.toggleOverlayEditor() },
        onLaunchShizuku = { repo.shizuku.launchShizukuApp() },
        onRequestShizukuPermission = { repo.shizuku.requestPermissionOrBind() },
        onRefreshStatus = { repo.refreshSystemStatus() },
        onClearLogs = { repo.clearLogs() },
    )
}

@Composable
fun MainScreenContent(
    uiState: BridgeUiState,
    telemetryFlow: StateFlow<LiveTelemetryState>,
    profiles: List<TouchProfile>,
    hasBlePermissions: Boolean,
    hasOverlayPermission: Boolean,
    onRequestBlePermissions: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onToggleService: (start: Boolean) -> Unit,
    onUpdateConfig: (AppConfig.() -> AppConfig) -> Unit,
    onRecalibrateSticks: () -> Unit,
    onRumbleTest: (String) -> Unit,
    onToggleOverlayEditor: () -> Unit,
    onLaunchShizuku: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onRefreshStatus: () -> Unit,
    onClearLogs: () -> Unit,
    initialTab: Int = 0,
) {
    val style = LocalHyperionStyle.current
    val configuration = LocalConfiguration.current
    val activeLocale = if (configuration.locales.isEmpty) Locale.getDefault() else configuration.locales[0]
    val destinations = NavDestination.entries
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }

    HyperionBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp
            val isExpanded = maxWidth >= 820.dp

            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = {
                    if (!isWide) {
                        if (style.isGlass) {
                            GlassBottomBar(destinations, selectedTab) { selectedTab = it }
                        } else {
                            SteamBottomBar(destinations, selectedTab) { selectedTab = it }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (isWide) {
                        if (style.isGlass) {
                            GlassSideRail(destinations, selectedTab, isExpanded) { selectedTab = it }
                        } else {
                            SteamSideRail(destinations, selectedTab, isExpanded) { selectedTab = it }
                        }
                    }

                    val scroll = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(scroll)
                            .padding(
                                horizontal = if (isWide) 22.dp else 14.dp,
                                vertical = 14.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        HeaderBanner(
                            uiState = uiState,
                            isWide = isWide,
                            onSelectTheme = { theme -> onUpdateConfig { copy(uiTheme = theme) } },
                            onToggleDarkLight = {
                                val nextMode = if (style.isDark) ColorMode.LIGHT else ColorMode.DARK
                                onUpdateConfig { copy(colorMode = nextMode) }
                            },
                            onToggleLanguage = {
                                val cur = uiState.config.appLanguage.resolve(activeLocale)
                                val nextLang = if (cur == AppLanguage.ZH) AppLanguage.EN else AppLanguage.ZH
                                onUpdateConfig { copy(appLanguage = nextLang) }
                            },
                        )

                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                if (!style.isGlass) {
                                    fadeIn(tween(150, easing = FastOutSlowInEasing)) togetherWith
                                        fadeOut(tween(110, easing = FastOutSlowInEasing))
                                } else {
                                    val forward = targetState > initialState
                                    val specOffset = tween<IntOffset>(185, easing = FastOutSlowInEasing)
                                    (fadeIn(tween(185, easing = FastOutSlowInEasing)) + slideInHorizontally(specOffset) { width ->
                                        if (forward) width / 22 else -width / 22
                                    }) togetherWith (fadeOut(tween(145, easing = FastOutSlowInEasing)) + slideOutHorizontally(specOffset) { width ->
                                        if (forward) -width / 22 else width / 22
                                    })
                                }
                            },
                            label = "tabTransition",
                        ) { tab ->
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                when (destinations.getOrElse(tab) { NavDestination.OVERVIEW }) {
                                    NavDestination.OVERVIEW -> OverviewScreen(
                                        uiState = uiState,
                                        isWide = isWide,
                                        hasBlePermissions = hasBlePermissions,
                                        hasOverlayPermission = hasOverlayPermission,
                                        onRequestBlePermissions = onRequestBlePermissions,
                                        onRequestOverlayPermission = onRequestOverlayPermission,
                                        onToggleService = onToggleService,
                                        onUpdateConfig = onUpdateConfig,
                                        onToggleOverlayEditor = onToggleOverlayEditor,
                                        onLaunchShizuku = onLaunchShizuku,
                                        onRequestShizukuPermission = onRequestShizukuPermission,
                                    )
                                    NavDestination.INPUT_TEST -> InputTestScreen(
                                        telemetryFlow = telemetryFlow,
                                        deadzone = uiState.config.deadzone,
                                        physTravel = uiState.config.physTravel,
                                        isWide = isWide,
                                    )
                                    NavDestination.CALIBRATION -> CalibrationRumbleScreen(
                                        uiState = uiState,
                                        profiles = profiles,
                                        onUpdateConfig = onUpdateConfig,
                                        onRecalibrateSticks = onRecalibrateSticks,
                                        onRumbleTest = onRumbleTest,
                                    )
                                    NavDestination.APPEARANCE -> AppearanceScreen(
                                        uiState = uiState,
                                        isWide = isWide,
                                        onSelectTheme = { t -> onUpdateConfig { copy(uiTheme = t) } },
                                        onSelectColorMode = { m -> onUpdateConfig { copy(colorMode = m) } },
                                        onSelectGlassVariant = { v -> onUpdateConfig { copy(glassVariant = v) } },
                                        onSelectLanguage = { l -> onUpdateConfig { copy(appLanguage = l) } },
                                    )
                                    NavDestination.DIAGNOSTICS -> DiagnosticsScreen(
                                        uiState = uiState,
                                        hasBlePermissions = hasBlePermissions,
                                        hasOverlayPermission = hasOverlayPermission,
                                        onRefreshStatus = onRefreshStatus,
                                        onClearLogs = onClearLogs,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }
            }
        }
    }
}
