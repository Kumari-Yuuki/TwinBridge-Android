package com.hyperion3.android.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hyperion3.android.i18n.LocalAppStrings
import com.hyperion3.android.model.LiveTelemetryState
import com.hyperion3.android.model.SideTelemetry
import com.hyperion3.android.protocol.Ns2Bit
import com.hyperion3.android.ui.components.SectionCard
import com.hyperion3.android.ui.theme.LocalHyperionStyle
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs

/**
 * Lifecycle-aware, leaf-isolated telemetry screen: high-frequency 60fps stick/button/IMU
 * updates only collect while STARTED and only recompose this composable scope.
 */
@Composable
fun InputTestScreen(
    telemetryFlow: StateFlow<LiveTelemetryState>,
    deadzone: Float,
    physTravel: Float,
    isWide: Boolean,
) {
    val telemetry by telemetryFlow.collectAsStateWithLifecycle()
    InputTestContent(
        telemetry = telemetry,
        deadzone = deadzone,
        physTravel = physTravel,
        isWide = isWide,
    )
}

@Composable
fun InputTestContent(
    telemetry: LiveTelemetryState,
    deadzone: Float,
    physTravel: Float,
    isWide: Boolean,
) {
    val s = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionCard(
            title = s.stickScopeTitle,
            subtitle = s.stickScopeSubtitle,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                StickScopeView(
                    label = s.leftStickLabel,
                    rawX = telemetry.left.rawX,
                    rawY = telemetry.left.rawY,
                    outX = telemetry.left.outX,
                    outY = telemetry.left.outY,
                    deadzone = deadzone,
                    physTravel = physTravel,
                    isLeft = true,
                    modifier = Modifier.weight(1f),
                )
                StickScopeView(
                    label = s.rightStickLabel,
                    rawX = telemetry.right.rawX,
                    rawY = telemetry.right.rawY,
                    outX = telemetry.right.outX,
                    outY = telemetry.right.outY,
                    deadzone = deadzone,
                    physTravel = physTravel,
                    isLeft = false,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(modifier = Modifier.weight(1.1f)) {
                    ButtonMatrixCard(telemetry.left.buttons or telemetry.right.buttons)
                }
                Box(modifier = Modifier.weight(0.9f)) {
                    ImuMonitorCard(telemetry.left, telemetry.right)
                }
            }
        } else {
            ButtonMatrixCard(telemetry.left.buttons or telemetry.right.buttons)
            ImuMonitorCard(telemetry.left, telemetry.right)
        }
    }
}

private fun formatFixed2(value: Float): String {
    val scaled = kotlin.math.round(value * 100f).toInt()
    val neg = scaled < 0
    val absVal = if (neg) -scaled else scaled
    val intPart = absVal / 100
    val fracPart = absVal % 100
    val prefix = if (neg) "-" else ""
    val frac = if (fracPart < 10) "0$fracPart" else "$fracPart"
    return "$prefix$intPart.$frac"
}

@Composable
private fun StickScopeView(
    label: String,
    rawX: Int,
    rawY: Int,
    outX: Float,
    outY: Float,
    deadzone: Float,
    physTravel: Float,
    isLeft: Boolean,
    modifier: Modifier = Modifier,
) {
    val style = LocalHyperionStyle.current
    val accent = if (isLeft) style.leftAccent else style.rightAccent
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = accent, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .size(144.dp)
                .drawWithCache {
                    val r = size.minDimension * 0.45f
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val bgBrush = if (style.isGlass) {
                        Brush.radialGradient(
                            colors = listOf(
                                if (style.isDark) Color(0x28FFFFFF) else Color(0xB8FFFFFF),
                                style.bgInset,
                            ),
                            center = Offset(c.x, c.y - r * 0.30f),
                            radius = r * 1.3f,
                        )
                    } else {
                        null
                    }
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    val ringColor = style.border.copy(alpha = if (style.isDark) 0.9f else 1f)
                    val crossColor = style.separator.copy(alpha = if (style.isDark) 0.95f else 0.9f)
                    onDrawBehind {
                        if (bgBrush != null) {
                            drawCircle(brush = bgBrush, radius = r, center = c)
                        } else {
                            drawCircle(color = style.bgInset, radius = r, center = c)
                        }
                        drawCircle(color = ringColor, radius = r, center = c, style = Stroke(width = 2.2f))
                        drawLine(crossColor, Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = 1.5f)
                        drawLine(crossColor, Offset(c.x, c.y - r), Offset(c.x, c.y + r), strokeWidth = 1.5f)
                        if (deadzone > 0f) {
                            drawCircle(
                                color = style.warning.copy(alpha = 0.65f),
                                radius = r * deadzone.coerceIn(0f, 0.9f),
                                center = c,
                                style = Stroke(width = 2f, pathEffect = dashEffect),
                            )
                        }
                    }
                },
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val r = size.minDimension * 0.45f
                val c = Offset(size.width / 2f, size.height / 2f)
                val travel = physTravel.coerceAtLeast(100f)
                val rawNx = ((rawX - 2048f) / travel).coerceIn(-1f, 1f)
                val rawNy = ((rawY - 2048f) / travel).coerceIn(-1f, 1f)
                drawCircle(
                    color = style.warning,
                    radius = 5f,
                    center = Offset(c.x + rawNx * r, c.y - rawNy * r),
                )
                val pt = Offset(c.x + outX * r, c.y - outY * r)
                drawCircle(
                    color = accent.copy(alpha = 0.28f),
                    radius = 15f,
                    center = pt,
                )
                drawLine(accent, c, pt, strokeWidth = 2.4f)
                drawCircle(color = accent, radius = 7.5f, center = pt)
                drawCircle(color = Color.White, radius = 7.5f, center = pt, style = Stroke(width = 1.6f))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "RAW($rawX, $rawY) -> OUT(${formatFixed2(outX)}, ${formatFixed2(outY)})",
            color = style.textSecondary,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.5.sp,
        )
    }
}

private val ALL_NS2_BADGES = listOf(
    "A" to Ns2Bit.A,
    "B" to Ns2Bit.B,
    "X" to Ns2Bit.X,
    "Y" to Ns2Bit.Y,
    "↑" to Ns2Bit.UP,
    "↓" to Ns2Bit.DOWN,
    "←" to Ns2Bit.LEFT,
    "→" to Ns2Bit.RIGHT,
    "L" to Ns2Bit.L,
    "ZL" to Ns2Bit.ZL,
    "R" to Ns2Bit.R,
    "ZR" to Ns2Bit.ZR,
    "L3" to Ns2Bit.LS,
    "R3" to Ns2Bit.RS,
    "-" to Ns2Bit.MINUS,
    "+" to Ns2Bit.PLUS,
    "HOME" to Ns2Bit.HOME,
    "CAP" to Ns2Bit.CAPTURE,
    "C" to Ns2Bit.C,
    "SL-L" to Ns2Bit.SL_L,
    "SR-L" to Ns2Bit.SR_L,
    "SL-R" to Ns2Bit.SL_R,
    "SR-R" to Ns2Bit.SR_R,
    "GL" to Ns2Bit.GL,
    "GR" to Ns2Bit.GR,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ButtonMatrixCard(activeBits: Int) {
    val style = LocalHyperionStyle.current
    val s = LocalAppStrings.current
    SectionCard(
        title = s.buttonMatrixTitle,
        subtitle = s.buttonMatrixSubtitle,
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for ((name, bit) in ALL_NS2_BADGES) {
                val on = (activeBits and bit) != 0
                val keyShape = RoundedCornerShape(if (style.isGlass) 11.dp else 2.dp)
                Box(
                    modifier = Modifier
                        .background(
                            color = if (on) style.primary else style.bgInset,
                            shape = keyShape,
                        )
                        .border(
                            width = 1.dp,
                            color = if (on) style.primary else style.border,
                            shape = keyShape,
                        )
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = name,
                        color = if (on) Color.White else style.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun ImuMonitorCard(left: SideTelemetry, right: SideTelemetry) {
    val style = LocalHyperionStyle.current
    val s = LocalAppStrings.current
    val useRight = right.connected && (right.hasImu || !left.hasImu)
    val imu = if (useRight) right.imu else left.imu
    val sourceLabel = when {
        right.connected && right.hasImu -> s.imuSourceRight
        left.connected && left.hasImu -> s.imuSourceLeft
        right.connected || left.connected -> s.imuSourceWaiting
        else -> s.imuSourceDisconnected
    }
    val sourceColor = when {
        (right.connected && right.hasImu) || (left.connected && left.hasImu) -> style.success
        right.connected || left.connected -> style.warning
        else -> style.textSecondary
    }
    SectionCard(
        title = s.imuCardTitle,
        subtitle = s.imuCardSubtitle,
    ) {
        val pillShape = RoundedCornerShape(if (style.isGlass) 10.dp else 2.dp)
        Box(
            modifier = Modifier
                .background(sourceColor.copy(alpha = 0.14f), pillShape)
                .border(1.dp, sourceColor.copy(alpha = 0.42f), pillShape)
                .padding(horizontal = 9.dp, vertical = 4.dp),
        ) {
            Text(
                text = "${s.imuSourcePrefix}$sourceLabel",
                color = sourceColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(10.dp))
        ImuAxisRow("Accel X", imu.ax / 4096f, 2.0f, "g")
        ImuAxisRow("Accel Y", imu.ay / 4096f, 2.0f, "g")
        ImuAxisRow("Accel Z", imu.az / 4096f, 2.0f, "g")
        Spacer(Modifier.height(6.dp))
        ImuAxisRow("Gyro X", imu.gx / 16.384f, 250f, "°/s")
        ImuAxisRow("Gyro Y", imu.gy / 16.384f, 250f, "°/s")
        ImuAxisRow("Gyro Z", imu.gz / 16.384f, 250f, "°/s")
    }
}

@Composable
private fun ImuAxisRow(label: String, value: Float, maxAbs: Float, unit: String) {
    val style = LocalHyperionStyle.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = style.textSecondary,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(0.28f),
        )
        LinearProgressIndicator(
            progress = { (abs(value) / maxAbs).coerceIn(0f, 1f) },
            color = if (style.isDark) style.primaryLight else style.primary,
            trackColor = style.bgInset,
            modifier = Modifier
                .weight(0.45f)
                .height(7.dp)
                .clip(RoundedCornerShape(if (style.isGlass) 4.dp else 0.dp)),
        )
        Text(
            text = "${formatFixed2(value)} $unit",
            color = style.textPrimary,
            fontSize = 11.5.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .weight(0.27f)
                .padding(start = 8.dp),
        )
    }
}
