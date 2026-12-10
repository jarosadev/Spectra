package com.spectra.app.domain

import com.spectra.app.domain.generator.ContrastChecker
import com.spectra.app.domain.generator.ContrastLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastCheckerTest {

    @Test
    fun blackOnWhiteIsOptimalWith21To1() {
        val report = ContrastChecker.evaluate(
            fgColorArgb = 0xFF000000.toInt(),
            bgColorArgb = 0xFFFFFFFF.toInt(),
        )
        assertEquals(21.0, report.ratio, 0.05)
        assertTrue(report.isDarkOnLight)
        assertEquals(ContrastLevel.OPTIMAL, report.level)
    }

    @Test
    fun whiteOnBlackTriggersInvertedWarning() {
        val report = ContrastChecker.evaluate(
            fgColorArgb = 0xFFFFFFFF.toInt(),
            bgColorArgb = 0xFF000000.toInt(),
        )
        assertEquals(21.0, report.ratio, 0.05)
        assertFalse(report.isDarkOnLight)
        assertEquals(ContrastLevel.INVERTED_WARNING, report.level)
    }

    @Test
    fun similarPastelColorsTriggerLowContrast() {
        val report = ContrastChecker.evaluate(
            fgColorArgb = 0xFF94A3B8.toInt(),
            bgColorArgb = 0xFFF1F5F9.toInt(),
        )
        assertTrue(report.ratio < 4.5)
        assertTrue(report.isDarkOnLight)
        assertEquals(ContrastLevel.LOW_CONTRAST, report.level)
    }

    @Test
    fun deepNavyOnCreamIsOptimal() {
        val report = ContrastChecker.evaluate(
            fgColorArgb = 0xFF0F172A.toInt(),
            bgColorArgb = 0xFFFDF8EE.toInt(),
        )
        assertTrue(report.ratio >= 4.5)
        assertTrue(report.isDarkOnLight)
        assertEquals(ContrastLevel.OPTIMAL, report.level)
    }
}
