package com.hyperion3.android.ui.navigation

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperion3.android.i18n.AppStrings
import com.hyperion3.android.i18n.LocalAppStrings
import com.hyperion3.android.model.BridgeUiState
import com.hyperion3.android.model.GlassVariant
import com.hyperion3.android.model.UiTheme
import com.hyperion3.android.ui.theme.HyperionCardSurface
import com.hyperion3.android.ui.theme.LiquidGlassChrome
import com.hyperion3.android.ui.theme.LocalHyperionStyle
import com.hyperion3.android.ui.theme.ThemeSwitcherPill
import kotlin.math.roundToInt

enum class NavDestination(val icon: ImageVector) {
    OVERVIEW(Icons.Rounded.Home),
    INPUT_TEST(Icons.Rounded.Gamepad),
    CALIBRATION(Icons.Rounded.Tune),
    APPEARANCE(Icons.Rounded.Palette),
    DIAGNOSTICS(Icons.Rounded.Terminal);

    fun shortTitle(s: AppStrings): String = when (this) {
        OVERVIEW -> s.navOverviewShort
        INPUT_TEST -> s.navInputShort
        CALIBRATION -> s.navCalibrationShort
        APPEARANCE -> s.navAppearanceShort
        DIAGNOSTICS -> s.navDiagnosticsShort
    }

    fun wideTitle(s: AppStrings): String = when (this) {
        OVERVIEW -> s.navOverviewWide
        INPUT_TEST -> s.navInputWide
        CALIBRATION -> s.navCalibrationWide
        APPEARANCE -> s.navAppearanceWide
        DIAGNOSTICS -> s.navDiagnosticsWide
    }
}

@Composable
fun GlassBottomBar(
    items: List<NavDestination>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val style = LocalHyperionStyle.current
    val s = LocalAppStrings.current
    val outerRadius = 28.dp
    val pad = 6.dp
    val innerRadius = outerRadius - pad
    val pillShape = RoundedCornerShape(innerRadius)

    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "bottomPillGlide",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        LiquidGlassChrome(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = outerRadius,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(pad),
            ) {
                val count = items.size.coerceAtLeast(1)
                val segWidth = maxWidth / count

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
                        .clip(pillShape)
                        .background(
                            brush = Brush.verticalGradient(
                                listOf(style.navActiveFillTop, style.navActiveFillBottom),
                            ),
                            shape = pillShape,
                        )
                        .border(1.dp, style.navActiveBorder, pillShape),
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    items.forEachIndexed { idx, item ->
                        val selected = idx == selectedIndex
                        val interaction = remember { MutableInteractionSource() }
                        val fg = if (selected) style.navActiveText else style.textSecondary
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                ) { onSelect(idx) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.wideTitle(s),
                                    tint = fg,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = item.shortTitle(s),
                                    color = fg,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SteamBottomBar(
    items: List<NavDestination>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val style = LocalHyperionStyle.current
    val s = LocalAppStrings.current
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = tween(durationMillis = 175, easing = FastOutSlowInEasing),
        label = "steamBottomGlide",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(style.navChromeFill)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 1.dp, color = style.separator)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
        ) {
            val count = items.size.coerceAtLeast(1)
            val segWidth = maxWidth / count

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
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(style.navActiveFillTop, style.navActiveFillBottom),
                        ),
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(style.primary),
                )
            }

            Row(modifier = Modifier.fillMaxSize()) {
                items.forEachIndexed { idx, item ->
                    val selected = idx == selectedIndex
                    val interaction = remember { MutableInteractionSource() }
                    val fg by animateColorAsState(
                        targetValue = if (selected) style.navActiveText else style.textSecondary,
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        label = "steamBottomFg",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                            ) { onSelect(idx) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.wideTitle(s),
                                tint = fg,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.shortTitle(s),
                                color = fg,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassSideRail(
    items: List<NavDestination>,
    selectedIndex: Int,
    expanded: Boolean,
    onSelect: (Int) -> Unit,
) {
    val style = LocalHyperionStyle.current
    val s = LocalAppStrings.current
    val outerRadius = 24.dp
    val pad = 8.dp
    val innerRadius = outerRadius - pad
    val pillShape = RoundedCornerShape(innerRadius)
    val railWidth = if (expanded) 196.dp else 88.dp
    val itemHeight = if (expanded) 46.dp else 56.dp
    val itemSpacing = 6.dp
    val density = LocalDensity.current

    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "sidePillGlide",
    )

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
    ) {
        LiquidGlassChrome(
            modifier = Modifier
                .width(railWidth)
                .fillMaxHeight(),
            cornerRadius = outerRadius,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (expanded) 6.dp else 0.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(style.primaryLight, style.primary)),
                                CircleShape,
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("TB", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    }
                    if (expanded) {
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "TwinBridge",
                                color = style.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                            )
                            Text(
                                text = "Switch 2 · BLE",
                                color = style.textSecondary,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Box(modifier = Modifier.fillMaxWidth()) {
                    val stepPx = with(density) { (itemHeight + itemSpacing).toPx() }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(x = 0, y = (stepPx * animatedIndex).roundToInt()) }
                            .fillMaxWidth()
                            .height(itemHeight)
                            .clip(pillShape)
                            .background(
                                brush = Brush.verticalGradient(
                                    listOf(style.navActiveFillTop, style.navActiveFillBottom),
                                ),
                                shape = pillShape,
                            )
                            .border(1.dp, style.navActiveBorder, pillShape),
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(itemSpacing),
                    ) {
                        items.forEachIndexed { idx, item ->
                            val selected = idx == selectedIndex
                            val interaction = remember { MutableInteractionSource() }
                            val fg = if (selected) style.navActiveText else style.textSecondary
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(itemHeight)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                    ) { onSelect(idx) }
                                    .padding(horizontal = if (expanded) 12.dp else 4.dp),
                                contentAlignment = if (expanded) Alignment.CenterStart else Alignment.Center,
                            ) {
                                if (expanded) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.wideTitle(s),
                                            tint = fg,
                                            modifier = Modifier.size(19.dp),
                                        )
                                        Text(
                                            text = item.wideTitle(s),
                                            color = fg,
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.wideTitle(s),
                                            tint = fg,
                                            modifier = Modifier.size(21.dp),
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = item.shortTitle(s),
                                            color = fg,
                                            fontSize = 10.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SteamSideRail(
    items: List<NavDestination>,
    selectedIndex: Int,
    expanded: Boolean,
    onSelect: (Int) -> Unit,
) {
    val style = LocalHyperionStyle.current
    val s = LocalAppStrings.current
    val railWidth = if (expanded) 196.dp else 88.dp
    val itemHeight = if (expanded) 44.dp else 54.dp
    val itemSpacing = 2.dp
    val density = LocalDensity.current
    val stepPx = with(density) { (itemHeight + itemSpacing).toPx() }
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = tween(durationMillis = 175, easing = FastOutSlowInEasing),
        label = "steamSideGlide",
    )

    Row(modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(railWidth)
                .fillMaxHeight()
                .background(style.navChromeFill)
                .padding(vertical = 14.dp),
            horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (expanded) 14.dp else 0.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(style.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("TB", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
                if (expanded) {
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "TwinBridge",
                            color = style.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                        )
                        Text(
                            text = s.railSubtitleSteam,
                            color = style.textSecondary,
                            fontSize = 10.5.sp,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(x = 0, y = (stepPx * animatedIndex).roundToInt()) }
                        .fillMaxWidth()
                        .height(itemHeight)
                        .background(
                            brush = Brush.horizontalGradient(
                                listOf(style.navActiveFillTop, style.navActiveFillBottom),
                            ),
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(3.dp)
                            .fillMaxHeight()
                            .background(style.primary),
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(itemSpacing),
                ) {
                    items.forEachIndexed { idx, item ->
                        val selected = idx == selectedIndex
                        val interaction = remember { MutableInteractionSource() }
                        val fg by animateColorAsState(
                            targetValue = if (selected) style.navActiveText else style.textSecondary,
                            animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                            label = "steamSideFg",
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(itemHeight)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                ) { onSelect(idx) }
                                .padding(horizontal = if (expanded) 16.dp else 4.dp),
                            contentAlignment = if (expanded) Alignment.CenterStart else Alignment.Center,
                        ) {
                            if (expanded) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(item.icon, contentDescription = item.wideTitle(s), tint = fg, modifier = Modifier.size(19.dp))
                                    Text(
                                        text = item.wideTitle(s),
                                        color = fg,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                }
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(item.icon, contentDescription = item.wideTitle(s), tint = fg, modifier = Modifier.size(21.dp))
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = item.shortTitle(s),
                                        color = fg,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(style.separator),
        )
    }
}

@Composable
fun HeaderBanner(
    uiState: BridgeUiState,
    isWide: Boolean,
    onSelectTheme: (UiTheme) -> Unit,
    onToggleDarkLight: () -> Unit,
    onToggleLanguage: () -> Unit,
) {
    val style = LocalHyperionStyle.current
    val s = LocalAppStrings.current
    HyperionCardSurface(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = style.cardCorner,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = s.headerTitle,
                        color = style.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isWide) 17.5.sp else 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isWide) s.headerSubtitleWide else s.headerSubtitleCompact,
                        color = style.textSecondary,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val statusColor = when {
                    uiState.left.connected && uiState.right.connected -> style.success
                    uiState.serviceRunning -> if (style.isDark) style.primaryLight else style.primary
                    else -> style.textSecondary
                }
                val statusLabel = when {
                    uiState.left.connected && uiState.right.connected -> s.statusDualReady
                    uiState.left.connected || uiState.right.connected -> s.statusSingleSide
                    uiState.serviceRunning -> s.statusWaitingWake
                    else -> s.statusStopped
                }
                val badgeShape = RoundedCornerShape(if (style.isGlass) 16.dp else 2.dp)
                Box(
                    modifier = Modifier
                        .background(statusColor.copy(alpha = 0.14f), badgeShape)
                        .border(1.dp, statusColor.copy(alpha = 0.42f), badgeShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = statusLabel,
                        color = statusColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val polarText = if (style.isDark) s.modeDarkShort else s.modeLightShort
                val matText = if (uiState.config.uiTheme == UiTheme.LIQUID_GLASS) {
                    " · ${s.glassVariantShortLabel(uiState.config.glassVariant)}"
                } else ""
                val themeLabel = if (isWide) {
                    s.themeFullLabel(uiState.config.uiTheme)
                } else {
                    s.themeShortLabel(uiState.config.uiTheme)
                }
                Text(
                    text = "$themeLabel · $polarText${if (isWide) matText else ""}",
                    color = style.textSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val toggleShape = RoundedCornerShape(if (style.isGlass) 10.dp else 2.dp)
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(toggleShape)
                            .background(style.segTrack, toggleShape)
                            .border(1.dp, style.border, toggleShape)
                            .clickable(onClick = onToggleLanguage),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = s.cdToggleLanguage,
                            tint = style.textPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(toggleShape)
                            .background(style.segTrack, toggleShape)
                            .border(1.dp, style.border, toggleShape)
                            .clickable(onClick = onToggleDarkLight),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (style.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = if (style.isDark) s.cdToggleLight else s.cdToggleDark,
                            tint = style.textPrimary,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    ThemeSwitcherPill(
                        current = uiState.config.uiTheme,
                        onSelect = onSelectTheme,
                    )
                }
            }
        }
    }
}
