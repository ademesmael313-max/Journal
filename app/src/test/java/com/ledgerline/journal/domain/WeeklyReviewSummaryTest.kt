package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Trade
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class WeeklyReviewSummaryTest {
    @Test fun selectsSevenLocalDaysAndSendsOnlyAggregates() {
        val zone = ZoneId.of("Africa/Addis_Ababa")
        val end = LocalDate.of(2026, 12, 7)
        fun date(day: LocalDate) = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val trades = listOf(
            Trade(id = "secret", symbol = "EURUSD", notes = "private", exitPrice = 1.0, exitTime = date(end.minusDays(6)), brokerNetPnl = 10.123),
            Trade(exitPrice = 1.0, exitTime = date(end), brokerNetPnl = -5.0, followedPlan = false),
            Trade(exitPrice = 1.0, exitTime = date(end.minusDays(7)), brokerNetPnl = -100.0),
            Trade(entryTime = date(end)),
        )
        val result = weeklyReviewSummary(trades, "USD", end, zone)
        assertEquals(2, result.closed)
        assertEquals(1, result.wins)
        assertEquals(1, result.losses)
        assertEquals(5.12, result.net, 0.00001)
        assertEquals(1, result.planFollowed)
        assertFalse(result.payload().containsKey("notes"))
        assertFalse(result.payload().toString().contains("EURUSD"))
    }
}
