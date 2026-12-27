package com.ledgerline.journal.data.screenshot

/** Backoff for durable screenshot work. The caller must persist attempts and schedule the work. */
internal object RetryPolicy {
    private const val INITIAL_DELAY_MS = 30_000L
    private const val MAX_DELAY_MS = 6 * 60 * 60 * 1_000L

    fun delayMillis(attempt: Int): Long {
        require(attempt >= 0)
        return (INITIAL_DELAY_MS * (1L shl attempt.coerceAtMost(20))).coerceAtMost(MAX_DELAY_MS)
    }
}
