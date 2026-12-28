package com.ledgerline.journal.ui.screens.home

import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.domain.DailyRiskLevel
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class TodaySectionsTest {
    private val zone = ZoneId.of("Africa/Addis_Ababa")
    private val today = LocalDate.of(2026, 12, 4)
    private fun at(date: LocalDate) = date.atStartOfDay(zone).toInstant().toEpochMilli()
    @Test fun planCountsOnlyClosedTradesWithFullyCompletedChecklists() {
        val rules = listOf("Entry", "Risk")
        val rows = listOf(
            Trade(exitPrice = 1.0, checklistRules = rules, checklistCompleted = rules, followedPlan = false),
            Trade(exitPrice = 1.0, checklistRules = rules, checklistCompleted = listOf("Entry"), followedPlan = true),
            Trade(exitPrice = 1.0),
            Trade(checklistRules = rules, checklistCompleted = rules),
        )
        assertEquals(1 to 2, checklistCompletion(rows))
        assertEquals(0 to 0, checklistCompletion(listOf(Trade(exitPrice = 1.0))))
    }
    @Test fun riskAndOpenTradesAlwaysUseAllTradesNotSelectedPeriod() {
        val trades = listOf(
            Trade(id = "open-old", entryTime = at(today.minusYears(2))),
            Trade(id = "today-loss", entryTime = at(today.minusDays(1)), exitPrice = 1.0, exitTime = at(today), brokerNetPnl = -90.0),
            Trade(id = "old-loss", exitPrice = 1.0, exitTime = at(today.minusDays(2)), brokerNetPnl = -500.0),
        )
        val expected = dailySections(trades, 100.0, today, zone)
        DashboardPeriod.entries.forEach { period ->
            val result = dashboardSections(trades, 100.0, period, today, zone)
            assertEquals(expected, result.daily)
            assertEquals(listOf("open-old"), result.daily.open.map { it.id })
            assertEquals(-90.0, result.daily.risk.realizedNet, 0.0)
            assertEquals(DailyRiskLevel.NEAR, result.daily.risk.level)
            if (period == DashboardPeriod.DAY) assertEquals(listOf("today-loss"), result.periodTrades.map { it.id })
        }
    }
}
