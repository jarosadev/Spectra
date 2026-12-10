package com.spectra.app.domain.generator

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

enum class ContrastLevel {
    OPTIMAL,
    LOW_CONTRAST,
    INVERTED_WARNING,
}

data class ContrastReport(
    val ratio: Double,
    val isDarkOnLight: Boolean,
    val level: ContrastLevel,
)

/**
 * Pure-JVM WCAG 2.1 luminance & contrast evaluator for QR/Barcode scannability.
 */
object ContrastChecker {

    const val MIN_OPTIMAL_RATIO = 4.5

    fun evaluate(fgColorArgb: Int, bgColorArgb: Int): ContrastReport {
        val fgLum = relativeLuminance(fgColorArgb)
        val bgLum = relativeLuminance(bgColorArgb)
        val lighter = max(fgLum, bgLum)
        val darker = min(fgLum, bgLum)
        val ratio = (lighter + 0.05) / (darker + 0.05)
        val isDarkOnLight = fgLum < bgLum

        val level = when {
            ratio < MIN_OPTIMAL_RATIO -> ContrastLevel.LOW_CONTRAST
            !isDarkOnLight -> ContrastLevel.INVERTED_WARNING
            else -> ContrastLevel.OPTIMAL
        }
        return ContrastReport(
            ratio = ratio,
            isDarkOnLight = isDarkOnLight,
            level = level,
        )
    }

    fun relativeLuminance(argb: Int): Double {
        val r = linearize(((argb ushr 16) and 0xFF) / 255.0)
        val g = linearize(((argb ushr 8) and 0xFF) / 255.0)
        val b = linearize((argb and 0xFF) / 255.0)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun linearize(channel: Double): Double =
        if (channel <= 0.03928) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
}
