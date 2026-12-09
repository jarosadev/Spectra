package com.spectra.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.spectra.app.domain.model.AuroraAccent
import com.spectra.app.domain.model.ThemePreference

val LocalSpectraColors = compositionLocalOf { obsidianDark(EmeraldPalette) }

object SpectraTheme {
    val colors: SpectraColors
        @Composable @ReadOnlyComposable
        get() = LocalSpectraColors.current
}

@Composable
fun SpectraTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    auroraAccent: AuroraAccent = AuroraAccent.EMERALD,
    content: @Composable () -> Unit,
) {
    val dark = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }
    val spectraColors = remember(dark, auroraAccent) {
        val palette = auroraAccent.palette()
        if (dark) obsidianDark(palette) else pearlFrostLight(palette)
    }
    val scheme = if (dark) {
        darkColorScheme(
            primary = spectraColors.accent,
            onPrimary = spectraColors.onAccent,
            background = spectraColors.background,
            onBackground = spectraColors.textPrimary,
            surface = spectraColors.backgroundAlt,
            onSurface = spectraColors.textPrimary,
            onSurfaceVariant = spectraColors.textSecondary,
            surfaceContainerHigh = spectraColors.backgroundAlt,
            surfaceContainerLow = spectraColors.background,
            outline = Color.White.copy(alpha = 0.2f),
        )
    } else {
        lightColorScheme(
            primary = spectraColors.accent,
            onPrimary = spectraColors.onAccent,
            background = spectraColors.background,
            onBackground = spectraColors.textPrimary,
            surface = spectraColors.backgroundAlt,
            onSurface = spectraColors.textPrimary,
            onSurfaceVariant = spectraColors.textSecondary,
            outline = Color.Black.copy(alpha = 0.2f),
        )
    }
    CompositionLocalProvider(LocalSpectraColors provides spectraColors) {
        MaterialTheme(colorScheme = scheme, typography = SpectraTypography, content = content)
    }
}
