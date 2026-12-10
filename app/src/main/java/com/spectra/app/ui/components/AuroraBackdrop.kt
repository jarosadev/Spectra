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
    val orbAlpha = if (colors.isDark) 0.72f else 0.48f
    val ringAlpha = if (colors.isDark) 0.22f else 0.18f

    Canvas(modifier = modifier.fillMaxSize().hazeSource(hazeState)) {
        drawRect(Brush.verticalGradient(listOf(colors.background, colors.backgroundAlt, colors.background)))

        val w = size.width
        val h = size.height
        val radius = minOf(w, h) * 0.68f

        fun orb(color: Color, cx: Float, cy: Float, r: Float, alpha: Float = orbAlpha) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        color.copy(alpha = alpha),
                        color.copy(alpha = alpha * 0.38f),
                        color.copy(alpha = 0f),
                    ),
                    center = Offset(cx, cy),
                    radius = r,
                ),
                radius = r,
                center = Offset(cx, cy),
            )
        }

        // Sculpted high-contrast luminous aurora orbs so Liquid Glass refraction is visibly crisp
        orb(
            colors.aurora.orbPrimary,
            w * (0.18f + 0.16f * sin(phase)),
            h * (0.16f + 0.08f * cos(phase)),
            radius * 0.95f,
        )
        orb(
            colors.aurora.orbSecondary,
            w * (0.86f + 0.12f * cos(phase + 1.7f)),
            h * (0.42f + 0.12f * sin(phase + 1.7f)),
            radius * 0.82f,
        )
        orb(
            colors.aurora.orbTertiary,
            w * (0.28f + 0.18f * sin(phase + 3.4f)),
            h * (0.78f + 0.08f * cos(phase + 3.4f)),
            radius * 0.88f,
        )
        // Bright prism caustic core behind the mid-screen Bento cards
        orb(
            colors.accentSoft,
            w * (0.62f + 0.14f * cos(phase * 1.3f)),
            h * (0.26f + 0.09f * sin(phase * 1.3f)),
            radius * 0.44f,
            alpha = if (colors.isDark) 0.42f else 0.30f,
        )

        // Subtle luminous prism arcs to accentuate optical edge bending through glass rims
        val arcStroke = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.008f)
        drawCircle(
            brush = Brush.sweepGradient(
                listOf(
                    Color.Transparent,
                    colors.aurora.orbPrimary.copy(alpha = ringAlpha),
                    colors.aurora.orbSecondary.copy(alpha = ringAlpha * 1.2f),
                    Color.Transparent,
                ),
            ),
            radius = w * 0.52f,
            center = Offset(w * 0.78f, h * 0.32f),
            style = arcStroke,
        )
        drawCircle(
            brush = Brush.sweepGradient(
                listOf(
                    Color.Transparent,
                    colors.aurora.orbTertiary.copy(alpha = ringAlpha),
                    colors.accent.copy(alpha = ringAlpha),
                    Color.Transparent,
                ),
            ),
            radius = w * 0.46f,
            center = Offset(w * 0.22f, h * 0.72f),
            style = arcStroke,
        )
    }
}
