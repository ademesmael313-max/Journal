package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Trade
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Only these aggregate fields are sent to the review service. No notes, symbols, or IDs. */
data class WeeklyReviewSummary(
    val start: String, val end: String, val currency: String, val closed: Int,
    val wins: Int, val losses: Int, val flat: Int, val net: Double, val planFollowed: Int,
) {
    fun payload(): Map<String, Any> = mapOf("start" to start, "end" to end, "currency" to currency,
        "closed" to closed, "wins" to wins, "losses" to losses, "flat" to flat,
        "net" to net, "planFollowed" to planFollowed)
}

fun weeklyReviewSummary(trades: List<Trade>, currency: String, today: LocalDate, zone: ZoneId): WeeklyReviewSummary {
    val start = today.minusDays(6)
    val rows = trades.filter { trade ->
        val exit = trade.exitTime
        !trade.isOpen && exit != null && Instant.ofEpochMilli(exit).atZone(zone).toLocalDate().let { !it.isBefore(start) && !it.isAfter(today) }
    }
    val wins = rows.count { it.pnl > 0.005 }
    val losses = rows.count { it.pnl < -0.005 }
    return WeeklyReviewSummary(start.toString(), today.toString(), currency, rows.size, wins, losses, rows.size - wins - losses,
        java.math.BigDecimal.valueOf(rows.sumOf { it.pnl }).setScale(2, java.math.RoundingMode.HALF_UP).toDouble(), rows.count { it.followedPlan })
}
