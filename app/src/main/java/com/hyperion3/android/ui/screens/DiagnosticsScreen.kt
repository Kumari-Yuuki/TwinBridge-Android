package com.hyperion3.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.hyperion3.android.BuildConfig
import com.hyperion3.android.R
import com.hyperion3.android.i18n.LocalAppStrings
import com.hyperion3.android.model.BridgeUiState
import com.hyperion3.android.ui.components.SectionCard
import com.hyperion3.android.ui.components.StatusChip
import com.hyperion3.android.ui.theme.HyperionCardSurface
import com.hyperion3.android.ui.theme.LocalHyperionStyle

internal const val REPO_URL = "https://github.com/Kumari-Yuuki/TwinBridge-Android"
internal const val ISSUES_URL = "https://github.com/Kumari-Yuuki/TwinBridge-Android/issues"
internal const val SPONSOR_URL = "https://github.com/Kumari-Yuuki/TwinBridge-Android#sponsor"
internal const val KOFI_URL = "https://ko-fi.com/kumariyuuki"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiagnosticsScreen(
    uiState: BridgeUiState,
    hasBlePermissions: Boolean,
    hasOverlayPermission: Boolean,
    onRefreshStatus: () -> Unit,
    onClearLogs: () -> Unit,
    onOpenUrl: ((String) -> Unit)? = null,
) {
    val style = LocalHyperionStyle.current
    val s = LocalAppStrings.current
    val uriHandler = LocalUriHandler.current
    var showSponsorDialog by remember { mutableStateOf(false) }
    val openExternalUrl: (String) -> Unit = { url ->
        if (onOpenUrl != null) {
            onOpenUrl(url)
        } else {
            runCatching { uriHandler.openUri(url) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionCard(
            title = s.diagEnvTitle,
            subtitle = s.diagEnvSubtitle,
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatusChip(s.chipBleNotif, hasBlePermissions)
                StatusChip(s.chipOverlay, hasOverlayPermission)
                StatusChip(s.chipBleService, uiState.serviceRunning)
                StatusChip(s.chipShizukuService, uiState.shizuku.serviceBound)
                StatusChip(s.chipUhidXbox, uiState.virtualGamepadActive)
                StatusChip(s.chipDsuUdp, uiState.serviceRunning && uiState.config.dsuEnabled)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onRefreshStatus,
                border = BorderStroke(1.dp, style.border),
                shape = RoundedCornerShape(if (style.isGlass) 12.dp else 2.dp),
            ) {
                Text(
                    text = s.btnRefreshStatus,
                    color = if (style.isDark) style.primaryLight else style.primary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        SectionCard(
            title = s.diagTipsTitle,
            subtitle = s.diagTipsSubtitle,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TipRow(s.tipKeepPairing)
                TipRow(s.tipBatteryImu)
                TipRow(s.tipDisconnectLoop)
                TipRow(s.tipBluetoothRestart)
                TipRow(s.tipFoldableAdapt)
            }
        }

        SectionCard(
            title = s.diagLogsTitle,
            subtitle = s.diagLogsSubtitle,
        ) {
            val scroll = rememberScrollState()
            val logShape = RoundedCornerShape(style.rowCorner)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 320.dp)
                    .background(style.logBg, logShape)
                    .border(1.dp, style.border, logShape)
                    .padding(12.dp)
                    .verticalScroll(scroll),
            ) {
                val text = remember(uiState.logs, s.logsEmpty) {
                    if (uiState.logs.isEmpty()) s.logsEmpty else uiState.logs.joinToString("\n")
                }
                Text(
                    text = text,
                    color = style.textSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onClearLogs,
                border = BorderStroke(1.dp, style.border),
                shape = RoundedCornerShape(if (style.isGlass) 12.dp else 2.dp),
            ) {
                Text(s.btnClearLogs, color = style.textPrimary, fontSize = 12.5.sp)
            }
        }

        SectionCard(
            title = s.aboutTitle,
            subtitle = s.aboutSubtitle,
        ) {
            val badgeShape = RoundedCornerShape(style.pillCorner)
            val badgeBorder = if (style.isGlass) {
                Modifier
            } else {
                Modifier.border(1.dp, style.border, badgeShape)
            }
            val btnShape = RoundedCornerShape(if (style.isGlass) 12.dp else 2.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "TwinBridge v${BuildConfig.VERSION_NAME}",
                        color = style.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = s.aboutDesc,
                        color = style.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.5.sp,
                    )
                }
                Text(
                    text = "GPL-3.0",
                    color = if (style.isDark) style.primaryLight else style.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .background(style.primarySoft, badgeShape)
                        .then(badgeBorder)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { openExternalUrl(REPO_URL) },
                    border = BorderStroke(1.dp, style.border),
                    shape = btnShape,
                ) {
                    Text(s.btnGithubHome, color = style.textPrimary, fontSize = 12.5.sp)
                }
                OutlinedButton(
                    onClick = { openExternalUrl(ISSUES_URL) },
                    border = BorderStroke(1.dp, style.border),
                    shape = btnShape,
                ) {
                    Text(s.btnReportIssue, color = style.textPrimary, fontSize = 12.5.sp)
                }
                OutlinedButton(
                    onClick = { showSponsorDialog = true },
                    border = BorderStroke(1.dp, style.border),
                    shape = btnShape,
                ) {
                    Text(s.btnSupportProject, color = style.textPrimary, fontSize = 12.5.sp)
                }
            }
        }
    }

    if (showSponsorDialog) {
        SponsorDialog(
            onOpenUrl = openExternalUrl,
            onDismiss = { showSponsorDialog = false },
        )
    }
}

@Composable
private fun SponsorDialog(
    onOpenUrl: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = LocalHyperionStyle.current
    val s = LocalAppStrings.current
    val cardCorner = if (style.isGlass) 20.dp else 0.dp
    val qrShape = RoundedCornerShape(if (style.isGlass) 12.dp else 2.dp)
    val btnShape = RoundedCornerShape(if (style.isGlass) 12.dp else 2.dp)
    val dialogSurface = if (style.isGlass) {
        if (style.isDark) Color(0xF01C2232) else Color(0xF5F3F6FB)
    } else {
        style.bgCard
    }

    Dialog(onDismissRequest = onDismiss) {
        HyperionCardSurface(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = cardCorner,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(dialogSurface)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = s.sponsorTitle,
                    color = style.textPrimary,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = s.sponsorDesc,
                    color = style.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SponsorQrTile(
                        resId = R.drawable.sponsor_wechat,
                        label = s.sponsorWechat,
                        shape = qrShape,
                        borderColor = style.border,
                        modifier = Modifier.weight(1f),
                    )
                    SponsorQrTile(
                        resId = R.drawable.sponsor_alipay,
                        label = s.sponsorAlipay,
                        shape = qrShape,
                        borderColor = style.border,
                        modifier = Modifier.weight(1f),
                    )
                }
                Button(
                    onClick = { onOpenUrl(KOFI_URL) },
                    shape = btnShape,
                    colors = ButtonDefaults.buttonColors(containerColor = style.primary),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = s.sponsorKofiBtn,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onOpenUrl(SPONSOR_URL) },
                        border = BorderStroke(1.dp, style.border),
                        shape = btnShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(s.sponsorGithubBtn, color = style.textPrimary, fontSize = 12.5.sp)
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, style.border),
                        shape = btnShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(s.btnClose, color = style.textPrimary, fontSize = 12.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SponsorQrTile(
    resId: Int,
    label: String,
    shape: RoundedCornerShape,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(Color.White, shape)
            .border(1.dp, borderColor, shape)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Image(
            painter = painterResource(resId),
            contentDescription = label,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
        )
        Text(
            text = label,
            color = Color(0xFF111827),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TipRow(text: String) {
    val style = LocalHyperionStyle.current
    Text(
        text = text,
        color = style.textSecondary,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
    )
}
