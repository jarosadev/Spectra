package com.spectra.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.spectra.app.domain.model.AuroraAccent

@Immutable
data class AuroraPalette(
    val accent: Color,
    val accentSoft: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
)

@Immutable
data class SpectraColors(
    val isDark: Boolean,
    val background: Color,
    val backgroundAlt: Color,
    val surfaceCard: Color,
    val surfaceCardAlt: Color,
    val surfaceCardBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val onAccent: Color,
    val glassTint: Color,
    val glassTintStrong: Color,
    val specularHigh: Color,
    val specularLow: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentGlow: Color,
    val aurora: AuroraPalette,
) {
    /** Specular rim: bright at the top-left edge fading to a faint trailing edge. */
    val specularRimBrush: Brush
        get() = Brush.linearGradient(listOf(specularHigh, specularLow, specularHigh.copy(alpha = specularHigh.alpha * 0.45f)))
}

val EmeraldPalette = AuroraPalette(
    accent = Color(0xFF34D399),
    accentSoft = Color(0xFF6EE7B7),
    orbPrimary = Color(0xFF10B981),
    orbSecondary = Color(0xFF22D3EE),
    orbTertiary = Color(0xFF3B82F6),
)

val OceanPalette = AuroraPalette(
    accent = Color(0xFF38BDF8),
    accentSoft = Color(0xFF7DD3FC),
    orbPrimary = Color(0xFF0EA5E9),
    orbSecondary = Color(0xFF6366F1),
    orbTertiary = Color(0xFF14B8A6),
)

val AmethystPalette = AuroraPalette(
    accent = Color(0xFFA78BFA),
    accentSoft = Color(0xFFC4B5FD),
    orbPrimary = Color(0xFF8B5CF6),
    orbSecondary = Color(0xFFEC4899),
    orbTertiary = Color(0xFF6366F1),
)

fun AuroraAccent.palette(): AuroraPalette = when (this) {
    AuroraAccent.EMERALD -> EmeraldPalette
    AuroraAccent.OCEAN -> OceanPalette
    AuroraAccent.AMETHYST -> AmethystPalette
}

fun obsidianDark(aurora: AuroraPalette) = SpectraColors(
    isDark = true,
    background = Color(0xFF03060B),
    backgroundAlt = Color(0xFF08101C),
    surfaceCard = Color(0xE00D1521),
    surfaceCardAlt = Color(0xFF152030),
    surfaceCardBorder = Color(0x20FFFFFF),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFB8C7DA),
    onAccent = Color(0xFF03140E),
    glassTint = Color(0x2E071018),
    glassTintStrong = Color(0x52060D14),
    specularHigh = Color(0x88FFFFFF),
    specularLow = Color(0x14FFFFFF),
    accent = aurora.accent,
    accentSoft = aurora.accentSoft,
    accentGlow = aurora.accent.copy(alpha = 0.55f),
    aurora = aurora,
)

fun pearlFrostLight(aurora: AuroraPalette) = SpectraColors(
    isDark = false,
    background = Color(0xFFEEF3FA),
    backgroundAlt = Color(0xFFDCE6F4),
    surfaceCard = Color(0xEBFFFFFF),
    surfaceCardAlt = Color(0xFFE9EFF8),
    surfaceCardBorder = Color(0x140F172A),
    textPrimary = Color(0xFF0B1320),
    textSecondary = Color(0xFF3E4F66),
    onAccent = Color(0xFF03140E),
    glassTint = Color(0x42FFFFFF),
    glassTintStrong = Color(0x6BFFFFFF),
    specularHigh = Color(0xE6FFFFFF),
    specularLow = Color(0x38FFFFFF),
    accent = aurora.accent,
    accentSoft = aurora.accentSoft,
    accentGlow = aurora.accent.copy(alpha = 0.45f),
    aurora = aurora,
)
