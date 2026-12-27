package com.ledgerline.journal.data.screenshot

import org.junit.Assert.assertEquals
import org.junit.Test

class RetryPolicyTest {
    @Test fun exponentialBackoffIsCapped() {
        assertEquals(30_000L, RetryPolicy.delayMillis(0))
        assertEquals(60_000L, RetryPolicy.delayMillis(1))
        assertEquals(21_600_000L, RetryPolicy.delayMillis(100))
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeAttemptIsRejected() { RetryPolicy.delayMillis(-1) }
}
