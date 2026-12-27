package com.ledgerline.journal.reminder

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderTimeTest {
    @Test fun todayTomorrowAndExactTime() {
        val zone = ZoneId.of("Africa/Addis_Ababa")
        assertEquals(Instant.parse("2026-12-04T17:00:00Z"), nextReviewReminder(Instant.parse("2026-12-04T16:00:00Z"), zone, LocalTime.of(20, 0)))
        assertEquals(Instant.parse("2026-12-05T17:00:00Z"), nextReviewReminder(Instant.parse("2026-12-04T17:00:00Z"), zone, LocalTime.of(20, 0)))
        assertEquals(Instant.parse("2026-12-05T17:00:00Z"), nextReviewReminder(Instant.parse("2026-12-04T19:00:00Z"), zone, LocalTime.of(20, 0)))
    }
    @Test fun daylightSavingGapShiftsForwardAndOverlapUsesEarlierOccurrence() {
        val zone = ZoneId.of("America/New_York")
        assertEquals(Instant.parse("2026-03-08T07:30:00Z"), nextReviewReminder(Instant.parse("2026-03-08T06:00:00Z"), zone, LocalTime.of(2, 30)))
        assertEquals(Instant.parse("2026-11-01T05:30:00Z"), nextReviewReminder(Instant.parse("2026-11-01T04:00:00Z"), zone, LocalTime.of(1, 30)))
        assertEquals(Instant.parse("2026-11-02T06:30:00Z"), nextReviewReminder(Instant.parse("2026-11-01T06:00:00Z"), zone, LocalTime.of(1, 30)))
    }
    @Test fun respectsCurrentTimeZone() {
        assertEquals(Instant.parse("2026-12-04T20:00:00Z"), nextReviewReminder(Instant.parse("2026-12-04T15:00:00Z"), ZoneId.of("UTC"), LocalTime.of(20, 0)))
        assertEquals(Instant.parse("2026-12-04T17:00:00Z"), nextReviewReminder(Instant.parse("2026-12-04T15:00:00Z"), ZoneId.of("Africa/Addis_Ababa"), LocalTime.of(20, 0)))
    }
}
