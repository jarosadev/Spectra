package com.spectra.app.domain

import com.spectra.app.domain.model.CodeCategory
import com.spectra.app.ui.home.ClipboardClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClipboardClassifierTest {
    @Test
    fun classifiesCommonPayloads() {
        assertEquals(CodeCategory.URL, ClipboardClassifier.classify("https://example.com/a")?.category)
        assertEquals(CodeCategory.URL, ClipboardClassifier.classify("www.example.com")?.category)
        assertEquals(CodeCategory.WIFI, ClipboardClassifier.classify("WIFI:T:WPA;S:Home;P:x;;")?.category)
        assertEquals(CodeCategory.PHONE, ClipboardClassifier.classify("+58 412-555-0100")?.category)
        assertEquals(CodeCategory.TEXT, ClipboardClassifier.classify("hello there")?.category)
    }

    @Test
    fun rejectsEmptyAndHugeText() {
        assertNull(ClipboardClassifier.classify(null))
        assertNull(ClipboardClassifier.classify("   "))
        assertNull(ClipboardClassifier.classify("a".repeat(2001)))
    }

    @Test
    fun buildsReadableTitles() {
        assertEquals("example.com", ClipboardClassifier.titleFor("https://www.example.com/path?q=1", CodeCategory.URL))
        assertEquals("Home", ClipboardClassifier.titleFor("WIFI:T:WPA;S:Home;P:x;;", CodeCategory.WIFI))
    }
}
