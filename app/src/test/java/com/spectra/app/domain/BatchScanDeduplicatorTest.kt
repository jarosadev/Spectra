package com.spectra.app.domain

import com.spectra.app.domain.scanner.BatchScanDeduplicator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchScanDeduplicatorTest {

    @Test
    fun ignoresSameValueWithinCooldownWindow() {
        var now = 1_000L
        val deduplicator = BatchScanDeduplicator(cooldownMs = 2_500L, clock = { now })

        assertTrue(deduplicator.shouldAccept("https://spectra.app"))
        assertEquals(1, deduplicator.sessionCount)
        assertEquals("https://spectra.app", deduplicator.latestRawValue)

        now += 1_000L
        assertFalse(deduplicator.shouldAccept("https://spectra.app"))
        assertEquals(1, deduplicator.sessionCount)

        now += 1_499L // total 2,499ms
        assertFalse(deduplicator.shouldAccept("https://spectra.app"))
        assertEquals(1, deduplicator.sessionCount)

        now += 1L // total 2,500ms -> allowed again
        assertTrue(deduplicator.shouldAccept("https://spectra.app"))
        assertEquals(2, deduplicator.sessionCount)
    }

    @Test
    fun acceptsDistinctValuesImmediately() {
        val now = 5_000L
        val deduplicator = BatchScanDeduplicator(cooldownMs = 2_500L, clock = { now })

        assertTrue(deduplicator.shouldAccept("CODE-A"))
        assertTrue(deduplicator.shouldAccept("CODE-B"))
        assertTrue(deduplicator.shouldAccept("CODE-C"))

        assertEquals(3, deduplicator.sessionCount)
        assertEquals("CODE-C", deduplicator.latestRawValue)

        // CODE-A is still inside cooldown at the same timestamp
        assertFalse(deduplicator.shouldAccept("CODE-A"))
        assertEquals(3, deduplicator.sessionCount)
    }

    @Test
    fun rejectsBlankAndResetsCleanly() {
        val deduplicator = BatchScanDeduplicator(clock = { 10_000L })

        assertFalse(deduplicator.shouldAccept(""))
        assertFalse(deduplicator.shouldAccept("   "))
        assertEquals(0, deduplicator.sessionCount)
        assertNull(deduplicator.latestRawValue)

        assertTrue(deduplicator.shouldAccept("ITEM-1"))
        assertEquals(1, deduplicator.sessionCount)

        deduplicator.reset()
        assertEquals(0, deduplicator.sessionCount)
        assertNull(deduplicator.latestRawValue)
        assertTrue(deduplicator.shouldAccept("ITEM-1"))
        assertEquals(1, deduplicator.sessionCount)
    }
}
