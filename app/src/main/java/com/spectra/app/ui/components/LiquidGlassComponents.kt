package com.spectra.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.spectra.app.ui.theme.SpectraTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassOptics
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.hazeGlass
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
            refractionStrength = 0.22f,
            refractionDisplacement = 6.dp,
            refractionFoldStrength = 0f,
            refractionDetailIntensity = 0.10f,
            blurRadius = OpticalSizeValue.Fixed(24.dp),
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
                    contrast(0.03f)
                    chromaMultiplier(1.08f)
                    specularIntensity(0.24f)
                    ambientResponse(0.05f)
                    chromaticAberrationStrength(0f)
                    edgeShadow(Color.Transparent)
                    edgeOutline(Color.Transparent, 0.dp)
                    rimHighlight(0.28f, 1.dp, 0.08f)
                }
            } else {
                GlassStyle.clear.then {
                    optics(softOptics)
                    tint(tint)
                    shape(shape)
                    whitePoint(0.08f)
                    contrast(0.02f)
                    chromaMultiplier(1.06f)
                    specularIntensity(0.22f)
                    ambientResponse(0.05f)
                    chromaticAberrationStrength(0f)
                    edgeShadow(Color.Transparent)
                    edgeOutline(Color.Transparent, 0.dp)
                    rimHighlight(0.36f, 1.dp, 0.08f)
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
                        Color.White.copy(alpha = 0.11f),
                        Color.White.copy(alpha = 0.02f),
                        Color.Transparent,
                    ),
                )
            } else {
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.34f),
                        Color.White.copy(alpha = 0.08f),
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
    val borderBrush = remember(isDark, intensity, colors.surfaceCardBorder) {
        if (intensity == LiquidGlassIntensity.SOFT) {
            Brush.linearGradient(
                if (isDark) {
                    listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.07f), Color.White.copy(alpha = 0.12f))
                } else {
                    listOf(Color.White.copy(alpha = 0.88f), Color(0x1C000000), Color.White.copy(alpha = 0.55f))
                },
            )
        } else {
            Brush.linearGradient(listOf(colors.surfaceCardBorder, colors.surfaceCardBorder))
        }
    }
    Box(
        modifier = modifier
            .pressScale(interactionSource, enabled = onClick != null)
            .hazeGlass(input = HazeInput.Sources(hazeState), style = glassStyle)
            .background(sheenBrush, shape)
            .border(BorderStroke(0.9.dp, borderBrush), shape)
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

/**
 * In-window draggable bottom sheet rendered with real ultra-soft Liquid Glass (Haze blur +
 * gentle refraction + luminous rim). Runs inside the host window so [hazeState] blurs live
 * UI behind the sheet, automatically hides the soft keyboard, and supports smooth drag-down
 * dismissal from the top handle or sheet surface.
 */
@Composable
fun LiquidGlassBottomSheet(
    visible: Boolean,
    hazeState: HazeState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = SpectraTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 88.dp.toPx() }
    val dragOffsetY = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            dragOffsetY.snapTo(0f)
        }
    }

    BackHandler(enabled = visible, onBack = onDismiss)

    val baseScrimAlpha = if (colors.isDark) 0.30f else 0.14f
    val dragProgress = (dragOffsetY.value / (dismissThresholdPx * 2.5f)).coerceIn(0f, 1f)
    val sheetShape = RoundedCornerShape(30.dp)
    val sheetTint = if (colors.isDark) Color(0x8C16161F) else Color(0x7AFFFFFF)
    val shadowColor = Color.Black.copy(alpha = if (colors.isDark) 0.42f else 0.14f)

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = baseScrimAlpha * (1f - dragProgress)))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(
                animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow),
                initialOffsetY = { it },
            ) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            val draggableState = rememberDraggableState { delta ->
                scope.launch {
                    val next = (dragOffsetY.value + delta).coerceAtLeast(0f)
                    dragOffsetY.snapTo(next)
                }
            }

            LiquidGlassSurface(
                hazeState = hazeState,
                shape = sheetShape,
                tint = sheetTint,
                intensity = LiquidGlassIntensity.SOFT,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, dragOffsetY.value.roundToInt()) }
                    .shadow(
                        elevation = 16.dp,
                        shape = sheetShape,
                        ambientColor = shadowColor,
                        spotColor = shadowColor,
                    )
                    .draggable(
                        state = draggableState,
                        orientation = Orientation.Vertical,
                        onDragStopped = { velocity ->
                            if (dragOffsetY.value > dismissThresholdPx || velocity > 650f) {
                                onDismiss()
                            } else {
                                scope.launch {
                                    dragOffsetY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                        ),
                                    )
                                }
                            }
                        },
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Draggable top handle area
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onDismiss,
                            )
                            .padding(top = 12.dp, bottom = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(colors.textSecondary.copy(alpha = 0.32f)),
                        )
                    }
                    content()
                }
            }
        }
    }
}
