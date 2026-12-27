package com.ledgerline.journal.ui.screens.home

import com.ledgerline.journal.data.model.Mistake
import com.ledgerline.journal.data.model.Trade
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardMistakeLossTest {
    private val today = LocalDate.of(2026, 12, 4)
    private fun at(date: LocalDate) = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private fun loss(date: LocalDate, amount: Double, vararg tags: Mistake) = Trade(
        entryTime = at(date.minusDays(50)), exitTime = at(date), exitPrice = 1.0,
        brokerNetPnl = amount, mistakes = tags.toList(),
    )

    @Test fun periodUsesExitDateAndAllExistingBoundaries() {
        val trades = listOf(
            loss(today, -1.0, Mistake.CHASING),
            loss(today.minusDays(2), -2.0, Mistake.CHASING),
            loss(today.minusDays(4), -4.0, Mistake.CHASING),
            loss(today.minusMonths(1), -8.0, Mistake.CHASING),
            loss(today.minusYears(1), -16.0, Mistake.CHASING),
        )
        fun total(period: DashboardPeriod) = dashboardMistakeLosses(filterDashboardTrades(trades, period, today)).single().loss
        assertEquals(1.0, total(DashboardPeriod.DAY), 0.0)
        assertEquals(7.0, total(DashboardPeriod.WEEK), 0.0)
        assertEquals(3.0, total(DashboardPeriod.MONTH), 0.0)
        assertEquals(15.0, total(DashboardPeriod.YEAR), 0.0)
        assertEquals(31.0, total(DashboardPeriod.ALL), 0.0)
    }

    @Test fun tiesOverlapAndRepeatedTagsCountOncePerTrade() {
        val rows = dashboardMistakeLosses(listOf(
            loss(today, -20.0, Mistake.CHASING, Mistake.EARLY_EXIT, Mistake.CHASING),
            loss(today, -20.0, Mistake.NO_STOP_LOSS),
        ))
        assertEquals(3, rows.size)
        assertEquals(setOf(Mistake.CHASING, Mistake.EARLY_EXIT, Mistake.NO_STOP_LOSS), rows.map { it.mistake }.toSet())
        assertTrue(rows.all { it.count == 1 && it.loss == 20.0 })
    }

    @Test fun openWinningFlatAndUntaggedTradesAreExcludedAndResultsAreLimited() {
        val rows = dashboardMistakeLosses(listOf(
            loss(today, -30.0, Mistake.CHASING),
            loss(today, -20.0, Mistake.EARLY_EXIT),
            loss(today, -10.0, Mistake.NO_STOP_LOSS),
            loss(today, -5.0, Mistake.TOO_MANY_TRADES),
            loss(today, 100.0, Mistake.CHASING),
            loss(today, 0.0, Mistake.CHASING),
            loss(today, -500.0),
            Trade(entryTime = at(today), brokerNetPnl = -1000.0, mistakes = listOf(Mistake.CHASING)),
        ))
        assertEquals(listOf(30.0, 20.0, 10.0), rows.map { it.loss })
        assertEquals(1, rows.first().count)
    }
}
