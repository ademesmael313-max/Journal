package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Mistake
import com.ledgerline.journal.data.model.Outcome
import com.ledgerline.journal.data.model.Trade
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

data class EquityPoint(val time: Long, val equity: Double)
data class DailyPoint(val day: LocalDate, val pnl: Double, val trades: Int, val wins: Int)
data class MonthlyPoint(val year: Int, val month: Int, val pnl: Double, val trades: Int, val wins: Int)

/** Aggregated performance for one grouping (symbol, session, strategy…). */
data class Bucket(
    val key: String,
    val label: String,
    val trades: Int,
    val wins: Int,
    val losses: Int,
    val pnl: Double,
    val winRate: Float,
    val avgR: Double?,
    val totalR: Double,
    val avgPnl: Double,
)

data class JournalStats(
    val allTrades: Int = 0,
    val closedTrades: Int = 0,
    val openTrades: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val breakeven: Int = 0,
    val winRate: Float = 0f,
    val netPnl: Double = 0.0,
    val grossProfit: Double = 0.0,
    val grossLoss: Double = 0.0,
    val profitFactor: Double? = null,
    val avgWin: Double = 0.0,
    val avgLoss: Double = 0.0,
    /** Average result of one trade: (win rate × avg win) − (loss rate × avg loss). */
    val expectancy: Double = 0.0,
    /** Largest peak-to-trough fall of the equity curve, as a positive amount. */
    val maxDrawdown: Double = 0.0,
    /** The same fall as a percentage of the peak it fell from. */
    val maxDrawdownPercent: Double = 0.0,
    val bestTrade: Trade? = null,
    val worstTrade: Trade? = null,
    val totalFees: Double = 0.0,
    val avgR: Double? = null,
    val avgWinR: Double? = null,
    val avgLossR: Double? = null,
    val totalR: Double = 0.0,
    val currentStreak: Int = 0,
    val maxWinStreak: Int = 0,
    val maxLossStreak: Int = 0,
    val disciplineRate: Float = 0f,
    val avgHoldMillis: Long? = null,
    val todayPnl: Double = 0.0,
    val weekPnl: Double = 0.0,
    val monthPnl: Double = 0.0,
    val equityStart: Double = 0.0,
    val equityCurve: List<EquityPoint> = emptyList(),
    val daily: List<DailyPoint> = emptyList(),
    val monthly: List<MonthlyPoint> = emptyList(),
    val bySymbol: List<Bucket> = emptyList(),
    val bySession: List<Bucket> = emptyList(),
    val byStrategy: List<Bucket> = emptyList(),
    val bySetup: List<Bucket> = emptyList(),
    val byTimeframe: List<Bucket> = emptyList(),
    val byEmotion: List<Bucket> = emptyList(),
    val byWeekday: List<Bucket> = emptyList(),
    /** Money per tagged mistake, worst first. A trade with two tags counts in both. */
    val byMistake: List<Bucket> = emptyList(),
) {
    val isEmpty: Boolean get() = closedTrades == 0 && openTrades == 0

    /** Percentage change of the account since [equityStart]. */
    val returnPercent: Double
        get() = if (equityStart > 0.0) netPnl / equityStart * 100.0 else 0.0

    val currentEquity: Double get() = equityStart + netPnl

    /** Positive while on a winning streak, negative while losing. */
    val streakLabel: String
        get() = when {
            currentStreak > 1 -> "$currentStreak wins in a row"
            currentStreak == 1 -> "1 win in a row"
            currentStreak < -1 -> "${-currentStreak} losses in a row"
            currentStreak == -1 -> "1 loss in a row"
            else -> "No streak yet"
        }
}

/** Shared aggregate formulas for closed trades, including flat trades in the win-rate denominator. */
internal data class ClosedTradeResults(
    val count: Int,
    val wins: Int,
    val winRate: Float,
    val netPnl: Double,
    val avgPnl: Double?,
    val avgR: Double?,
    val rCount: Int,
    val totalR: Double,
)

/** The caller supplies closed trades in the desired order. */
internal fun closedTradeResults(closed: List<Trade>): ClosedTradeResults {
    val wins = closed.count { it.result == Outcome.WIN }
    val net = closed.sumOf { it.pnl }
    val rs = closed.mapNotNull { it.r }
    return ClosedTradeResults(
        count = closed.size,
        wins = wins,
        winRate = if (closed.isEmpty()) 0f else wins.toFloat() / closed.size,
        netPnl = net,
        avgPnl = if (closed.isEmpty()) null else net / closed.size,
        avgR = rs.takeIf { it.isNotEmpty() }?.average(),
        rCount = rs.size,
        totalR = rs.sum(),
    )
}

/**
 * Derives every number the dashboard, analytics and list screens show.
 * Pure and synchronous — cheap enough to run on every Firestore snapshot.
 */
fun computeStats(
    trades: List<Trade>,
    startingBalance: Double,
    zone: ZoneId = ZoneId.systemDefault(),
    today: LocalDate = LocalDate.now(zone),
): JournalStats {
    val closed = trades.filter { it.isClosed }.sortedBy { it.exitTime ?: it.entryTime }
    val open = trades.filter { it.isOpen }

    val results = closedTradeResults(closed)
    val wins = results.wins
    val losses = closed.count { it.result == Outcome.LOSS }
    val breakeven = closed.size - wins - losses

    val winTrades = closed.filter { it.result == Outcome.WIN }
    val lossTrades = closed.filter { it.result == Outcome.LOSS }

    val grossProfit = winTrades.sumOf { it.pnl }
    val grossLoss = -lossTrades.sumOf { it.pnl }
    val netPnl = results.netPnl
    val totalFees = closed.sumOf { it.fees }

    val profitFactor = when {
        grossLoss <= 0.0 -> if (grossProfit > 0.0) Double.POSITIVE_INFINITY else null
        else -> grossProfit / grossLoss
    }

    val winRs = winTrades.mapNotNull { it.r }
    val lossRs = lossTrades.mapNotNull { it.r }

    // Streaks, walking chronologically. Breakeven trades do not break a streak.
    var current = 0
    var maxWin = 0
    var maxLoss = 0
    for (t in closed) {
        when (t.result) {
            Outcome.WIN -> current = if (current > 0) current + 1 else 1
            Outcome.LOSS -> current = if (current < 0) current - 1 else -1
            Outcome.BREAKEVEN -> Unit
        }
        if (current > maxWin) maxWin = current
        if (-current > maxLoss) maxLoss = -current
    }

    // Equity curve, anchored on the starting balance.
    val curve = ArrayList<EquityPoint>(closed.size + 1)
    if (closed.isNotEmpty()) {
        var equity = startingBalance
        curve += EquityPoint(closed.first().entryTime, equity)
        for (t in closed) {
            equity += t.pnl
            curve += EquityPoint(t.exitTime ?: t.entryTime, equity)
        }
    }

    fun localDate(t: Trade): LocalDate =
        Instant.ofEpochMilli(t.exitTime ?: t.entryTime).atZone(zone).toLocalDate()

    val daily = (13 downTo 0).map { back ->
        val day = today.minusDays(back.toLong())
        val list = closed.filter { localDate(it) == day }
        DailyPoint(day, list.sumOf { it.pnl }, list.size, list.count { it.result == Outcome.WIN })
    }

    val thisMonth = YearMonth.from(today)
    val monthly = (5 downTo 0).map { back ->
        val ym = thisMonth.minusMonths(back.toLong())
        val list = closed.filter { YearMonth.from(localDate(it)) == ym }
        MonthlyPoint(ym.year, ym.monthValue, list.sumOf { it.pnl }, list.size, list.count { it.result == Outcome.WIN })
    }

    val holds = closed.mapNotNull { it.holdMillis }

    val expectancy = if (closed.isEmpty()) 0.0 else {
        val rate = wins.toDouble() / closed.size
        val avgW = if (winTrades.isEmpty()) 0.0 else grossProfit / winTrades.size
        val avgL = if (lossTrades.isEmpty()) 0.0 else grossLoss / lossTrades.size
        rate * avgW - (1.0 - rate) * avgL
    }

    // Largest fall from a running peak of the equity curve.
    var peak = Double.NEGATIVE_INFINITY
    var maxDrawdown = 0.0
    var maxDrawdownPercent = 0.0
    for (point in curve) {
        if (point.equity > peak) peak = point.equity
        val fall = peak - point.equity
        if (fall > maxDrawdown) {
            maxDrawdown = fall
            maxDrawdownPercent = if (peak > 0.0) fall / peak * 100.0 else 0.0
        }
    }

    return JournalStats(
        allTrades = trades.size,
        closedTrades = closed.size,
        openTrades = open.size,
        wins = wins,
        losses = losses,
        breakeven = breakeven,
        winRate = results.winRate,
        netPnl = netPnl,
        grossProfit = grossProfit,
        grossLoss = grossLoss,
        profitFactor = profitFactor,
        avgWin = if (winTrades.isEmpty()) 0.0 else grossProfit / winTrades.size,
        avgLoss = if (lossTrades.isEmpty()) 0.0 else grossLoss / lossTrades.size,
        expectancy = expectancy,
        maxDrawdown = maxDrawdown,
        maxDrawdownPercent = maxDrawdownPercent,
        bestTrade = closed.maxByOrNull { it.pnl },
        worstTrade = closed.minByOrNull { it.pnl },
        totalFees = totalFees,
        avgR = results.avgR,
        avgWinR = winRs.takeIf { it.isNotEmpty() }?.average(),
        avgLossR = lossRs.takeIf { it.isNotEmpty() }?.average(),
        totalR = results.totalR,
        currentStreak = current,
        maxWinStreak = maxWin,
        maxLossStreak = maxLoss,
        disciplineRate = if (closed.isEmpty()) 0f else closed.count { it.followedPlan }.toFloat() / closed.size,
        avgHoldMillis = holds.takeIf { it.isNotEmpty() }?.average()?.toLong(),
        todayPnl = daily.lastOrNull()?.pnl ?: 0.0,
        weekPnl = daily.takeLast(7).sumOf { it.pnl },
        monthPnl = monthly.lastOrNull()?.pnl ?: 0.0,
        equityStart = startingBalance,
        equityCurve = curve,
        daily = daily,
        monthly = monthly,
        bySymbol = buckets(closed) { it.displaySymbol },
        bySession = buckets(closed) { it.session.label },
        byStrategy = buckets(closed) { it.strategy },
        bySetup = buckets(closed) { it.setup },
        byTimeframe = buckets(closed) { it.timeframe },
        byEmotion = buckets(closed) { it.emotion?.label },
        byWeekday = buckets(closed) {
            localDate(it).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        },
        byMistake = mistakeBuckets(closed),
    )
}

private fun buckets(trades: List<Trade>, key: (Trade) -> String?): List<Bucket> =
    trades
        .mapNotNull { t -> key(t)?.takeIf { it.isNotBlank() }?.let { it to t } }
        .groupBy({ it.first }, { it.second })
        .map { (k, list) ->
            val wins = list.count { it.result == Outcome.WIN }
            val losses = list.count { it.result == Outcome.LOSS }
            val pnl = list.sumOf { it.pnl }
            val rs = list.mapNotNull { it.r }
            Bucket(
                key = k,
                label = k,
                trades = list.size,
                wins = wins,
                losses = losses,
                pnl = pnl,
                winRate = if (list.isEmpty()) 0f else wins.toFloat() / list.size,
                avgR = rs.takeIf { it.isNotEmpty() }?.average(),
                totalR = rs.sum(),
                avgPnl = if (list.isEmpty()) 0.0 else pnl / list.size,
            )
        }
        .sortedByDescending { it.pnl }

/** Total result per tagged mistake, biggest cost first. */
private fun mistakeBuckets(trades: List<Trade>): List<Bucket> =
    Mistake.all.mapNotNull { mistake ->
        val list = trades.filter { mistake in it.mistakes }
        if (list.isEmpty()) null else {
            val wins = list.count { it.result == Outcome.WIN }
            val losses = list.count { it.result == Outcome.LOSS }
            val pnl = list.sumOf { it.pnl }
            val rs = list.mapNotNull { it.r }
            Bucket(
                key = mistake.name,
                label = mistake.short,
                trades = list.size,
                wins = wins,
                losses = losses,
                pnl = pnl,
                winRate = wins.toFloat() / list.size,
                avgR = rs.takeIf { it.isNotEmpty() }?.average(),
                totalR = rs.sum(),
                avgPnl = pnl / list.size,
            )
        }
    }.sortedBy { it.pnl }
