package com.spectra.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
    onClick: (() -> Unit)? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable () -> Unit,
) {
    val colors = SpectraTheme.colors
    val isDark = colors.isDark
    val glassStyle = remember(shape, tint, isDark) {
        if (isDark) {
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
    }
    val sheenBrush = remember(isDark) {
        if (isDark) {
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
            .border(BorderStroke(1.dp, colors.specularRimBrush), shape)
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
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    LiquidGlassSurface(
        hazeState = hazeState,
        modifier = modifier,
        shape = CircleShape,
        tint = tint,
        onClick = onClick,
        contentAlignment = Alignment.Center,
        content = content,
    )
}

data class DockItem(val label: String, val icon: ImageVector)

/**
 * Floating dock suspended above the system navigation bar with an animated glowing accent pill
 * behind the selected item.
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
    LiquidGlassSurface(
        hazeState = hazeState,
        shape = CircleShape,
        tint = colors.glassTintStrong,
        modifier = modifier.navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                DockEntry(item = item, selected = index == selectedIndex, onClick = { onSelect(index) })
            }
        }
    }
}

@Composable
private fun DockEntry(item: DockItem, selected: Boolean, onClick: () -> Unit) {
    val colors = SpectraTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pillColor by animateColorAsState(
        targetValue = if (selected) colors.accent else Color.Transparent,
        label = "dockPill",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.onAccent else colors.textSecondary,
        label = "dockContent",
    )
    val glowAlpha by animateFloatAsState(if (selected) 1f else 0f, label = "dockGlow")
    Row(
        modifier = Modifier
            .pressScale(interactionSource, enabled = true)
            .shadow(
                elevation = (14f * glowAlpha).dp,
                shape = CircleShape,
                ambientColor = colors.accentGlow,
                spotColor = colors.accentGlow,
            )
            .clip(CircleShape)
            .background(pillColor)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Tab, onClick = onClick)
            .padding(horizontal = if (selected) 18.dp else 14.dp, vertical = 12.dp)
            .animateContentSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = item.icon, contentDescription = item.label, tint = contentColor)
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = item.label,
                color = contentColor,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}
