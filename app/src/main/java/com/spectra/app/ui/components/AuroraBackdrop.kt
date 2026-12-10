package com.spectra.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.spectra.app.ui.theme.SpectraTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlin.math.cos
import kotlin.math.sin

/**
 * Calm, minimalist monochrome backdrop with a single ultra-subtle ambient halo
 * at the top so the interface stays focused, clean, and high-contrast.
 */
@Composable
fun AuroraBackdrop(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    val colors = SpectraTheme.colors
    val transition = rememberInfiniteTransition(label = "ambientHalo")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = 48_000, easing = LinearEasing), RepeatMode.Restart),
        label = "ambientPhase",
    )
    val haloAlpha = if (colors.isDark) 0.14f else 0.09f

    Canvas(modifier = modifier.fillMaxSize().hazeSource(hazeState)) {
        drawRect(
            Brush.verticalGradient(
                listOf(colors.background, colors.backgroundAlt, colors.background),
            ),
        )

        val w = size.width
        val h = size.height
        val radius = minOf(w, h) * 0.85f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    colors.aurora.orbPrimary.copy(alpha = haloAlpha),
                    Color.Transparent,
                ),
                center = Offset(w * (0.50f + 0.10f * sin(phase)), h * (0.10f + 0.03f * cos(phase))),
                radius = radius,
            ),
            radius = radius,
            center = Offset(w * (0.50f + 0.10f * sin(phase)), h * (0.10f + 0.03f * cos(phase))),
        )
    }
}
