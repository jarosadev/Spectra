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
    val primaryButton: Color,
    val onPrimaryButton: Color,
    val glassTint: Color,
    val glassTintStrong: Color,
    val specularHigh: Color,
    val specularLow: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentGlow: Color,
    val aurora: AuroraPalette,
) {
    /** Crisp subtle glass rim: soft highlight at top-left fading gently around the edge. */
    val specularRimBrush: Brush
        get() = Brush.linearGradient(listOf(specularHigh, specularLow, specularHigh.copy(alpha = specularHigh.alpha * 0.45f)))
}

val EmeraldPalette = AuroraPalette(
    accent = Color(0xFF10B981),
    accentSoft = Color(0xFF34D399),
    orbPrimary = Color(0xFF10B981),
    orbSecondary = Color(0xFF14B8A6),
    orbTertiary = Color(0xFF0F766E),
)

val OceanPalette = AuroraPalette(
    accent = Color(0xFF3B82F6),
    accentSoft = Color(0xFF60A5FA),
    orbPrimary = Color(0xFF3B82F6),
    orbSecondary = Color(0xFF6366F1),
    orbTertiary = Color(0xFF1D4ED8),
)

val AmethystPalette = AuroraPalette(
    accent = Color(0xFF8B5CF6),
    accentSoft = Color(0xFFA78BFA),
    orbPrimary = Color(0xFF8B5CF6),
    orbSecondary = Color(0xFFA855F7),
    orbTertiary = Color(0xFF6D28D9),
)

fun AuroraAccent.palette(): AuroraPalette = when (this) {
    AuroraAccent.EMERALD -> EmeraldPalette
    AuroraAccent.OCEAN -> OceanPalette
    AuroraAccent.AMETHYST -> AmethystPalette
}

fun obsidianDark(aurora: AuroraPalette) = SpectraColors(
    isDark = true,
    background = Color(0xFF0A0A0D),
    backgroundAlt = Color(0xFF101015),
    surfaceCard = Color(0xFF16161C),
    surfaceCardAlt = Color(0xFF1F1F27),
    surfaceCardBorder = Color(0x18FFFFFF),
    textPrimary = Color(0xFFF5F5F7),
    textSecondary = Color(0xFF9898A6),
    onAccent = Color(0xFFFFFFFF),
    primaryButton = Color(0xFFF5F5F7),
    onPrimaryButton = Color(0xFF0A0A0D),
    glassTint = Color(0x99181820),
    glassTintStrong = Color(0xBD181820),
    specularHigh = Color(0x66FFFFFF),
    specularLow = Color(0x12FFFFFF),
    accent = aurora.accent,
    accentSoft = aurora.accentSoft,
    accentGlow = aurora.accent.copy(alpha = 0.28f),
    aurora = aurora,
)

fun pearlFrostLight(aurora: AuroraPalette) = SpectraColors(
    isDark = false,
    background = Color(0xFFF6F6F8),
    backgroundAlt = Color(0xFFEEEEF2),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceCardAlt = Color(0xFFF0F0F4),
    surfaceCardBorder = Color(0x1A000000),
    textPrimary = Color(0xFF111114),
    textSecondary = Color(0xFF666674),
    onAccent = Color(0xFFFFFFFF),
    primaryButton = Color(0xFF111114),
    onPrimaryButton = Color(0xFFFFFFFF),
    glassTint = Color(0xCCFFFFFF),
    glassTintStrong = Color(0xE2FFFFFF),
    specularHigh = Color(0xE6FFFFFF),
    specularLow = Color(0x28000000),
    accent = aurora.accent,
    accentSoft = aurora.accentSoft,
    accentGlow = aurora.accent.copy(alpha = 0.22f),
    aurora = aurora,
)
