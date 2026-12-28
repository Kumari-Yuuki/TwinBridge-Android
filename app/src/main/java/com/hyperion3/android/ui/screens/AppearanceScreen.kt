package com.hyperion3.android.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperion3.android.model.BridgeUiState
import com.hyperion3.android.model.ColorMode
import com.hyperion3.android.model.GlassVariant
import com.hyperion3.android.model.UiTheme
import com.hyperion3.android.ui.components.SectionCard
import com.hyperion3.android.ui.theme.GlidingSegmentedControl
import com.hyperion3.android.ui.theme.LocalHyperionStyle

private enum class PreviewKind {
    STYLE_GLASS,
    STYLE_STEAM,
    MODE_LIGHT,
    MODE_DARK,
    MODE_SYSTEM,
}

@Composable
fun AppearanceScreen(
    uiState: BridgeUiState,
    isWide: Boolean,
    onSelectTheme: (UiTheme) -> Unit,
    onSelectColorMode: (ColorMode) -> Unit,
    onSelectGlassVariant: (GlassVariant) -> Unit,
) {
    val cfg = uiState.config
    val style = LocalHyperionStyle.current
    val sysDark = isSystemInDarkTheme()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionCard(
            title = "界面设计语言",
            subtitle = "两种风格拥有各自完整的层级结构、控件质感与同心圆角体系，切换后立即生效并自动保存。",
        ) {
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppearancePreviewCard(
                        title = "Apple 液态玻璃",
                        subtitle = "WWDC25 / iOS 26 规范：悬浮玻璃导航 + 柔雾卡片，\n告别多层叠玻璃眩光",
                        selected = cfg.uiTheme == UiTheme.LIQUID_GLASS,
                        previewKind = PreviewKind.STYLE_GLASS,
                        isDark = style.isDark,
                        onClick = { onSelectTheme(UiTheme.LIQUID_GLASS) },
                        modifier = Modifier.weight(1f),
                    )
                    AppearancePreviewCard(
                        title = "Steam 经典",
                        subtitle = "客户端设置风格：停靠式直角侧栏与高对比锐利卡片",
                        selected = cfg.uiTheme == UiTheme.STEAM,
                        previewKind = PreviewKind.STYLE_STEAM,
                        isDark = style.isDark,
                        onClick = { onSelectTheme(UiTheme.STEAM) },
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppearancePreviewCard(
                        title = "Apple 液态玻璃",
                        subtitle = "WWDC25 / iOS 26 规范：悬浮玻璃导航 + 柔雾卡片，\n告别多层叠玻璃眩光",
                        selected = cfg.uiTheme == UiTheme.LIQUID_GLASS,
                        previewKind = PreviewKind.STYLE_GLASS,
                        isDark = style.isDark,
                        onClick = { onSelectTheme(UiTheme.LIQUID_GLASS) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AppearancePreviewCard(
                        title = "Steam 经典",
                        subtitle = "客户端设置风格：停靠式直角侧栏与高对比锐利卡片",
                        selected = cfg.uiTheme == UiTheme.STEAM,
                        previewKind = PreviewKind.STYLE_STEAM,
                        isDark = style.isDark,
                        onClick = { onSelectTheme(UiTheme.STEAM) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        SectionCard(
            title = "明暗外观",
            subtitle = "浅色、深色与跟随系统同时适用于「Apple 液态玻璃」与「Steam 经典」，并同步系统状态栏。",
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppearancePreviewCard(
                    title = "浅色模式",
                    subtitle = "日光浅雾画布",
                    selected = cfg.colorMode == ColorMode.LIGHT,
                    previewKind = PreviewKind.MODE_LIGHT,
                    isDark = false,
                    compact = true,
                    onClick = { onSelectColorMode(ColorMode.LIGHT) },
                    modifier = Modifier.weight(1f),
                )
                AppearancePreviewCard(
                    title = "深色模式",
                    subtitle = "石墨暗色低眩光",
                    selected = cfg.colorMode == ColorMode.DARK,
                    previewKind = PreviewKind.MODE_DARK,
                    isDark = true,
                    compact = true,
                    onClick = { onSelectColorMode(ColorMode.DARK) },
                    modifier = Modifier.weight(1f),
                )
                AppearancePreviewCard(
                    title = "跟随系统",
                    subtitle = if (sysDark) "当前：深色" else "当前：浅色",
                    selected = cfg.colorMode == ColorMode.SYSTEM,
                    previewKind = PreviewKind.MODE_SYSTEM,
                    isDark = sysDark,
                    compact = true,
                    onClick = { onSelectColorMode(ColorMode.SYSTEM) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        SectionCard(
            title = "液态玻璃材质与实时状态",
            subtitle = "对应 iOS 26 / macOS Tahoe 26.1 外观设置中的通透 (Clear) 与柔和对比 (Tinted) 档位。",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "悬浮导航与卡片通透度",
                        color = style.textPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (cfg.uiTheme == UiTheme.LIQUID_GLASS) {
                            "通透模式保留更多背景极光折射；柔和对比模式提高文字与按钮可读性。"
                        } else {
                            "当前处于 Steam 经典风格；切换回「Apple 液态玻璃」后材质档位立即呈现。"
                        },
                        color = style.textSecondary,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    GlidingSegmentedControl(
                        options = GlassVariant.entries,
                        selected = cfg.glassVariant,
                        labelOf = { it.fullLabel },
                        onSelect = onSelectGlassVariant,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                val summaryShape = RoundedCornerShape(style.rowCorner)
                val resolvedPolar = if (style.isDark) "深色" else "浅色"
                val sysNote = if (cfg.colorMode == ColorMode.SYSTEM) "（跟随系统 -> $resolvedPolar）" else ""
                val matNote = if (cfg.uiTheme == UiTheme.LIQUID_GLASS) " · ${cfg.glassVariant.shortLabel}" else ""
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(style.primarySoft, summaryShape)
                        .border(1.dp, style.primary.copy(alpha = 0.35f), summaryShape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "当前生效：${cfg.uiTheme.fullLabel} · ${cfg.colorMode.fullLabel}$matNote$sysNote",
                        color = if (style.isDark) style.primaryLight else style.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearancePreviewCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    previewKind: PreviewKind,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val style = LocalHyperionStyle.current
    val shape = RoundedCornerShape(if (style.isGlass) 15.dp else 2.dp)
    val innerRadius = if (style.isGlass) 10.dp else 0.dp
    val checkShape = if (style.isGlass) CircleShape else RoundedCornerShape(2.dp)
    val borderColor by animateColorAsState(
        targetValue = if (selected) style.primary else style.border,
        animationSpec = tween(200),
        label = "previewBorder",
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) style.primarySoft else style.bgInset,
        animationSpec = tween(200),
        label = "previewBg",
    )

    Column(
        modifier = modifier
            .clip(shape)
            .background(bgColor, shape)
            .border(if (selected) 1.6.dp else 1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(if (compact) 8.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 58.dp else 74.dp)
                .clip(RoundedCornerShape(innerRadius))
                .border(1.dp, style.border.copy(alpha = 0.65f), RoundedCornerShape(innerRadius)),
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                when (previewKind) {
                    PreviewKind.STYLE_GLASS -> drawGlassWindowPreview(isDark)
                    PreviewKind.STYLE_STEAM -> drawSteamWindowPreview(isDark)
                    PreviewKind.MODE_LIGHT -> drawPolarityPreview(isDark = false)
                    PreviewKind.MODE_DARK -> drawPolarityPreview(isDark = true)
                    PreviewKind.MODE_SYSTEM -> drawSplitPolarityPreview()
                }
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(18.dp)
                        .clip(checkShape)
                        .background(style.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = style.textPrimary,
                fontSize = if (compact) 12.5.sp else 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = style.textSecondary,
                fontSize = if (compact) 10.5.sp else 11.5.sp,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 14.sp,
            )
        }
    }
}

private fun DrawScope.drawGlassWindowPreview(isDark: Boolean) {
    val base = if (isDark) {
        listOf(Color(0xFF0A1426), Color(0xFF10203E), Color(0xFF0A1120))
    } else {
        listOf(Color(0xFFC8E4FF), Color(0xFFE2E8FF), Color(0xFFFCE8D5))
    }
    drawRect(Brush.linearGradient(base, Offset.Zero, Offset(size.width, size.height)))
    drawCircle(
        color = (if (isDark) Color(0xFF0EA5E9) else Color(0xFF38BDF8)).copy(alpha = 0.55f),
        radius = size.minDimension * 0.72f,
        center = Offset(size.width * 0.16f, size.height * 0.24f),
    )
    drawCircle(
        color = (if (isDark) Color(0xFF6366F1) else Color(0xFF818CF8)).copy(alpha = 0.45f),
        radius = size.minDimension * 0.65f,
        center = Offset(size.width * 0.85f, size.height * 0.80f),
    )
    val sbW = size.width * 0.26f
    val sbTopLeft = Offset(size.width * 0.05f, size.height * 0.10f)
    val sbSize = Size(sbW, size.height * 0.80f)
    drawRoundRect(
        color = if (isDark) Color(0x66313A52) else Color(0x99FFFFFF),
        topLeft = sbTopLeft,
        size = sbSize,
        cornerRadius = CornerRadius(12f, 12f),
    )
    drawRoundRect(
        color = if (isDark) Color(0x70FFFFFF) else Color(0xE0FFFFFF),
        topLeft = sbTopLeft,
        size = sbSize,
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(width = 1.5f),
    )
    drawRoundRect(
        color = if (isDark) Color(0x45FFFFFF) else Color(0xCCFFFFFF),
        topLeft = Offset(sbTopLeft.x + 5f, sbTopLeft.y + 8f),
        size = Size(sbW - 10f, 12f),
        cornerRadius = CornerRadius(6f, 6f),
    )
    val cardX = sbTopLeft.x + sbW + size.width * 0.06f
    val cardW = size.width - cardX - size.width * 0.06f
    val cardFill = if (isDark) Color(0x751B2233) else Color(0xB3FFFFFF)
    drawRoundRect(cardFill, Offset(cardX, size.height * 0.14f), Size(cardW, size.height * 0.30f), CornerRadius(10f, 10f))
    drawRoundRect(cardFill, Offset(cardX, size.height * 0.54f), Size(cardW, size.height * 0.32f), CornerRadius(10f, 10f))
    drawRoundRect(Color(0xFF0A84FF), Offset(cardX + 8f, size.height * 0.23f), Size(cardW * 0.38f, 8f), CornerRadius(4f, 4f))
}

private fun DrawScope.drawSteamWindowPreview(isDark: Boolean) {
    val bg = if (isDark) Color(0xFF0E141B) else Color(0xFFE8EDF3)
    val rail = if (isDark) Color(0xFF171D25) else Color(0xFFD7DFE9)
    val header = if (isDark) Color(0xFF131A23) else Color(0xFFCBD5E1)
    val card = if (isDark) Color(0xFF1E252F) else Color(0xFFFFFFFF)
    val accent = if (isDark) Color(0xFF1A9FFF) else Color(0xFF0284C7)

    drawRect(bg)
    drawRect(header, Offset.Zero, Size(size.width, size.height * 0.20f))
    drawRect(rail, Offset(0f, size.height * 0.20f), Size(size.width * 0.26f, size.height * 0.80f))
    drawRect(
        color = accent.copy(alpha = 0.28f),
        topLeft = Offset(0f, size.height * 0.28f),
        size = Size(size.width * 0.26f, 12f),
    )
    drawRect(
        color = accent,
        topLeft = Offset(0f, size.height * 0.28f),
        size = Size(3f, 12f),
    )
    val cx = size.width * 0.31f
    val cw = size.width * 0.63f
    drawRect(card, Offset(cx, size.height * 0.28f), Size(cw, size.height * 0.28f))
    drawRect(card, Offset(cx, size.height * 0.62f), Size(cw, size.height * 0.28f))
    drawRect(accent, Offset(cx + 8f, size.height * 0.37f), Size(cw * 0.42f, 8f))
}

private fun DrawScope.drawPolarityPreview(isDark: Boolean) {
    val bg = if (isDark) Color(0xFF141821) else Color(0xFFEAF0F8)
    val card = if (isDark) Color(0xFF232A38) else Color(0xFFFFFFFF)
    val accent = if (isDark) Color(0xFF0A84FF) else Color(0xFF007AFF)
    drawRect(bg)
    drawRoundRect(
        color = card,
        topLeft = Offset(size.width * 0.10f, size.height * 0.18f),
        size = Size(size.width * 0.80f, size.height * 0.64f),
        cornerRadius = CornerRadius(10f, 10f),
    )
    drawRoundRect(
        color = accent,
        topLeft = Offset(size.width * 0.18f, size.height * 0.34f),
        size = Size(size.width * 0.42f, 8f),
        cornerRadius = CornerRadius(4f, 4f),
    )
    drawRoundRect(
        color = if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1),
        topLeft = Offset(size.width * 0.18f, size.height * 0.56f),
        size = Size(size.width * 0.56f, 6f),
        cornerRadius = CornerRadius(3f, 3f),
    )
}

private fun DrawScope.drawSplitPolarityPreview() {
    drawPolarityPreview(isDark = false)
    val path = Path().apply {
        moveTo(size.width, 0f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(path, Color(0xFF141821))
    drawRoundRect(
        color = Color(0xFF2A3242),
        topLeft = Offset(size.width * 0.48f, size.height * 0.42f),
        size = Size(size.width * 0.38f, size.height * 0.36f),
        cornerRadius = CornerRadius(8f, 8f),
    )
    drawRoundRect(
        color = Color(0xFF0A84FF),
        topLeft = Offset(size.width * 0.55f, size.height * 0.58f),
        size = Size(size.width * 0.22f, 7f),
        cornerRadius = CornerRadius(3.5f, 3.5f),
    )
}
