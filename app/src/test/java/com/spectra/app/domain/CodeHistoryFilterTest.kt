package com.spectra.app.domain

import com.spectra.app.data.local.db.CodeItemEntity
import com.spectra.app.data.local.db.toDomain
import com.spectra.app.data.local.db.toEntity
import com.spectra.app.data.repository.CodeHistoryFilters
import com.spectra.app.domain.model.CodeCategory
import com.spectra.app.domain.model.CodeFormat
import com.spectra.app.domain.model.CodeItem
import com.spectra.app.domain.model.CodeSource
import com.spectra.app.domain.model.HistoryFilter
import com.spectra.app.domain.model.ThemePreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CodeHistoryFilterTest {

    private fun item(
        id: Long,
        raw: String,
        title: String,
        category: CodeCategory = CodeCategory.TEXT,
        source: CodeSource = CodeSource.SCANNED,
        favorite: Boolean = false,
    ) = CodeItem(
        id = id,
        rawValue = raw,
        displayTitle = title,
        category = category,
        format = CodeFormat.QR_CODE,
        source = source,
        isFavorite = favorite,
        createdAtEpochMillis = id,
    )

    private val sample = listOf(
        item(1, "https://spectra.app", "Spectra Site", CodeCategory.URL, CodeSource.SCANNED, true),
        item(2, "WIFI:T:WPA;S:Home;P:secret;;", "Home Wi-Fi", CodeCategory.WIFI, CodeSource.GENERATED),
        item(3, "hello world", "Note", CodeCategory.TEXT, CodeSource.GENERATED, true),
        item(4, "tel:+123456", "Call Bob", CodeCategory.PHONE, CodeSource.SCANNED),
    )

    @Test
    fun entityRoundTripPreservesAllFields() {
        val original = item(7, "abc", "Title", CodeCategory.EMAIL_SMS, CodeSource.GENERATED, true)
            .copy(format = CodeFormat.PDF_417, fgColorArgb = 0xFF112233.toInt(), bgColorArgb = 0xFFEEEEEE.toInt())
        val entity = original.toEntity()
        assertEquals("EMAIL_SMS", entity.category)
        assertEquals("PDF_417", entity.format)
        assertEquals("GENERATED", entity.source)
        assertEquals(original, entity.toDomain())
    }

    @Test
    fun unknownEnumNamesFallBackSafely() {
        val entity = CodeItemEntity(
            id = 1, rawValue = "x", displayTitle = "x", category = "???", format = "???",
            source = "???", isFavorite = false, fgColorArgb = 0, bgColorArgb = 0, createdAtEpochMillis = 1,
        )
        val domain = entity.toDomain()
        assertEquals(CodeCategory.TEXT, domain.category)
        assertEquals(CodeFormat.QR_CODE, domain.format)
        assertEquals(CodeSource.SCANNED, domain.source)
    }

    @Test
    fun searchMatchesTitleAndPayloadCaseInsensitively() {
        assertEquals(listOf(1L), CodeHistoryFilters.apply(sample, query = "SPECTRA").map { it.id })
        assertEquals(listOf(2L), CodeHistoryFilters.apply(sample, query = "secret").map { it.id })
        assertEquals(sample.size, CodeHistoryFilters.apply(sample, query = "   ").size)
        assertTrue(CodeHistoryFilters.apply(sample, query = "zzz").isEmpty())
    }

    @Test
    fun historyFilterSelectsExpectedItems() {
        assertEquals(4, CodeHistoryFilters.apply(sample, HistoryFilter.ALL).size)
        assertEquals(listOf(1L, 3L), CodeHistoryFilters.apply(sample, HistoryFilter.FAVORITES).map { it.id })
        assertEquals(listOf(1L, 4L), CodeHistoryFilters.apply(sample, HistoryFilter.SCANNED).map { it.id })
        assertEquals(listOf(2L, 3L), CodeHistoryFilters.apply(sample, HistoryFilter.GENERATED).map { it.id })
    }

    @Test
    fun categoryFilterCombinesWithOtherFilters() {
        assertEquals(listOf(2L), CodeHistoryFilters.apply(sample, category = CodeCategory.WIFI).map { it.id })
        assertTrue(
            CodeHistoryFilters.apply(sample, HistoryFilter.FAVORITES, category = CodeCategory.WIFI).isEmpty(),
        )
        assertEquals(
            listOf(3L),
            CodeHistoryFilters.apply(sample, HistoryFilter.GENERATED, "hello", CodeCategory.TEXT).map { it.id },
        )
    }

    @Test
    fun enumContracts() {
        assertTrue(CodeCategory.URL.isHeroBento)
        assertTrue(CodeCategory.WIFI.isHeroBento)
        assertEquals(2, CodeCategory.entries.count { it.isHeroBento })
        assertEquals(8, CodeCategory.entries.size)
        assertTrue(CodeFormat.QR_CODE.is2D)
        assertFalse(CodeFormat.EAN_13.is2D)
        assertEquals("EAN-13", CodeFormat.EAN_13.displayName)
        assertEquals(ThemePreference.DARK, com.spectra.app.domain.model.UserPreferences().themePreference)
    }
}
