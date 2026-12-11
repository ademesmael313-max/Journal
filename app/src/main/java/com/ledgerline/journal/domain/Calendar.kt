package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Outcome
import com.ledgerline.journal.data.model.Trade
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** One day of the calendar: what the day added up to. */
data class DayResult(
    val date: LocalDate,
    val pnl: Double,
    val trades: Int,
    val wins: Int,
)

/** Totals for one month, plus the days that have closed trades. */
data class MonthResult(
    val month: YearMonth,
    val days: List<DayResult>,
    val pnl: Double,
    val trades: Int,
    val wins: Int,
    val tradingDays: Int,
) {
    val winRate: Float get() = if (trades == 0) 0f else wins.toFloat() / trades
    val avgDay: Double get() = if (tradingDays == 0) 0.0 else pnl / tradingDays
    val isEmpty: Boolean get() = days.isEmpty()

    companion object {
        fun empty(month: YearMonth): MonthResult =
            MonthResult(month, emptyList(), 0.0, 0, 0, 0)
    }
}

/**
 * Groups closed trades by their local exit day and keeps the days inside [month].
 * Open trades are ignored, exactly like the rest of the stats.
 */
fun monthResult(
    trades: List<Trade>,
    month: YearMonth,
    zone: ZoneId = ZoneId.systemDefault(),
): MonthResult {
    val days = trades
        .filter { it.isClosed }
        .groupBy { Instant.ofEpochMilli(it.exitTime ?: it.entryTime).atZone(zone).toLocalDate() }
        .filterKeys { YearMonth.from(it) == month }
        .toSortedMap()
        .map { (date, list) ->
            DayResult(
                date = date,
                pnl = list.sumOf { it.pnl },
                trades = list.size,
                wins = list.count { it.result == Outcome.WIN },
            )
        }

    return MonthResult(
        month = month,
        days = days,
        pnl = days.sumOf { it.pnl },
        trades = days.sumOf { it.trades },
        wins = days.sumOf { it.wins },
        tradingDays = days.size,
    )
}

/** Closed trades of one month, grouped by their local exit day. Used by the day sheet. */
fun tradesByDay(
    trades: List<Trade>,
    month: YearMonth,
    zone: ZoneId = ZoneId.systemDefault(),
): Map<LocalDate, List<Trade>> =
    trades
        .filter { it.isClosed }
        .groupBy { Instant.ofEpochMilli(it.exitTime ?: it.entryTime).atZone(zone).toLocalDate() }
        .filterKeys { YearMonth.from(it) == month }
        .mapValues { (_, list) -> list.sortedByDescending { it.exitTime ?: it.entryTime } }
