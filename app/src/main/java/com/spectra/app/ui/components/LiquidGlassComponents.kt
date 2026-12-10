package com.spectra.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spectra.app.ui.theme.SpectraTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassOptics
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.hazeGlass

private val SquircleLarge = RoundedCornerShape(28.dp)
private val SquircleMedium = RoundedCornerShape(22.dp)

/** Spring press feedback shared by all interactive glass components (scale 0.97). */
@Composable
private fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pressScale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Controls whether Liquid Glass renders with full refractive optics (Home/dock) or ultra-soft frost (Studio/controls). */
enum class LiquidGlassIntensity {
    SOFT,
    VIVID,
}

/**
 * Base Liquid Glass surface. The Haze glass modifier is applied to the outer node; only the
 * inner content box is clipped so Haze's specular edge outline remains visible.
 */
@Composable
fun LiquidGlassSurface(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = SquircleLarge,
    tint: Color = SpectraTheme.colors.glassTint,
    intensity: LiquidGlassIntensity = LiquidGlassIntensity.SOFT,
    onClick: (() -> Unit)? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable () -> Unit,
) {
    val colors = SpectraTheme.colors
    val isDark = colors.isDark
    val softOptics = remember {
        GlassOptics.regular.copy(
            refractionStrength = 0.12f,
            refractionDisplacement = 3.dp,
            refractionFoldStrength = 0f,
            refractionDetailIntensity = 0.06f,
            blurRadius = OpticalSizeValue.Fixed(22.dp),
        )
    }
    val glassStyle = remember(shape, tint, isDark, intensity, softOptics) {
        when (intensity) {
            LiquidGlassIntensity.VIVID -> if (isDark) {
                GlassStyle.clear.then {
                    optics(GlassOptics.clear)
                    tint(tint)
                    shape(shape)
                    whitePoint(-0.20f)
                    contrast(0.10f)
                    chromaMultiplier(1.30f)
                    specularIntensity(0.75f)
                    ambientResponse(0.18f)
                    chromaticAberrationStrength(0.32f)
                    edgeShadow(Color.Black.copy(alpha = 0.30f))
                    edgeOutline(Color.Black.copy(alpha = 0.42f), 0.7.dp, topAndBottomStrength = 0.15f)
                    rimHighlight(0.75f, 1.2.dp, 0.25f)
                }
            } else {
                GlassStyle.clear.then {
                    optics(GlassOptics.clear)
                    tint(tint)
                    shape(shape)
                    whitePoint(0.14f)
                    contrast(0.06f)
                    chromaMultiplier(1.15f)
                    specularIntensity(0.65f)
                    ambientResponse(0.14f)
                    chromaticAberrationStrength(0.28f)
                    edgeShadow(Color.Black.copy(alpha = 0.10f))
                    edgeOutline(Color.Black.copy(alpha = 0.16f), 0.7.dp, topAndBottomStrength = 0.10f)
                    rimHighlight(0.95f, 1.2.dp, 0.25f)
                }
            }
            LiquidGlassIntensity.SOFT -> if (isDark) {
                GlassStyle.clear.then {
                    optics(softOptics)
                    tint(tint)
                    shape(shape)
                    whitePoint(-0.08f)
                    contrast(0.02f)
                    chromaMultiplier(1.06f)
                    specularIntensity(0.12f)
                    ambientResponse(0.03f)
                    chromaticAberrationStrength(0f)
                    edgeShadow(Color.Transparent)
                    edgeOutline(Color.Transparent, 0.dp)
                    rimHighlight(0.14f, 0.75.dp, 0f)
                }
            } else {
                GlassStyle.clear.then {
                    optics(softOptics)
                    tint(tint)
                    shape(shape)
                    whitePoint(0.06f)
                    contrast(0.02f)
                    chromaMultiplier(1.04f)
                    specularIntensity(0.10f)
                    ambientResponse(0.03f)
                    chromaticAberrationStrength(0f)
                    edgeShadow(Color.Transparent)
                    edgeOutline(Color.Transparent, 0.dp)
                    rimHighlight(0.18f, 0.75.dp, 0f)
                }
            }
        }
    }
    val sheenBrush = remember(isDark, intensity) {
        when (intensity) {
            LiquidGlassIntensity.VIVID -> if (isDark) {
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = 0.02f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.05f),
                    ),
                )
            } else {
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.45f),
                        Color.White.copy(alpha = 0.10f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.18f),
                    ),
                )
            }
            LiquidGlassIntensity.SOFT -> if (isDark) {
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.07f),
                        Color.White.copy(alpha = 0.01f),
                        Color.Transparent,
                    ),
                )
            } else {
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.05f),
                        Color.Transparent,
                    ),
                )
            }
        }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val clickable = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .pressScale(interactionSource, enabled = onClick != null)
            .hazeGlass(input = HazeInput.Sources(hazeState), style = glassStyle)
            .background(sheenBrush, shape)
            .border(BorderStroke(0.75.dp, colors.surfaceCardBorder), shape)
            .then(clickable),
        contentAlignment = contentAlignment,
    ) {
        Box(modifier = Modifier.clip(shape)) { content() }
    }
}

/**
 * Clean, calm surface card for primary content (Bento tiles, history rows, forms, settings).
 * Keeps content ultra-legible while reserving Liquid Glass refraction for floating chrome
 * (dock, top pills, scanner HUD, and overlays).
 */
@Composable
fun SpectraCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = SquircleLarge,
    containerColor: Color = SpectraTheme.colors.surfaceCard,
    borderColor: Color = SpectraTheme.colors.surfaceCardBorder,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val clickable = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .pressScale(interactionSource, enabled = onClick != null)
            .clip(shape)
            .background(containerColor)
            .border(BorderStroke(1.dp, borderColor), shape)
            .then(clickable),
    ) {
        content()
    }
}

@Composable
fun LiquidGlassCard(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = SquircleLarge,
    tint: Color = SpectraTheme.colors.glassTint,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    LiquidGlassSurface(
        hazeState = hazeState,
        modifier = modifier,
        shape = shape,
        tint = tint,
        onClick = onClick,
        content = content,
    )
}

@Composable
fun LiquidGlassPill(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    tint: Color = SpectraTheme.colors.glassTint,
    intensity: LiquidGlassIntensity = LiquidGlassIntensity.SOFT,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    LiquidGlassSurface(
        hazeState = hazeState,
        modifier = modifier,
        shape = CircleShape,
        tint = tint,
        intensity = intensity,
        onClick = onClick,
        contentAlignment = Alignment.Center,
        content = content,
    )
}

data class DockItem(val label: String, val icon: ImageVector)

/**
 * Sleek floating navigation bar: a frosted Liquid Glass capsule with horizontal
 * icon+label pills paired with a matched-height detached circular Scan button.
 */
@Composable
fun FloatingLiquidGlassDock(
    hazeState: HazeState,
    items: List<DockItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SpectraTheme.colors
    // items order: 0 = Create, 1 = Scan, 2 = Saved
    val scanItem = items.getOrNull(1)
    val tabIndices = listOf(0, 2).filter { it < items.size }

    Row(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val softShadowColor = Color.Black.copy(alpha = if (colors.isDark) 0.35f else 0.14f)
        LiquidGlassSurface(
            hazeState = hazeState,
            shape = CircleShape,
            tint = if (colors.isDark) Color(0x8816161D) else Color(0xA6FFFFFF),
            intensity = LiquidGlassIntensity.VIVID,
            modifier = Modifier.shadow(
                elevation = 12.dp,
                shape = CircleShape,
                ambientColor = softShadowColor,
                spotColor = softShadowColor,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabIndices.forEach { idx ->
                    DockEntry(
                        item = items[idx],
                        selected = idx == selectedIndex,
                        onClick = { onSelect(idx) },
                    )
                }
            }
        }

        if (scanItem != null) {
            val scanSelected = selectedIndex == 1
            val interactionSource = remember { MutableInteractionSource() }
            val bg by animateColorAsState(
                targetValue = if (scanSelected) colors.accent else colors.primaryButton,
                label = "scanFabBg",
            )
            val fg by animateColorAsState(
                targetValue = if (scanSelected) colors.onAccent else colors.onPrimaryButton,
                label = "scanFabFg",
            )
            Box(
                modifier = Modifier
                    .pressScale(interactionSource, enabled = true)
                    .size(54.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = CircleShape,
                        ambientColor = softShadowColor,
                        spotColor = softShadowColor,
                    )
                    .clip(CircleShape)
                    .background(bg)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(1) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = scanItem.icon,
                    contentDescription = scanItem.label,
                    tint = fg,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun DockEntry(item: DockItem, selected: Boolean, onClick: () -> Unit) {
    val colors = SpectraTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val activeBg = if (colors.isDark) Color(0xFF2A2A35) else Color(0xFFE7E7EE)
    val pillColor by animateColorAsState(
        targetValue = if (selected) activeBg else Color.Transparent,
        label = "dockPill",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.textPrimary else colors.textSecondary,
        label = "dockContent",
    )
    Row(
        modifier = Modifier
            .pressScale(interactionSource, enabled = true)
            .clip(CircleShape)
            .background(pillColor)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(imageVector = item.icon, contentDescription = item.label, tint = contentColor, modifier = Modifier.size(19.dp))
        Text(
            text = item.label,
            color = contentColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

data class SpectraToastData(
    val id: Long = System.currentTimeMillis(),
    val message: String,
    val isError: Boolean = false,
)

/** Custom in-app Liquid Glass toast pill replacing harsh native Android Toasts. */
@Composable
fun SpectraToastBanner(
    toast: SpectraToastData?,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    val colors = SpectraTheme.colors
    AnimatedVisibility(
        visible = toast != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier.statusBarsPadding().padding(top = 12.dp, start = 20.dp, end = 20.dp),
    ) {
        toast?.let { data ->
            val iconTint = if (data.isError) Color(0xFFEF4444) else colors.accent
            LiquidGlassPill(
                hazeState = hazeState,
                tint = colors.glassTintStrong,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (data.isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = data.message,
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}
