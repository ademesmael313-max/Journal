package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Mistake
import com.ledgerline.journal.data.model.Trade
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class ReviewAnalyticsTest {
    @Test fun drawdownUsesPeakToTrough() {
        val curve = listOf(100.0, 120.0, 90.0, 110.0, 80.0).mapIndexed { i, x -> EquityPoint(i.toLong(), x) }
        assertEquals(40.0, realizedMaxDrawdown(curve), 0.0)
        assertEquals(0.0, realizedMaxDrawdown(emptyList()), 0.0)
    }
    @Test fun groupsByLocalHourAndLossesOnly() {
        val time = Instant.parse("2026-12-04T10:00:00Z").toEpochMilli()
        val trades = listOf(
            Trade(entryTime = time, exitPrice = 1.0, brokerNetPnl = -20.0, mistakes = listOf(Mistake.CHASING, Mistake.EARLY_EXIT)),
            Trade(entryTime = time, exitPrice = 1.0, brokerNetPnl = 10.0, mistakes = listOf(Mistake.CHASING)),
            Trade(entryTime = time, mistakes = listOf(Mistake.CHASING)),
        )
        val hours = performanceByEntryHour(trades, ZoneId.of("Africa/Addis_Ababa"))
        assertEquals(13, hours.single().hour)
        assertEquals(-10.0, hours.single().pnl, 0.0)
        val losses = lossByMistake(trades)
        assertEquals(2, losses.size)
        assertTrue(losses.all { it.count == 1 && it.loss == 20.0 })
    }
}
