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
    background = Color(0xFF070B12),
    backgroundAlt = Color(0xFF0D1522),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF9AA8BC),
    onAccent = Color(0xFF04130E),
    glassTint = Color(0x24FFFFFF),
    glassTintStrong = Color(0x3DFFFFFF),
    specularHigh = Color(0xB3FFFFFF),
    specularLow = Color(0x1AFFFFFF),
    accent = aurora.accent,
    accentSoft = aurora.accentSoft,
    accentGlow = aurora.accent.copy(alpha = 0.45f),
    aurora = aurora,
)

fun pearlFrostLight(aurora: AuroraPalette) = SpectraColors(
    isDark = false,
    background = Color(0xFFF3F6FB),
    backgroundAlt = Color(0xFFE6ECF6),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF4B5A70),
    onAccent = Color(0xFF04130E),
    glassTint = Color(0x66FFFFFF),
    glassTintStrong = Color(0x99FFFFFF),
    specularHigh = Color(0xFFFFFFFF),
    specularLow = Color(0x66FFFFFF),
    accent = aurora.accent,
    accentSoft = aurora.accentSoft,
    accentGlow = aurora.accent.copy(alpha = 0.40f),
    aurora = aurora,
)
