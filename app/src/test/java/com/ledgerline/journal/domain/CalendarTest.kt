package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Trade
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Covers the month aggregation behind the calendar screen. */
class CalendarTest {

    private val zone = ZoneId.of("UTC")

    private fun closed(date: LocalDate, pnl: Double) = Trade(
        id = "$date-$pnl",
        symbol = "BTCUSDT",
        quantity = 1.0,
        entryPrice = 100.0,
        exitPrice = 100.0 + pnl,
        entryTime = date.atTime(9, 0).atZone(zone).toInstant().toEpochMilli(),
        exitTime = date.atTime(16, 0).atZone(zone).toInstant().toEpochMilli(),
    )

    private val june = YearMonth.of(2026, 6)

    @Test
    fun sumsClosedTradesPerDayAndMonth() {
        val trades = listOf(
            closed(LocalDate.of(2026, 6, 2), 100.0),
            closed(LocalDate.of(2026, 6, 2), -40.0),
            closed(LocalDate.of(2026, 6, 5), 25.0),
            closed(LocalDate.of(2026, 5, 31), 999.0),
        )

        val month = monthResult(trades, june, zone)

        assertEquals(2, month.days.size)
        assertEquals(60.0, month.days.first().pnl, 0.00001)
        assertEquals(85.0, month.pnl, 0.00001)
        assertEquals(3, month.trades)
        assertEquals(2, month.wins)
        assertEquals(2, month.tradingDays)
        assertEquals(2f / 3f, month.winRate, 0.00001f)
    }

    @Test
    fun openTradesAreIgnored() {
        val open = Trade(
            id = "open",
            symbol = "BTCUSDT",
            quantity = 1.0,
            entryPrice = 100.0,
            entryTime = LocalDate.of(2026, 6, 3).atTime(9, 0).atZone(zone).toInstant().toEpochMilli(),
        )

        val month = monthResult(listOf(open), june, zone)

        assertEquals(0, month.trades)
        assertEquals(0.0, month.pnl, 0.0)
        assertEquals(true, month.isEmpty)
    }

    @Test
    fun daySheetKeepsOnlyThatMonthSortedNewestFirst() {
        val early = closed(LocalDate.of(2026, 6, 2), 10.0)
        val late = closed(LocalDate.of(2026, 6, 2), 30.0).copy(
            id = "late",
            exitTime = LocalDate.of(2026, 6, 2).atTime(18, 0).atZone(zone).toInstant().toEpochMilli(),
        )
        val other = closed(LocalDate.of(2026, 7, 1), 50.0)

        val days = tradesByDay(listOf(early, late, other), june, zone)

        assertEquals(setOf(LocalDate.of(2026, 6, 2)), days.keys)
        assertEquals(listOf("late", "2026-06-02-10.0"), days.getValue(LocalDate.of(2026, 6, 2)).map { it.id })
    }

    @Test
    fun emptyMonthStillReportsItsName() {
        val month = monthResult(emptyList(), june, zone)

        assertEquals(june, month.month)
        assertEquals(0f, month.winRate, 0.0f)
        assertEquals(0.0, month.avgDay, 0.0)
    }
}
