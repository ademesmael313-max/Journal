package com.ledgerline.journal.ui.screens.home

import com.ledgerline.journal.data.model.Trade
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardPeriodTest {
    private val today = LocalDate.of(2026, 12, 4)
    private fun millis(date: LocalDate) = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test fun filtersByExitDateForClosedTradesAndEntryDateForOpenTrades() {
        val trades = listOf(
            Trade(id = "closed", entryTime = millis(today.minusMonths(1)), exitTime = millis(today)),
            Trade(id = "open", entryTime = millis(today)),
            Trade(id = "old", entryTime = millis(today.minusDays(8))),
            Trade(id = "future", entryTime = millis(today.plusDays(1))),
        )
        assertEquals(listOf("closed", "open"), filterDashboardTrades(trades, DashboardPeriod.WEEK, today).map { it.id })
        assertEquals(trades, filterDashboardTrades(trades, DashboardPeriod.ALL, today))
    }

    @Test fun monthAndYearUseCalendarBoundaries() {
        val trades = listOf(
            Trade(id = "month", entryTime = millis(today.withDayOfMonth(1))),
            Trade(id = "year", entryTime = millis(today.withDayOfYear(1))),
            Trade(id = "previous", entryTime = millis(today.minusYears(1))),
        )
        assertEquals(listOf("month"), filterDashboardTrades(trades, DashboardPeriod.MONTH, today).map { it.id })
        assertEquals(listOf("month", "year"), filterDashboardTrades(trades, DashboardPeriod.YEAR, today).map { it.id })
    }
}
