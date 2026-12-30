package com.hyperion3.android

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hyperion3.android.model.ColorMode
import com.hyperion3.android.service.BridgeRepository
import com.hyperion3.android.service.HyperionBridgeService
import com.hyperion3.android.ui.MainScreen
import com.hyperion3.android.ui.theme.HyperionTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {
    private var hasBlePermissions by mutableStateOf(false)
    private var hasOverlayPermission by mutableStateOf(false)

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshPermissions()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        val repo = BridgeRepository.get(this)
        refreshPermissions()
        if (!hasBlePermissions) {
            requestRequiredPermissions()
        }

        setContent {
            val themeCfg by remember(repo) {
                repo.state
                    .map { Triple(it.config.uiTheme, it.config.colorMode, it.config.glassVariant) to it.config.appLanguage }
                    .distinctUntilChanged()
            }.collectAsStateWithLifecycle(
                initialValue = Triple(
                    repo.state.value.config.uiTheme,
                    repo.state.value.config.colorMode,
                    repo.state.value.config.glassVariant,
                ) to repo.state.value.config.appLanguage
            )
            val (visualTriple, appLanguage) = themeCfg
            val (uiTheme, colorMode, glassVariant) = visualTriple
            val sysDark = isSystemInDarkTheme()
            val isDark = when (colorMode) {
                ColorMode.DARK -> true
                ColorMode.LIGHT -> false
                ColorMode.SYSTEM -> sysDark
            }

            LaunchedEffect(isDark) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            HyperionTheme(
                uiTheme = uiTheme,
                colorMode = colorMode,
                glassVariant = glassVariant,
                appLanguage = appLanguage,
            ) {
                MainScreen(
                    repo = repo,
                    hasBlePermissions = hasBlePermissions,
                    hasOverlayPermission = hasOverlayPermission,
                    onRequestBlePermissions = ::requestRequiredPermissions,
                    onRequestOverlayPermission = ::openOverlaySettings,
                    onToggleService = { start ->
                        if (start) {
                            HyperionBridgeService.start(this)
                        } else {
                            HyperionBridgeService.stop(this)
                        }
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissions()
        val repo = BridgeRepository.get(this)
        repo.syncLanguageFromSystemSettings()
        repo.refreshSystemStatus()
    }

    private fun refreshPermissions() {
        val bleScan = ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) ==
            PackageManager.PERMISSION_GRANTED
        val bleConn = ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
        hasBlePermissions = bleScan && bleConn
        hasOverlayPermission = Settings.canDrawOverlays(this)
    }

    private fun requestRequiredPermissions() {
        val perms = mutableListOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permLauncher.launch(perms.toTypedArray())
    }

    private fun openOverlaySettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName"),
        )
        runCatching { startActivity(intent) }
    }
}
