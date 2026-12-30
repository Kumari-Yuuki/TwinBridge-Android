package com.hyperion3.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperion3.android.i18n.LocalAppStrings
import com.hyperion3.android.model.AppConfig
import com.hyperion3.android.model.BridgeUiState
import com.hyperion3.android.model.OutputMode
import com.hyperion3.android.model.SideTelemetry
import com.hyperion3.android.ui.components.SectionCard
import com.hyperion3.android.ui.components.SettingSwitchRow
import com.hyperion3.android.ui.theme.HyperionCardSurface
import com.hyperion3.android.ui.theme.LocalHyperionStyle

@Composable
fun OverviewScreen(
    uiState: BridgeUiState,
    isWide: Boolean,
    hasBlePermissions: Boolean,
    hasOverlayPermission: Boolean,
    onRequestBlePermissions: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onToggleService: (Boolean) -> Unit,
    onUpdateConfig: (AppConfig.() -> AppConfig) -> Unit,
    onToggleOverlayEditor: () -> Unit,
    onLaunchShizuku: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
) {
    val style = LocalHyperionStyle.current
    val s = LocalAppStrings.current

    if (isWide) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SideStatusCard(s.leftControllerTitle, uiState.left, style.leftAccent, Modifier.weight(1f))
            SideStatusCard(s.rightControllerTitle, uiState.right, style.rightAccent, Modifier.weight(1f))
        }
    } else {
        SideStatusCard(s.leftControllerTitle, uiState.left, style.leftAccent, Modifier.fillMaxWidth())
        SideStatusCard(s.rightControllerTitle, uiState.right, style.rightAccent, Modifier.fillMaxWidth())
    }

    SectionCard(
        title = s.coreServiceTitle,
        subtitle = s.coreServiceSubtitle,
    ) {
        if (!hasBlePermissions) {
            Button(
                onClick = onRequestBlePermissions,
                colors = ButtonDefaults.buttonColors(containerColor = style.warning),
                shape = RoundedCornerShape(if (style.isGlass) 13.dp else 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(s.btnGrantBleAndNotif, color = Color.Black, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
        }

        Button(
            onClick = { onToggleService(!uiState.serviceRunning) },
            enabled = hasBlePermissions,
            shape = RoundedCornerShape(if (style.isGlass) 13.dp else 2.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (uiState.serviceRunning) style.danger else style.success,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = if (uiState.serviceRunning) s.btnStopBridge else s.btnStartBridge,
                color = if (uiState.serviceRunning || !style.isDark) Color.White else Color(0xFF06160B),
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(Modifier.height(12.dp))
        val shizukuColor = when {
            uiState.shizuku.serviceBound -> style.success
            uiState.shizuku.running -> style.warning
            else -> style.textSecondary
        }
        val boxShape = RoundedCornerShape(style.rowCorner)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(style.bgInset, boxShape)
                .border(1.dp, shizukuColor.copy(alpha = 0.5f), boxShape)
                .padding(12.dp),
        ) {
            Text(
                text = "${s.shizukuStatusPrefix}${s.shizukuSummary(uiState.shizuku)}",
                color = shizukuColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            if (uiState.virtualGamepadActive) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = s.virtualXboxActiveHint,
                    color = style.success,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if ((uiState.shizuku.installed && !uiState.shizuku.running) || !uiState.shizuku.serviceBound) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (uiState.shizuku.installed && !uiState.shizuku.running) {
                        OutlinedButton(
                            onClick = onLaunchShizuku,
                            border = BorderStroke(1.dp, style.border),
                            shape = RoundedCornerShape(if (style.isGlass) 11.dp else 2.dp),
                        ) {
                            Text(
                                text = s.btnOpenShizuku,
                                color = if (style.isDark) style.primaryLight else style.primary,
                                fontSize = 12.5.sp,
                            )
                        }
                    }
                    if (!uiState.shizuku.serviceBound) {
                        Button(
                            onClick = onRequestShizukuPermission,
                            shape = RoundedCornerShape(if (style.isGlass) 11.dp else 2.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = style.primary),
                        ) {
                            Text(
                                text = if (uiState.shizuku.permissionGranted) s.btnReconnectInjector else s.btnAuthorizeShizuku,
                                color = Color.White,
                                fontSize = 12.5.sp,
                            )
                        }
                    }
                }
            }
        }
    }

    SectionCard(
        title = s.outputModeCardTitle,
        subtitle = s.outputModeCardSubtitle,
    ) {
        OutputMode.entries.forEach { mode ->
            val selected = uiState.config.outputMode == mode
            val rowShape = RoundedCornerShape(style.rowCorner)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(rowShape)
                    .background(
                        color = if (selected) style.primarySoft else style.bgInset,
                        shape = rowShape,
                    )
                    .border(
                        width = if (selected) 1.3.dp else 1.dp,
                        color = if (selected) style.primary.copy(alpha = 0.6f) else style.border,
                        shape = rowShape,
                    )
                    .clickable { onUpdateConfig { copy(outputMode = mode) } }
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = selected,
                    onClick = { onUpdateConfig { copy(outputMode = mode) } },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = style.primary,
                        unselectedColor = style.textSecondary,
                    ),
                )
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(
                        text = s.outputModeTitle(mode),
                        color = style.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                    )
                    Text(
                        text = s.outputModeSubtitle(mode),
                        color = style.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        SettingSwitchRow(
            title = s.dsuSwitchTitle,
            subtitle = "${s.dsuSwitchSubtitlePrefix}${uiState.dsuSubscribers}",
            checked = uiState.config.dsuEnabled,
            onCheckedChange = { c -> onUpdateConfig { copy(dsuEnabled = c) } },
        )

        Spacer(Modifier.height(6.dp))
        if (!hasOverlayPermission) {
            OutlinedButton(
                onClick = onRequestOverlayPermission,
                border = BorderStroke(1.dp, style.warning.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(if (style.isGlass) 13.dp else 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(s.btnGrantOverlay, color = style.warning, fontWeight = FontWeight.Medium)
            }
        } else {
            val profileLabel = s.profileName(uiState.config.activeProfileId, uiState.activeProfileName)
            Button(
                onClick = onToggleOverlayEditor,
                shape = RoundedCornerShape(if (style.isGlass) 13.dp else 2.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (uiState.overlayEditing) style.danger else style.primary,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (uiState.overlayEditing) {
                        s.btnCloseOverlayEditor
                    } else {
                        "${s.btnOpenOverlayEditorPrefix} ($profileLabel)"
                    },
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun SideStatusCard(
    title: String,
    side: SideTelemetry,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val style = LocalHyperionStyle.current
    val s = LocalAppStrings.current
    val dotColor = when {
        side.connected -> style.success
        side.connecting -> style.warning
        else -> style.textSecondary
    }
    val statusText = when {
        side.connected -> s.sideConnected
        side.connecting -> s.sideConnecting
        else -> s.sideWaiting
    }
    HyperionCardSurface(
        modifier = modifier,
        cornerRadius = style.cardCorner,
        active = side.connected,
        accentColor = accent,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    color = if (side.connected) accent else style.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
                val pillShape = RoundedCornerShape(if (style.isGlass) 12.dp else 2.dp)
                Box(
                    modifier = Modifier
                        .background(dotColor.copy(alpha = 0.14f), pillShape)
                        .border(1.dp, dotColor.copy(alpha = 0.42f), pillShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(statusText, color = dotColor, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                }
            }

            if (side.protocolLabel.isNotBlank()) {
                val protoShape = RoundedCornerShape(if (style.isGlass) 8.dp else 2.dp)
                Box(
                    modifier = Modifier
                        .background(style.primarySoft, protoShape)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = s.protocolLabel(side.protocolLabel),
                        color = if (style.isDark) style.primaryLight else style.primary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            val batStr = if (side.batteryPct >= 0) "${side.batteryPct}%${if (side.charging) " ⚡" else ""}" else "--"
            val hzStr = if (side.hz > 0f) "${"%.1f".format(side.hz)} Hz" else "-- Hz"
            Text(
                text = s.batteryAndRateFormat.format(batStr, hzStr),
                color = if (style.isDark) style.primaryLight else style.primary,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
            )
            if (side.address.isNotBlank()) {
                Text(
                    text = "MAC: ${side.address}",
                    color = style.textSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                )
            }
        }
    }
}
