package com.hyperion3.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperion3.android.ui.theme.HyperionCardSurface
import com.hyperion3.android.ui.theme.LocalHyperionStyle

@Composable
fun SectionCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val style = LocalHyperionStyle.current
    HyperionCardSurface(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = style.cardCorner,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = style.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    color = style.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.5.sp,
                )
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    val style = LocalHyperionStyle.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, color = style.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            Text(
                text = valueText,
                color = if (style.isDark) style.primaryLight else style.primary,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = if (style.isGlass) Color.White else style.primary,
                activeTrackColor = style.primary,
                inactiveTrackColor = style.segTrack,
            ),
        )
    }
}

@Composable
fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val style = LocalHyperionStyle.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = style.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = style.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = if (style.isGlass) style.success else style.primary,
                uncheckedTrackColor = style.segTrack,
                uncheckedThumbColor = if (style.isDark) Color(0xFFD1D5DB) else Color.White,
                uncheckedBorderColor = style.border,
            ),
        )
    }
}

@Composable
fun StatusChip(label: String, ok: Boolean) {
    val style = LocalHyperionStyle.current
    val col = if (ok) style.success else style.warning
    val shape = RoundedCornerShape(if (style.isGlass) 12.dp else 2.dp)
    Box(
        modifier = Modifier
            .background(col.copy(alpha = 0.14f), shape)
            .border(1.dp, col.copy(alpha = 0.45f), shape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = "${if (ok) "●" else "○"} $label",
            color = col,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
