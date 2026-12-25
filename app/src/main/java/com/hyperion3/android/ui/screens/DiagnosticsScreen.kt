package com.hyperion3.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperion3.android.model.BridgeUiState
import com.hyperion3.android.ui.components.SectionCard
import com.hyperion3.android.ui.components.StatusChip
import com.hyperion3.android.ui.theme.LocalHyperionStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiagnosticsScreen(
    uiState: BridgeUiState,
    hasBlePermissions: Boolean,
    hasOverlayPermission: Boolean,
    onRefreshStatus: () -> Unit,
    onClearLogs: () -> Unit,
) {
    val style = LocalHyperionStyle.current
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
                shape = RoundedCornerShape(if (style.isGlass) 12.dp else 9.dp),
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
                TipRow("• 电量与陀螺仪修复：官方 Joy-Con 2 连接后每 90s 短采样 0x000E 校准 0..9 真实电量；检测到全零体感帧会自动重发 0x0C (0x37)。")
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
                val text = if (uiState.logs.isEmpty()) "暂无日志" else uiState.logs.joinToString("\n")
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
                shape = RoundedCornerShape(if (style.isGlass) 12.dp else 9.dp),
            ) {
                Text("清空日志", color = style.textPrimary, fontSize = 12.5.sp)
            }
        }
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
