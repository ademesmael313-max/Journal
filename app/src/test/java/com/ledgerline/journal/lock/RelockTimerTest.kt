package com.ledgerline.journal.lock

import org.junit.Assert.*
import org.junit.Test

class RelockTimerTest {
    @Test fun locksAtThirtySeconds() {
        var now = 100L
        val timer = RelockTimer { now }
        assertFalse(timer.resumed())
        timer.stopped(); now += 29_999; assertFalse(timer.resumed())
        timer.stopped(); now += 30_000; assertTrue(timer.resumed())
        assertFalse(timer.resumed())
    }
    @Test fun clockResetFailsClosed() {
        var now = 100L
        val timer = RelockTimer { now }
        timer.stopped(); now = 0; assertTrue(timer.resumed())
    }
}
