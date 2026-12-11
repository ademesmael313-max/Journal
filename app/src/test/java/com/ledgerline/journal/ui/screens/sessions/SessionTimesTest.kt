package com.ledgerline.journal.ui.screens.sessions

import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class SessionTimesTest {
    @Test fun londonHoursFollowDaylightSaving() {
        val london = sessions.first { it.name == "London" }
        val winter = statusFor("London", sessionWindows(london, Instant.parse("2026-01-05T08:00:00Z")), Instant.parse("2026-01-05T08:00:00Z"))
        val summer = statusFor("London", sessionWindows(london, Instant.parse("2026-07-06T07:00:00Z")), Instant.parse("2026-07-06T07:00:00Z"))
        assertTrue(winter.active)
        assertEquals(Instant.parse("2026-01-05T17:00:00Z"), winter.window.end)
        assertTrue(summer.active)
        assertEquals(Instant.parse("2026-07-06T16:00:00Z"), summer.window.end)
    }

    @Test fun weekendFindsNextMondayAndOverlapIsRealIntersection() {
        val saturday = Instant.parse("2026-01-10T12:00:00Z")
        val statuses = sessionStatuses(saturday)
        assertTrue(statuses.none { it.active })
        assertEquals(Instant.parse("2026-01-12T13:00:00Z"), statuses.first().window.start)
        assertEquals(Instant.parse("2026-01-12T17:00:00Z"), statuses.first().window.end)
    }

    @Test fun closingBoundaryIsExclusive() {
        val london = sessions.first { it.name == "London" }
        val now = Instant.parse("2026-01-05T17:00:00Z")
        val status = statusFor("London", sessionWindows(london, now), now)
        assertFalse(status.active)
        assertEquals(Instant.parse("2026-01-06T08:00:00Z"), status.window.start)
    }
}
