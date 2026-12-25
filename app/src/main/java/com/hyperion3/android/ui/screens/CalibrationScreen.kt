package com.hyperion3.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperion3.android.model.AppConfig
import com.hyperion3.android.model.BridgeUiState
import com.hyperion3.android.output.TouchProfile
import com.hyperion3.android.ui.components.LabeledSlider
import com.hyperion3.android.ui.components.SectionCard
import com.hyperion3.android.ui.components.SettingSwitchRow
import com.hyperion3.android.ui.theme.LocalHyperionStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalibrationRumbleScreen(
    uiState: BridgeUiState,
    profiles: List<TouchProfile>,
    onUpdateConfig: (AppConfig.() -> AppConfig) -> Unit,
    onRecalibrateSticks: () -> Unit,
    onRumbleTest: (String) -> Unit,
) {
    val cfg = uiState.config
    val style = LocalHyperionStyle.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionCard(
            title = "摇杆手感与校准",
            subtitle = "严格按设定 phys_travel 满幅缩放（已避免回弹行程锁死），默认低死区 0.02。",
        ) {
            LabeledSlider(
                label = "物理行程标定 (phys_travel)",
                valueText = "${cfg.physTravel.roundToInt()} LSB",
                value = cfg.physTravel,
                range = 500f..1600f,
                onValueChange = { v -> onUpdateConfig { copy(physTravel = (v / 10f).roundToInt() * 10f) } },
            )
            LabeledSlider(
                label = "2D 圆形径向死区 (Deadzone)",
                valueText = "%.2f".format(cfg.deadzone),
                value = cfg.deadzone,
                range = 0.0f..0.30f,
                onValueChange = { v -> onUpdateConfig { copy(deadzone = (v * 100f).roundToInt() / 100f) } },
            )
            LabeledSlider(
                label = "响应曲线指数 (Gamma)",
                valueText = "%.2f".format(cfg.responseCurve),
                value = cfg.responseCurve,
                range = 0.50f..2.20f,
                onValueChange = { v -> onUpdateConfig { copy(responseCurve = (v * 20f).roundToInt() / 20f) } },
            )
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onRecalibrateSticks,
                shape = RoundedCornerShape(if (style.isGlass) 13.dp else 9.dp),
                colors = ButtonDefaults.buttonColors(containerColor = style.primary),
            ) {
                Text("重新捕获静止中心", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }

        SectionCard(
            title = "按键、触屏映射预设与模拟器选项",
            subtitle = "GL / GR 背键请使用手柄板载 T + GL/GR 或 KeyLinker 映射到任意常规键。",
        ) {
            Text("触屏预设方案 (Shizuku 触屏模式)", color = style.textSecondary, fontSize = 12.5.sp)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (p in profiles) {
                    val selected = p.id == cfg.activeProfileId
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdateConfig { copy(activeProfileId = p.id) } },
                        label = { Text(p.name, fontSize = 12.5.sp) },
                        shape = RoundedCornerShape(if (style.isGlass) 12.dp else 8.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = style.bgInset,
                            labelColor = style.textPrimary,
                            selectedContainerColor = style.primary,
                            selectedLabelColor = Color.White,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = style.border,
                            selectedBorderColor = style.primary,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            LabeledSlider(
                label = "右摇杆视角滑动速度",
                valueText = "${cfg.cameraSpeedPx.roundToInt()} px/帧",
                value = cfg.cameraSpeedPx,
                range = 8f..65f,
                onValueChange = { v -> onUpdateConfig { copy(cameraSpeedPx = v.roundToInt().toFloat()) } },
            )
            SettingSwitchRow(
                title = "任天堂 ABXY 文字位置 (A=A / B=B)",
                subtitle = "关闭时按 Xbox 手柄物理键位布局（下=确认 A / 右=返回 B）",
                checked = cfg.nintendoLayout,
                onCheckedChange = { c -> onUpdateConfig { copy(nintendoLayout = c) } },
            )
            SettingSwitchRow(
                title = "左摇杆同步映射十字键（复古街机模式）",
                subtitle = "仅在 Shizuku 模拟器按键模式生效：方便老式 2D 游戏用摇杆走位",
                checked = cfg.leftStickAsDpad,
                onCheckedChange = { c -> onUpdateConfig { copy(leftStickAsDpad = c) } },
            )
        }

        SectionCard(
            title = "HD 震动 2 测试工坊",
            subtitle = "GATT 0x0012 3 子帧高频/低频独立调制测试",
        ) {
            SettingSwitchRow(
                title = "启用 HD 震动 2",
                subtitle = "支持测试脉冲和清脆 LRA 触觉点击",
                checked = cfg.enableRumble,
                onCheckedChange = { c -> onUpdateConfig { copy(enableRumble = c) } },
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for ((kind, label) in listOf(
                    "left" to "左手脉冲",
                    "right" to "右手脉冲",
                    "stereo" to "双侧立体声",
                    "click" to "LRA 清脆点击",
                )) {
                    OutlinedButton(
                        onClick = { onRumbleTest(kind) },
                        border = BorderStroke(1.dp, style.border),
                        shape = RoundedCornerShape(if (style.isGlass) 12.dp else 9.dp),
                    ) {
                        Text(
                            text = label,
                            color = if (style.isDark) style.primaryLight else style.primary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}
