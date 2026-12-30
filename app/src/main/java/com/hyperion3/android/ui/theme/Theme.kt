package com.hyperion3.android.ui.theme

import android.graphics.BlurMaskFilter
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperion3.android.i18n.LocalAppStrings
import com.hyperion3.android.i18n.stringsFor
import com.hyperion3.android.model.AppLanguage
import com.hyperion3.android.model.ColorMode
import com.hyperion3.android.model.GlassVariant
import com.hyperion3.android.model.UiTheme
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Dual-style UI token system strictly enforcing Apple WWDC25 Liquid Glass HIG
 * (iOS 26 / macOS Tahoe 26) & Valve Steam Big Picture controller-center language:
 *
 * 1. Hierarchy (Zero "glass on glass"):
 *    - [LiquidGlassChrome] (specular Fresnel dual-corner rim + diagonal lensing sheen)
 *      is reserved EXCLUSIVELY for floating navigation bars/rails and gliding selection thumbs.
 *    - [HyperionCardSurface] uses calm, high-translucency frosted Inset Grouped surfaces
 *      over the cached multi-orb aurora backdrop so Clear translucency shines through
 *      without double-specular glare.
 * 2. Concentricity:
 *    - Outer container radius minus inner padding equals inner capsule radius
 *      (e.g., 28dp - 6dp = 22dp bottom bar; 24dp - 8dp = 16dp side rail; 14dp - 3dp = 11dp segmented).
 * 3. Full Polarity & Material Variants:
 *    - Light / Dark / System x Clear / Tinted across both Liquid Glass and Steam Classic.
 */
@Immutable
data class HyperionStyle(
    val uiTheme: UiTheme,
    val colorMode: ColorMode,
    val glassVariant: GlassVariant,
    val isGlass: Boolean,
    val isDark: Boolean,
    val isClearGlass: Boolean,
    val bgRoot: Color,
    val bgCard: Color,
    val bgElevated: Color,
    val bgInset: Color,
    val navChromeFill: Color,
    val navRimTop: Color,
    val navRimMid: Color,
    val navRimBottom: Color,
    val navActiveFillTop: Color,
    val navActiveFillBottom: Color,
    val navActiveBorder: Color,
    val navActiveText: Color,
    val border: Color,
    val separator: Color,
    val segTrack: Color,
    val segThumbFill: Color,
    val segThumbBorder: Color,
    val segThumbText: Color,
    val primary: Color,
    val primaryLight: Color,
    val primarySoft: Color,
    val leftAccent: Color,
    val rightAccent: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val logBg: Color,
    val cardCorner: Dp,
    val rowCorner: Dp,
    val pillCorner: Dp,
)

fun resolveHyperionStyle(
    uiTheme: UiTheme,
    colorMode: ColorMode,
    glassVariant: GlassVariant,
    systemDark: Boolean,
): HyperionStyle {
    val isDark = when (colorMode) {
        ColorMode.DARK -> true
        ColorMode.LIGHT -> false
        ColorMode.SYSTEM -> systemDark
    }
    val isGlass = uiTheme == UiTheme.LIQUID_GLASS
    val isClear = isGlass && glassVariant == GlassVariant.CLEAR

    if (isGlass && isDark && isClear) {
        // Liquid Glass · Dark · Clear (High Translucency)
        return HyperionStyle(
            uiTheme = uiTheme,
            colorMode = colorMode,
            glassVariant = glassVariant,
            isGlass = true,
            isDark = true,
            isClearGlass = true,
            bgRoot = Color(0xFF070B14),
            bgCard = Color(0x68151C2C),        // ~41% alpha frosted slate — vivid aurora translucency
            bgElevated = Color(0x24FFFFFF),
            bgInset = Color(0x45090D18),
            navChromeFill = Color(0x4D222A3D), // ~30% alpha crystalline floating glass bar/rail
            navRimTop = Color(0xA6FFFFFF),
            navRimMid = Color(0x26FFFFFF),
            navRimBottom = Color(0x597CC8FF),
            navActiveFillTop = Color(0x45FFFFFF),
            navActiveFillBottom = Color(0x21FFFFFF),
            navActiveBorder = Color(0x5EFFFFFF),
            navActiveText = Color(0xFFFFFFFF),
            border = Color(0x29FFFFFF),
            separator = Color(0x1CFFFFFF),
            segTrack = Color(0x36767680),
            segThumbFill = Color(0xCC485063),
            segThumbBorder = Color(0x42FFFFFF),
            segThumbText = Color(0xFFFFFFFF),
            primary = Color(0xFF0A84FF),
            primaryLight = Color(0xFF64D2FF),
            primarySoft = Color(0x330A84FF),
            leftAccent = Color(0xFF40C8E0),
            rightAccent = Color(0xFFFF6961),
            success = Color(0xFF30D158),
            warning = Color(0xFFFF9F0A),
            danger = Color(0xFFFF453A),
            textPrimary = Color(0xFFF5F7FA),
            textSecondary = Color(0xFFB4BCCB),
            textTertiary = Color(0xFF7F8796),
            logBg = Color(0x7A090C14),
            cardCorner = 20.dp,
            rowCorner = 13.dp,
            pillCorner = 24.dp,
        )
    }

    if (isGlass && isDark) {
        // Liquid Glass · Dark · Tinted (Higher contrast smoked glass)
        return HyperionStyle(
            uiTheme = uiTheme,
            colorMode = colorMode,
            glassVariant = glassVariant,
            isGlass = true,
            isDark = true,
            isClearGlass = false,
            bgRoot = Color(0xFF0C0E14),
            bgCard = Color(0xCF1A1D27),
            bgElevated = Color(0x1FFFFFFF),
            bgInset = Color(0x660A0C12),
            navChromeFill = Color(0xC8222530),
            navRimTop = Color(0x59FFFFFF),
            navRimMid = Color(0x1EFFFFFF),
            navRimBottom = Color(0x29FFFFFF),
            navActiveFillTop = Color(0x30FFFFFF),
            navActiveFillBottom = Color(0x1AFFFFFF),
            navActiveBorder = Color(0x38FFFFFF),
            navActiveText = Color(0xFFFFFFFF),
            border = Color(0x21FFFFFF),
            separator = Color(0x17FFFFFF),
            segTrack = Color(0x3D767680),
            segThumbFill = Color(0xFF3A3E4B),
            segThumbBorder = Color(0x29FFFFFF),
            segThumbText = Color(0xFFFFFFFF),
            primary = Color(0xFF0A84FF),
            primaryLight = Color(0xFF5AC8FA),
            primarySoft = Color(0x2E0A84FF),
            leftAccent = Color(0xFF40C8E0),
            rightAccent = Color(0xFFFF6961),
            success = Color(0xFF30D158),
            warning = Color(0xFFFF9F0A),
            danger = Color(0xFFFF453A),
            textPrimary = Color(0xFFF5F5F7),
            textSecondary = Color(0xFFA0A4B0),
            textTertiary = Color(0xFF707480),
            logBg = Color(0xCC101218),
            cardCorner = 20.dp,
            rowCorner = 13.dp,
            pillCorner = 24.dp,
        )
    }

    if (isGlass && !isDark && isClear) {
        // Liquid Glass · Light · Clear (Daylight Ice-Crystal Translucency)
        return HyperionStyle(
            uiTheme = uiTheme,
            colorMode = colorMode,
            glassVariant = glassVariant,
            isGlass = true,
            isDark = false,
            isClearGlass = true,
            bgRoot = Color(0xFFE9F0FB),
            bgCard = Color(0x7DFFFFFF),        // ~49% alpha daylight frosted white — rich sky/apricot refraction
            bgElevated = Color(0xB8FFFFFF),
            bgInset = Color(0x12000F29),
            navChromeFill = Color(0x5CFFFFFF), // ~36% alpha floating daylight glass
            navRimTop = Color(0xF5FFFFFF),
            navRimMid = Color(0x8CFFFFFF),
            navRimBottom = Color(0xBAFFFFFF),
            navActiveFillTop = Color(0xD9FFFFFF),
            navActiveFillBottom = Color(0xA8FFFFFF),
            navActiveBorder = Color(0xF0FFFFFF),
            navActiveText = Color(0xFF121417),
            border = Color(0xADFFFFFF),
            separator = Color(0x1F3C3C43),
            segTrack = Color(0x24767680),
            segThumbFill = Color(0xEBFFFFFF),
            segThumbBorder = Color(0x1A000000),
            segThumbText = Color(0xFF121417),
            primary = Color(0xFF007AFF),
            primaryLight = Color(0xFF0062CC),
            primarySoft = Color(0x24007AFF),
            leftAccent = Color(0xFF0082A3),
            rightAccent = Color(0xFFD9362E),
            success = Color(0xFF248A3D),
            warning = Color(0xFFB25E00),
            danger = Color(0xFFD70015),
            textPrimary = Color(0xFF14161A),
            textSecondary = Color(0xFF4A505C),
            textTertiary = Color(0xFF6E7582),
            logBg = Color(0x8CFFFFFF),
            cardCorner = 20.dp,
            rowCorner = 13.dp,
            pillCorner = 24.dp,
        )
    }

    if (isGlass) {
        // Liquid Glass · Light · Tinted (Soft Contrast Daylight Grouped)
        return HyperionStyle(
            uiTheme = uiTheme,
            colorMode = colorMode,
            glassVariant = glassVariant,
            isGlass = true,
            isDark = false,
            isClearGlass = false,
            bgRoot = Color(0xFFF1F3F8),
            bgCard = Color(0xE8FFFFFF),
            bgElevated = Color(0xFFFFFFFF),
            bgInset = Color(0x0D000000),
            navChromeFill = Color(0xD9FFFFFF),
            navRimTop = Color(0xFAFFFFFF),
            navRimMid = Color(0x24000000),
            navRimBottom = Color(0x1A000000),
            navActiveFillTop = Color(0x14000000),
            navActiveFillBottom = Color(0x0F000000),
            navActiveBorder = Color(0x12000000),
            navActiveText = Color(0xFF1D1D1F),
            border = Color(0x17000000),
            separator = Color(0x1A3C3C43),
            segTrack = Color(0x21767680),
            segThumbFill = Color(0xFFFFFFFF),
            segThumbBorder = Color(0x17000000),
            segThumbText = Color(0xFF1D1D1F),
            primary = Color(0xFF007AFF),
            primaryLight = Color(0xFF0066D6),
            primarySoft = Color(0x1F007AFF),
            leftAccent = Color(0xFF0088AB),
            rightAccent = Color(0xFFDC3830),
            success = Color(0xFF248A3D),
            warning = Color(0xFFB25E00),
            danger = Color(0xFFD70015),
            textPrimary = Color(0xFF1D1D1F),
            textSecondary = Color(0xFF5E6068),
            textTertiary = Color(0xFF868890),
            logBg = Color(0xEAF4F5F8),
            cardCorner = 20.dp,
            rowCorner = 13.dp,
            pillCorner = 24.dp,
        )
    }

    if (!isDark) {
        // Steam Classic · Light
        return HyperionStyle(
            uiTheme = uiTheme,
            colorMode = colorMode,
            glassVariant = glassVariant,
            isGlass = false,
            isDark = false,
            isClearGlass = false,
            bgRoot = Color(0xFFE8EDF3),
            bgCard = Color(0xFFFFFFFF),
            bgElevated = Color(0xFFE2E8F0),
            bgInset = Color(0xFFF1F5F9),
            navChromeFill = Color(0xFFD7DFE9),
            navRimTop = Color.Transparent,
            navRimMid = Color(0xFFC2CDDA),
            navRimBottom = Color(0xFFC2CDDA),
            navActiveFillTop = Color(0x290284C7),
            navActiveFillBottom = Color(0x140284C7),
            navActiveBorder = Color(0x730284C7),
            navActiveText = Color(0xFF0F172A),
            border = Color(0xFFCBD5E1),
            separator = Color(0xFFE2E8F0),
            segTrack = Color(0xFFE2E8F0),
            segThumbFill = Color(0xFF0284C7),
            segThumbBorder = Color(0xFF0284C7),
            segThumbText = Color(0xFFFFFFFF),
            primary = Color(0xFF0284C7),
            primaryLight = Color(0xFF0369A1),
            primarySoft = Color(0x1F0284C7),
            leftAccent = Color(0xFF0284C7),
            rightAccent = Color(0xFFDC2626),
            success = Color(0xFF16A34A),
            warning = Color(0xFFD97706),
            danger = Color(0xFFDC2626),
            textPrimary = Color(0xFF0F172A),
            textSecondary = Color(0xFF475569),
            textTertiary = Color(0xFF64748B),
            logBg = Color(0xFFF8FAFC),
            cardCorner = 0.dp,
            rowCorner = 0.dp,
            pillCorner = 2.dp,
        )
    }

    // Steam Classic · Dark
    return HyperionStyle(
        uiTheme = uiTheme,
        colorMode = colorMode,
        glassVariant = glassVariant,
        isGlass = false,
        isDark = true,
        isClearGlass = false,
        bgRoot = Color(0xFF0E141B),
        bgCard = Color(0xFF1E252F),
        bgElevated = Color(0xFF25303E),
        bgInset = Color(0xFF141A22),
        navChromeFill = Color(0xFF171D25),
        navRimTop = Color.Transparent,
        navRimMid = Color(0xFF263140),
        navRimBottom = Color(0xFF263140),
        navActiveFillTop = Color(0x471A9FFF),
        navActiveFillBottom = Color(0x1A1A9FFF),
        navActiveBorder = Color(0x8C1A9FFF),
        navActiveText = Color(0xFFFFFFFF),
        border = Color(0xFF2B3544),
        separator = Color(0xFF263140),
        segTrack = Color(0xFF131922),
        segThumbFill = Color(0xFF1A9FFF),
        segThumbBorder = Color(0xFF38B0FF),
        segThumbText = Color(0xFFFFFFFF),
        primary = Color(0xFF1A9FFF),
        primaryLight = Color(0xFF66C0F4),
        primarySoft = Color(0x2E1A9FFF),
        leftAccent = Color(0xFF00C3E3),
        rightAccent = Color(0xFFFF5440),
        success = Color(0xFF4ADE80),
        warning = Color(0xFFF59E0B),
        danger = Color(0xFFEF4444),
        textPrimary = Color(0xFFF1F5F9),
        textSecondary = Color(0xFF94A3B8),
        textTertiary = Color(0xFF64748B),
        logBg = Color(0xFF0B1016),
        cardCorner = 0.dp,
        rowCorner = 0.dp,
        pillCorner = 2.dp,
    )
}

val LocalHyperionStyle = compositionLocalOf {
    resolveHyperionStyle(UiTheme.LIQUID_GLASS, ColorMode.DARK, GlassVariant.CLEAR, systemDark = true)
}

@Composable
private fun animateStyleToken(target: Color): Color =
    animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "themeColor",
    ).value

@Composable
fun HyperionTheme(
    uiTheme: UiTheme = UiTheme.LIQUID_GLASS,
    colorMode: ColorMode = ColorMode.DARK,
    glassVariant: GlassVariant = GlassVariant.CLEAR,
    appLanguage: AppLanguage = AppLanguage.SYSTEM,
    content: @Composable () -> Unit,
) {
    val sysDark = isSystemInDarkTheme()
    val raw = remember(uiTheme, colorMode, glassVariant, sysDark) {
        resolveHyperionStyle(uiTheme, colorMode, glassVariant, sysDark)
    }
    val configuration = LocalConfiguration.current
    val activeLocale = if (configuration.locales.isEmpty) Locale.getDefault() else configuration.locales[0]
    val appStrings = remember(appLanguage, activeLocale) { stringsFor(appLanguage, activeLocale) }

    val animatedStyle = raw.copy(
        bgRoot = animateStyleToken(raw.bgRoot),
        bgCard = animateStyleToken(raw.bgCard),
        bgInset = animateStyleToken(raw.bgInset),
        navChromeFill = animateStyleToken(raw.navChromeFill),
        border = animateStyleToken(raw.border),
        primary = animateStyleToken(raw.primary),
        primaryLight = animateStyleToken(raw.primaryLight),
        textPrimary = animateStyleToken(raw.textPrimary),
        textSecondary = animateStyleToken(raw.textSecondary),
    )

    val scheme = if (raw.isDark) {
        darkColorScheme(
            primary = animatedStyle.primary,
            onPrimary = Color.White,
            secondary = animatedStyle.primaryLight,
            background = animatedStyle.bgRoot,
            surface = if (raw.isGlass) Color(0xFF151B28) else animatedStyle.bgCard,
            surfaceVariant = Color(0xFF202838),
            onBackground = animatedStyle.textPrimary,
            onSurface = animatedStyle.textPrimary,
            onSurfaceVariant = animatedStyle.textSecondary,
            outline = animatedStyle.border,
        )
    } else {
        lightColorScheme(
            primary = animatedStyle.primary,
            onPrimary = Color.White,
            secondary = animatedStyle.primaryLight,
            background = animatedStyle.bgRoot,
            surface = Color.White,
            surfaceVariant = Color(0xFFE5EAF2),
            onBackground = animatedStyle.textPrimary,
            onSurface = animatedStyle.textPrimary,
            onSurfaceVariant = animatedStyle.textSecondary,
            outline = animatedStyle.border,
        )
    }

    CompositionLocalProvider(
        LocalHyperionStyle provides animatedStyle,
        LocalAppStrings provides appStrings,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            content = content,
        )
    }
}

/**
 * Zero-allocation cached atmospheric backdrop.
 * In Clear Liquid Glass mode, renders a rich luminous multi-orb aurora mesh so frosted cards
 * and floating refractive glass chrome exhibit genuine optical depth in both Light and Dark modes.
 */
@Composable
fun HyperionBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val style = LocalHyperionStyle.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val maxDim = maxOf(size.width, size.height).coerceAtLeast(1f)
                if (!style.isGlass) {
                    onDrawBehind {
                        drawRect(color = style.bgRoot)
                    }
                } else {
                    val baseBrush = if (style.isDark) {
                        Brush.linearGradient(
                            colors = if (style.isClearGlass) {
                                listOf(Color(0xFF070F20), Color(0xFF0C1830), Color(0xFF080D1B))
                            } else {
                                listOf(Color(0xFF0B0E16), Color(0xFF101522), Color(0xFF0A0C12))
                            },
                            start = Offset.Zero,
                            end = Offset(size.width, size.height),
                        )
                    } else {
                        Brush.linearGradient(
                            colors = if (style.isClearGlass) {
                                listOf(Color(0xFFD2E7FF), Color(0xFFE4EAFF), Color(0xFFFBEAD9))
                            } else {
                                listOf(Color(0xFFECF1FA), Color(0xFFF1F3F9), Color(0xFFF7F4F0))
                            },
                            start = Offset.Zero,
                            end = Offset(size.width, size.height),
                        )
                    }

                    val alphaMul = if (style.isClearGlass) 1.0f else 0.40f
                    val orbSpecs = if (style.isDark) {
                        listOf(
                            Triple(Offset(size.width * 0.12f, size.height * 0.14f), maxDim * 0.56f, Color(0xFF0EA5E9).copy(alpha = 0.48f * alphaMul)),
                            Triple(Offset(size.width * 0.88f, size.height * 0.18f), maxDim * 0.50f, Color(0xFF6366F1).copy(alpha = 0.42f * alphaMul)),
                            Triple(Offset(size.width * 0.76f, size.height * 0.84f), maxDim * 0.54f, Color(0xFF14B8A6).copy(alpha = 0.36f * alphaMul)),
                            Triple(Offset(size.width * 0.18f, size.height * 0.86f), maxDim * 0.44f, Color(0xFF3B82F6).copy(alpha = 0.32f * alphaMul)),
                        )
                    } else {
                        listOf(
                            Triple(Offset(size.width * 0.12f, size.height * 0.15f), maxDim * 0.56f, Color(0xFF38BDF8).copy(alpha = 0.52f * alphaMul)),
                            Triple(Offset(size.width * 0.86f, size.height * 0.20f), maxDim * 0.48f, Color(0xFF818CF8).copy(alpha = 0.42f * alphaMul)),
                            Triple(Offset(size.width * 0.72f, size.height * 0.84f), maxDim * 0.50f, Color(0xFFFBBF24).copy(alpha = 0.32f * alphaMul)),
                            Triple(Offset(size.width * 0.20f, size.height * 0.84f), maxDim * 0.44f, Color(0xFF2DD4BF).copy(alpha = 0.36f * alphaMul)),
                        )
                    }

                    val cachedOrbs = orbSpecs.map { (center, radius, col) ->
                        Triple(
                            center,
                            radius,
                            Brush.radialGradient(
                                colors = listOf(col, col.copy(alpha = col.alpha * 0.32f), Color.Transparent),
                                center = center,
                                radius = radius,
                            ),
                        )
                    }

                    onDrawBehind {
                        drawRect(brush = baseBrush)
                        for ((center, radius, brush) in cachedOrbs) {
                            drawCircle(brush = brush, radius = radius, center = center)
                        }
                    }
                }
            },
        content = content,
    )
}

/**
 * True Apple WWDC25 Liquid Glass chrome layer: reserved STRICTLY for floating navigation bar,
 * floating foldable sidebar rail, and floating popups (NEVER used on content cards).
 */
@Composable
fun LiquidGlassChrome(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val style = LocalHyperionStyle.current
    val shape = RoundedCornerShape(cornerRadius)
    if (!style.isGlass) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(style.navChromeFill, shape)
                .border(1.dp, style.navRimMid, shape),
            content = content,
        )
        return
    }

    Box(
        modifier = modifier
            .drawWithCache {
                val cr = cornerRadius.toPx()
                val blurPx = (if (style.isDark) 18.dp else 14.dp).toPx()
                val offsetYPx = (if (style.isDark) 5.dp else 4.dp).toPx()
                val shadowAlpha = when {
                    style.isDark -> if (style.isClearGlass) 0.42f else 0.50f
                    else -> if (style.isClearGlass) 0.14f else 0.18f
                }
                val innerPath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(Offset.Zero, size),
                            cornerRadius = CornerRadius(cr, cr),
                        )
                    )
                }
                val fwPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.Black.copy(alpha = shadowAlpha).toArgb()
                    if (blurPx > 0f) {
                        maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                    }
                }
                onDrawBehind {
                    if (size.width > 1f && size.height > 1f) {
                        clipPath(innerPath, clipOp = ClipOp.Difference) {
                            drawIntoCanvas { canvas ->
                                canvas.nativeCanvas.drawRoundRect(
                                    0.5f,
                                    offsetYPx + 0.5f,
                                    (size.width - 0.5f).coerceAtLeast(0.5f),
                                    (size.height + offsetYPx - 0.5f).coerceAtLeast(offsetYPx + 0.5f),
                                    cr,
                                    cr,
                                    fwPaint,
                                )
                            }
                        }
                    }
                }
            }
            .clip(shape)
            .drawWithCache {
                val cr = cornerRadius.toPx()
                val fillCol = style.navChromeFill
                val topLift = if (style.isDark) {
                    Color(
                        red = (fillCol.red + 0.11f).coerceAtMost(1f),
                        green = (fillCol.green + 0.12f).coerceAtMost(1f),
                        blue = (fillCol.blue + 0.16f).coerceAtMost(1f),
                        alpha = (fillCol.alpha + 0.09f).coerceAtMost(1f),
                    )
                } else {
                    Color.White.copy(alpha = (fillCol.alpha + 0.14f).coerceAtMost(0.95f))
                }
                val bodyBrush = if (style.isClearGlass) {
                    Brush.linearGradient(
                        colors = listOf(topLift, fillCol, fillCol.copy(alpha = (fillCol.alpha - 0.06f).coerceAtLeast(0.14f))),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    )
                } else {
                    Brush.verticalGradient(colors = listOf(topLift, fillCol))
                }

                val sheenH = (size.height * 0.24f).coerceIn(14f, 52f)
                val sheenBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (style.isClearGlass) (if (style.isDark) 0.18f else 0.44f) else (if (style.isDark) 0.09f else 0.25f)),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = sheenH,
                )

                val rimBrush = Brush.linearGradient(
                    colors = listOf(style.navRimTop, style.navRimMid, style.navRimMid, style.navRimBottom),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
                val strokePx = (if (style.isClearGlass) 1.25.dp else 1.dp).toPx()

                onDrawWithContent {
                    drawRoundRect(brush = bodyBrush, cornerRadius = CornerRadius(cr, cr))
                    drawRoundRect(
                        brush = sheenBrush,
                        size = Size(size.width, sheenH),
                        cornerRadius = CornerRadius(cr, cr),
                    )
                    drawContent()
                    drawRoundRect(
                        brush = rimBrush,
                        style = Stroke(width = strokePx),
                        cornerRadius = CornerRadius(cr, cr),
                    )
                }
            },
        content = content,
    )
}

/**
 * Calm macOS Tahoe / iOS 26 Inset Grouped frosted surface for content cards.
 * High-translucency in Clear mode so backdrop aurora blooms refract cleanly through,
 * without stacking glossy Fresnel specular rims ("zero glass-on-glass").
 */
@Composable
fun HyperionCardSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = LocalHyperionStyle.current.cardCorner,
    active: Boolean = false,
    accentColor: Color = LocalHyperionStyle.current.primary,
    content: @Composable BoxScope.() -> Unit,
) {
    val style = LocalHyperionStyle.current
    val shape = RoundedCornerShape(cornerRadius)
    val isClearLightInactive = style.isGlass && !style.isDark && style.isClearGlass && !active
    val borderCol = when {
        active -> accentColor.copy(alpha = if (style.isDark) 0.72f else 0.65f)
        isClearLightInactive -> Color(0x18000000)
        else -> style.border
    }
    val fillCol = when {
        !style.isGlass && active -> style.bgElevated
        style.isGlass && active -> Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = if (style.isDark) 0.20f else 0.14f),
                style.bgCard,
            )
        )
        else -> null
    }

    val innerHighlightMod = if (isClearLightInactive) {
        Modifier.drawWithCache {
            val inset = 1.dp.toPx()
            val strokePx = 1.dp.toPx()
            val innerCr = (cornerRadius - 1.dp).coerceAtLeast(0.dp).toPx()
            onDrawWithContent {
                drawContent()
                if (size.width > inset * 2f && size.height > inset * 2f) {
                    drawRoundRect(
                        color = style.border,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = CornerRadius(innerCr, innerCr),
                        style = Stroke(width = strokePx),
                    )
                }
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .then(
                when (fillCol) {
                    is Brush -> Modifier.background(fillCol, shape)
                    is Color -> Modifier.background(fillCol, shape)
                    else -> Modifier.background(style.bgCard, shape)
                }
            )
            .then(innerHighlightMod)
            .border(
                width = if (active) 1.4.dp else 1.dp,
                color = borderCol,
                shape = shape,
            ),
        content = content,
    )
}

/**
 * Spring-physics gliding segmented control with concentric geometry (outer 14dp - 3dp pad = 11dp thumb).
 */
@Composable
fun <T> GlidingSegmentedControl(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val style = LocalHyperionStyle.current
    val outerRadius = if (style.isGlass) 14.dp else 2.dp
    val pad = if (style.isGlass) 3.dp else 2.dp
    val innerRadius = if (style.isGlass) outerRadius - pad else 0.dp
    val outerShape = RoundedCornerShape(outerRadius)
    val thumbShape = RoundedCornerShape(innerRadius)

    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = if (style.isGlass) {
            spring<Float>(
                dampingRatio = 0.82f,
                stiffness = Spring.StiffnessMediumLow,
            )
        } else {
            tween<Float>(durationMillis = 165, easing = FastOutSlowInEasing)
        },
        label = "segGlide",
    )

    BoxWithConstraints(
        modifier = modifier
            .height(if (compact) 32.dp else 38.dp)
            .clip(outerShape)
            .background(style.segTrack, outerShape)
            .border(
                width = 1.dp,
                color = if (style.isGlass) style.border.copy(alpha = 0.45f) else style.border,
                shape = outerShape,
            )
            .padding(pad),
    ) {
        val count = options.size.coerceAtLeast(1)
        val segWidth = maxWidth / count

        // Gliding thumb capsule
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (segWidth.toPx() * animatedIndex).roundToInt(),
                        y = 0,
                    )
                }
                .width(segWidth)
                .fillMaxHeight()
                .then(
                    if (style.isGlass && !style.isDark) {
                        Modifier.shadow(2.dp, thumbShape, ambientColor = Color.Black.copy(alpha = 0.12f))
                    } else Modifier
                )
                .clip(thumbShape)
                .background(style.segThumbFill, thumbShape)
                .border(1.dp, style.segThumbBorder, thumbShape),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEach { item ->
                val isSel = item == selected
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                        ) { onSelect(item) }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = labelOf(item),
                        color = if (isSel) style.segThumbText else style.textSecondary,
                        fontSize = if (compact) 11.5.sp else 12.5.sp,
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun ThemeSwitcherPill(
    current: UiTheme,
    onSelect: (UiTheme) -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    GlidingSegmentedControl(
        options = UiTheme.entries,
        selected = current,
        labelOf = { s.themeShortLabel(it) },
        onSelect = onSelect,
        modifier = modifier.width(136.dp),
        compact = true,
    )
}
