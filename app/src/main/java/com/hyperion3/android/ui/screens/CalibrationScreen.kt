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
import com.hyperion3.android.i18n.LocalAppStrings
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
    val s = LocalAppStrings.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionCard(
            title = s.stickTuningTitle,
            subtitle = s.stickTuningSubtitle,
        ) {
            LabeledSlider(
                label = s.sliderPhysTravel,
                valueText = "${cfg.physTravel.roundToInt()} LSB",
                value = cfg.physTravel,
                range = 500f..1600f,
                onValueChange = { v -> onUpdateConfig { copy(physTravel = (v / 10f).roundToInt() * 10f) } },
            )
            LabeledSlider(
                label = s.sliderDeadzone,
                valueText = "%.2f".format(cfg.deadzone),
                value = cfg.deadzone,
                range = 0.0f..0.30f,
                onValueChange = { v -> onUpdateConfig { copy(deadzone = (v * 100f).roundToInt() / 100f) } },
            )
            LabeledSlider(
                label = s.sliderGamma,
                valueText = "%.2f".format(cfg.responseCurve),
                value = cfg.responseCurve,
                range = 0.50f..2.20f,
                onValueChange = { v -> onUpdateConfig { copy(responseCurve = (v * 20f).roundToInt() / 20f) } },
            )
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onRecalibrateSticks,
                shape = RoundedCornerShape(if (style.isGlass) 13.dp else 2.dp),
                colors = ButtonDefaults.buttonColors(containerColor = style.primary),
            ) {
                Text(s.btnRecalibrateCenter, color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }

        SectionCard(
            title = s.presetsCardTitle,
            subtitle = s.presetsCardSubtitle,
        ) {
            Text(s.presetsLabel, color = style.textSecondary, fontSize = 12.5.sp)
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
                        label = { Text(s.profileName(p.id, p.name), fontSize = 12.5.sp) },
                        shape = RoundedCornerShape(if (style.isGlass) 12.dp else 2.dp),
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
                label = s.sliderCameraSpeed,
                valueText = "${cfg.cameraSpeedPx.roundToInt()} ${s.cameraSpeedUnit}",
                value = cfg.cameraSpeedPx,
                range = 8f..65f,
                onValueChange = { v -> onUpdateConfig { copy(cameraSpeedPx = v.roundToInt().toFloat()) } },
            )
            SettingSwitchRow(
                title = s.switchNintendoLayoutTitle,
                subtitle = s.switchNintendoLayoutSubtitle,
                checked = cfg.nintendoLayout,
                onCheckedChange = { c -> onUpdateConfig { copy(nintendoLayout = c) } },
            )
            SettingSwitchRow(
                title = s.switchLeftStickDpadTitle,
                subtitle = s.switchLeftStickDpadSubtitle,
                checked = cfg.leftStickAsDpad,
                onCheckedChange = { c -> onUpdateConfig { copy(leftStickAsDpad = c) } },
            )
        }

        SectionCard(
            title = s.rumbleCardTitle,
            subtitle = s.rumbleCardSubtitle,
        ) {
            SettingSwitchRow(
                title = s.switchRumbleTitle,
                subtitle = s.switchRumbleSubtitle,
                checked = cfg.enableRumble,
                onCheckedChange = { c -> onUpdateConfig { copy(enableRumble = c) } },
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for ((kind, label) in listOf(
                    "left" to s.rumbleLeftPulse,
                    "right" to s.rumbleRightPulse,
                    "stereo" to s.rumbleStereo,
                    "click" to s.rumbleClick,
                )) {
                    OutlinedButton(
                        onClick = { onRumbleTest(kind) },
                        border = BorderStroke(1.dp, style.border),
                        shape = RoundedCornerShape(if (style.isGlass) 12.dp else 2.dp),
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
