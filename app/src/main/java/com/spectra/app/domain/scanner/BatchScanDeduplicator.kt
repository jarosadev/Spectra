package com.spectra.app.domain.scanner

/**
 * Pure-JVM deduplicator for continuous batch scanning.
 * Rejects repeated reads of the same rawValue within [cooldownMs],
 * accepts distinct values immediately, and tracks session count and latest value.
 */
class BatchScanDeduplicator(
    private val cooldownMs: Long = DEFAULT_COOLDOWN_MS,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    private val lastAcceptedAtByValue = LinkedHashMap<String, Long>()

    var sessionCount: Int = 0
        private set

    var latestRawValue: String? = null
        private set

    @Synchronized
    fun shouldAccept(rawValue: String): Boolean {
        val trimmed = rawValue.trim()
        if (trimmed.isEmpty()) return false

        val now = clock()
        val previous = lastAcceptedAtByValue[trimmed]
        if (previous != null && (now - previous) < cooldownMs) {
            return false
        }

        lastAcceptedAtByValue[trimmed] = now
        sessionCount += 1
        latestRawValue = trimmed
        pruneExpired(now)
        return true
    }

    @Synchronized
    fun reset() {
        lastAcceptedAtByValue.clear()
        sessionCount = 0
        latestRawValue = null
    }

    private fun pruneExpired(now: Long) {
        if (lastAcceptedAtByValue.size <= 64) return
        val iterator = lastAcceptedAtByValue.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if ((now - entry.value) >= cooldownMs) {
                iterator.remove()
            }
        }
    }

    companion object {
        const val DEFAULT_COOLDOWN_MS: Long = 2_500L
    }
}
