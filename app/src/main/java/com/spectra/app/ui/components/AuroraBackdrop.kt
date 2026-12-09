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
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import com.spectra.app.ui.theme.SpectraTheme
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated aurora canvas: 3 radial orbs drifting slowly. Acts as the Haze source
 * that every Liquid Glass surface refracts.
 */
@Composable
fun AuroraBackdrop(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    val colors = SpectraTheme.colors
    val transition = rememberInfiniteTransition(label = "aurora")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = 36_000, easing = LinearEasing), RepeatMode.Restart),
        label = "auroraPhase",
    )
    val orbAlpha = if (colors.isDark) 0.55f else 0.42f

    Canvas(modifier = modifier.fillMaxSize().hazeSource(hazeState)) {
        drawRect(Brush.verticalGradient(listOf(colors.background, colors.backgroundAlt, colors.background)))

        val w = size.width
        val h = size.height
        val radius = maxOf(w, h) * 0.62f

        fun orb(color: Color, cx: Float, cy: Float, r: Float) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = orbAlpha), color.copy(alpha = 0f)),
                    center = Offset(cx, cy),
                    radius = r,
                ),
                radius = r,
                center = Offset(cx, cy),
            )
        }

        orb(
            colors.aurora.orbPrimary,
            w * (0.25f + 0.18f * sin(phase)),
            h * (0.22f + 0.10f * cos(phase * 1f)),
            radius,
        )
        orb(
            colors.aurora.orbSecondary,
            w * (0.78f + 0.14f * cos(phase + 1.7f)),
            h * (0.50f + 0.14f * sin(phase + 1.7f)),
            radius * 0.9f,
        )
        orb(
            colors.aurora.orbTertiary,
            w * (0.40f + 0.20f * sin(phase + 3.4f)),
            h * (0.82f + 0.08f * cos(phase + 3.4f)),
            radius * 0.85f,
        )
    }
}
