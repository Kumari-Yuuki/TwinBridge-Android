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
            title = "运行环境与权限自检",
            subtitle = "开箱即用状态面板：绿色表示已就绪，琥珀色表示需按提示授予权限或启动服务。",
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatusChip("蓝牙与通知权限", hasBlePermissions)
                StatusChip("悬浮窗权限", hasOverlayPermission)
                StatusChip("BLE 后台桥接", uiState.serviceRunning)
                StatusChip("Shizuku 注入服务", uiState.shizuku.serviceBound)
                StatusChip("UHID 虚拟 Xbox", uiState.virtualGamepadActive)
                StatusChip("DSU UDP :26760", uiState.serviceRunning && uiState.config.dsuEnabled)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onRefreshStatus,
                border = BorderStroke(1.dp, style.border),
                shape = RoundedCornerShape(if (style.isGlass) 12.dp else 2.dp),
            ) {
                Text(
                    text = "刷新系统状态",
                    color = if (style.isDark) style.primaryLight else style.primary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        SectionCard(
            title = "官方 Joy-Con 2 与折叠屏使用贴士",
            subtitle = "协议安全保障与常见连接排障",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TipRow("• 保留 Switch 2 配对：本应用绝不发送 0x15 蓝牙配对指令，随时可无缝切回主机。")
                TipRow("• 电量与陀螺仪修复：官方 Joy-Con 2 连接后每 90s 短采样 0x000E 校准 0..8 档真实电量与充电状态；检测到全零体感帧会自动重发 0x0C (0x37)。")
                TipRow("• 若反复断开：请在 Android 系统蓝牙设置中取消官方 Joy-Con 2 的历史配对记录（无需与手机配对，由本应用直连 BLE）。")
                TipRow("• 蓝牙重启自愈：系统蓝牙关闭/开启时自动释放旧 GATT 会话并在恢复后重新扫描。")
                TipRow("• vivo X Fold 5 适配：外屏自动使用底部悬浮胶囊导航，展开内屏自动切换左侧悬浮玻璃侧栏；触屏映射预设自动区分内外屏。")
            }
        }

        SectionCard(
            title = "BLE & Shizuku 实时诊断日志",
            subtitle = "保留最近 120 条运行记录",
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
                val text = remember(uiState.logs) {
                    if (uiState.logs.isEmpty()) "暂无日志" else uiState.logs.joinToString("\n")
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
                Text("清空日志", color = style.textPrimary, fontSize = 12.5.sp)
            }
        }

        SectionCard(
            title = "关于 TwinBridge",
            subtitle = "免 Root · 低延迟 Android 分体手柄桥接中心 · 基于 GPL-3.0 协议免费开源",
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
                        text = "开源免费软件。如果 TwinBridge 对你有帮助，欢迎给项目点 Star 或自愿赞赏支持持续维护。",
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
                    Text("GitHub 主页", color = style.textPrimary, fontSize = 12.5.sp)
                }
                OutlinedButton(
                    onClick = { openExternalUrl(ISSUES_URL) },
                    border = BorderStroke(1.dp, style.border),
                    shape = btnShape,
                ) {
                    Text("反馈问题", color = style.textPrimary, fontSize = 12.5.sp)
                }
                OutlinedButton(
                    onClick = { showSponsorDialog = true },
                    border = BorderStroke(1.dp, style.border),
                    shape = btnShape,
                ) {
                    Text("支持项目 ☕", color = style.textPrimary, fontSize = 12.5.sp)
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
                    text = "支持 TwinBridge ☕",
                    color = style.textPrimary,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "TwinBridge 基于 GPL-3.0 协议完全免费开源。赞赏纯属自愿，全部功能始终免费开放；如果它帮到了你，欢迎扫码或通过 Ko-fi 支持后续维护。",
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
                        label = "微信支付",
                        shape = qrShape,
                        borderColor = style.border,
                        modifier = Modifier.weight(1f),
                    )
                    SponsorQrTile(
                        resId = R.drawable.sponsor_alipay,
                        label = "支付宝",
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
                        text = "前往 Ko-fi 赞赏 ☕",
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
                        Text("GitHub 赞赏页", color = style.textPrimary, fontSize = 12.5.sp)
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, style.border),
                        shape = btnShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("关闭", color = style.textPrimary, fontSize = 12.5.sp)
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
