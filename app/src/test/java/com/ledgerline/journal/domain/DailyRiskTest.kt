package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Trade
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class DailyRiskTest {
    private val zone = ZoneId.of("Africa/Addis_Ababa")
    private val date = LocalDate.of(2026, 12, 4)
    private fun closed(id: String, amount: Double, time: Instant) = Trade(id = id, entryPrice = 1.0, exitPrice = 2.0, exitTime = time.toEpochMilli(), brokerNetPnl = amount)
    @Test fun countsOnlyClosedResultsOnLocalExitDateAndUsesNetLoss() {
        val list = listOf(closed("loss", -100.0, Instant.parse("2026-12-03T22:00:00Z")), closed("win", 20.0, Instant.parse("2026-12-04T10:00:00Z")), closed("old", -500.0, Instant.parse("2026-12-03T10:00:00Z")), Trade(id = "open"))
        val result = calculateDailyRisk(list, 100.0, date, zone)
        assertEquals(80.0, result.loss, 0.001)
        assertEquals(DailyRiskLevel.NEAR, result.level)
    }
    @Test fun disabledAndReachedThresholds() {
        val trades = listOf(closed("x", -100.0, Instant.parse("2026-12-04T10:00:00Z")))
        assertEquals(DailyRiskLevel.DISABLED, calculateDailyRisk(trades, 0.0, date, zone).level)
        assertEquals(DailyRiskLevel.REACHED, calculateDailyRisk(trades, 100.0, date, zone).level)
    }
}
