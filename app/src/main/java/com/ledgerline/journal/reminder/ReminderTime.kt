package com.ledgerline.journal.reminder

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** Next local occurrence strictly after now; DST gaps shift forward, overlaps use the earlier offset. */
fun nextReviewReminder(now: Instant, zone: ZoneId, time: LocalTime): Instant {
    val date = now.atZone(zone).toLocalDate()
    val candidate = date.atTime(time).atZone(zone).toInstant()
    return if (candidate.isAfter(now)) candidate else date.plusDays(1).atTime(time).atZone(zone).toInstant()
}
