package com.spectra.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spectra.app.ui.theme.SpectraTheme
import dev.chrisbanes.haze.HazeState

/** Floating Liquid Glass segmented toggle for top-level controls (e.g. QR vs 1D Barcode). */
@Composable
fun <T> GlassSegmentedControl(
    hazeState: HazeState,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
) {
    LiquidGlassSurface(
        hazeState = hazeState,
        shape = CircleShape,
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = (if (fillWidth) Modifier.fillMaxWidth() else Modifier).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { (value, label) ->
                Segment(
                    label = label,
                    selected = value == selected,
                    fillWidth = fillWidth,
                    leadingDot = null,
                    onClick = { onSelect(value) },
                )
            }
        }
    }
}

/**
 * Clean recessed segmented control for inside surface cards (Settings, Appearance, Forms).
 * Avoids nesting Liquid Glass inside cards and fills available width cleanly without collapsing.
 */
@Composable
fun <T> SpectraSegmentedControl(
    options: List<Triple<T, String, Color?>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = true,
) {
    val colors = SpectraTheme.colors
    Row(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .clip(CircleShape)
            .background(colors.surfaceCardAlt)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { (value, label, dot) ->
            Segment(
                label = label,
                selected = value == selected,
                fillWidth = fillWidth,
                leadingDot = dot,
                onClick = { onSelect(value) },
            )
        }
    }
}

@Composable
private fun RowScope.Segment(
    label: String,
    selected: Boolean,
    fillWidth: Boolean,
    leadingDot: Color?,
    onClick: () -> Unit,
) {
    val colors = SpectraTheme.colors
    val background by animateColorAsState(
        if (selected) colors.accent else Color.Transparent,
        label = "segmentBg",
    )
    val content by animateColorAsState(
        if (selected) colors.onAccent else colors.textPrimary,
        label = "segmentFg",
    )
    val baseModifier = if (fillWidth) Modifier.weight(1f) else Modifier
    Row(
        modifier = baseModifier
            .clip(CircleShape)
            .background(background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = if (fillWidth) 10.dp else 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingDot != null) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.onAccent.copy(alpha = 0.85f) else leadingDot),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            color = content,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
