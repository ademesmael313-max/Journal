package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Mistake
import com.ledgerline.journal.data.model.Trade
import java.time.Instant
import java.time.ZoneId

data class HourPerformance(val hour: Int, val count: Int, val pnl: Double)
data class MistakeLoss(val mistake: Mistake, val count: Int, val loss: Double)

/** Peak-to-trough absolute loss in the realized equity curve, not floating drawdown. */
fun realizedMaxDrawdown(curve: List<EquityPoint>): Double {
    var peak = Double.NEGATIVE_INFINITY
    var worst = 0.0
    curve.forEach { point -> peak = maxOf(peak, point.equity); worst = maxOf(worst, peak - point.equity) }
    return worst
}

fun performanceByEntryHour(trades: List<Trade>, zone: ZoneId): List<HourPerformance> = trades
    .filter { !it.isOpen && it.entryTime > 0 }
    .groupBy { Instant.ofEpochMilli(it.entryTime).atZone(zone).hour }
    .map { (hour, rows) -> HourPerformance(hour, rows.size, rows.sumOf { it.pnl }) }
    .sortedBy { it.hour }

/** Losses only, by tag; one trade can be counted in multiple tags. Not a causal estimate. */
fun lossByMistake(trades: List<Trade>): List<MistakeLoss> = trades
    .filter { !it.isOpen && it.pnl < -0.005 }
    .flatMap { trade -> trade.mistakes.distinct().map { it to trade.pnl } }
    .groupBy({ it.first }, { it.second })
    .map { (mistake, results) -> MistakeLoss(mistake, results.size, -results.sum()) }
    .sortedByDescending { it.loss }
