package com.spectra.app.ui.scanner

import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spectra.app.R
import com.spectra.app.ui.components.LiquidGlassCard
import com.spectra.app.ui.components.LiquidGlassPill
import com.spectra.app.ui.theme.SpectraTheme
import dev.chrisbanes.haze.HazeState

/** Phase 1 placeholder: the Liquid Glass viewfinder frame that CameraX (Phase 2) will fill. */
@Composable
fun ScannerPlaceholderScreen(
    hazeState: HazeState,
    onDemoScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SpectraTheme.colors
    val context = LocalContext.current
    val demoSaved = stringResource(R.string.scanner_demo_saved)
    val transition = rememberInfiniteTransition(label = "scanLine")
    val line by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
        label = "scanLineY",
    )

    Column(
        modifier = modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                stringResource(R.string.scanner_title),
                color = colors.textPrimary,
                style = MaterialTheme.typography.headlineSmall,
            )
            LiquidGlassPill(hazeState = hazeState) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Lock, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    Text(
                        stringResource(R.string.scanner_badge_offline),
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }

        LiquidGlassCard(
            hazeState = hazeState,
            shape = RoundedCornerShape(36.dp),
            modifier = Modifier.fillMaxWidth().aspectRatio(0.9f),
        ) {
            val accent = colors.accent
            Canvas(modifier = Modifier.fillMaxSize().padding(28.dp)) {
                val arm = size.minDimension * 0.18f
                val stroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                val w = size.width
                val h = size.height
                fun corner(x: Float, y: Float, dx: Float, dy: Float) {
                    drawLine(accent, Offset(x, y), Offset(x + dx * arm, y), stroke.width, StrokeCap.Round)
                    drawLine(accent, Offset(x, y), Offset(x, y + dy * arm), stroke.width, StrokeCap.Round)
                }
                corner(0f, 0f, 1f, 1f)
                corner(w, 0f, -1f, 1f)
                corner(0f, h, 1f, -1f)
                corner(w, h, -1f, -1f)
                val y = h * line
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, accent, Color.Transparent),
                    ),
                    topLeft = Offset(w * 0.06f, y),
                    size = Size(w * 0.88f, 4.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
            }
        }

        Text(
            stringResource(R.string.scanner_placeholder_title),
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.scanner_placeholder_subtitle),
            color = colors.textSecondary,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.scanner_action_demo_save),
            color = colors.onAccent,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.accent)
                .clickable {
                    onDemoScan()
                    Toast.makeText(context, demoSaved, Toast.LENGTH_SHORT).show()
                }
                .padding(horizontal = 24.dp, vertical = 12.dp),
        )
    }
}
