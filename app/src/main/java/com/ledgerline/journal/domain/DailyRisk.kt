package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Trade
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class DailyRiskLevel { DISABLED, NORMAL, NEAR, REACHED }
data class DailyRisk(val realizedNet: Double, val loss: Double, val limit: Double, val level: DailyRiskLevel)

/** Uses net closed P&L by exit date, not floating exposure or a prop-firm drawdown rule. */
fun calculateDailyRisk(trades: List<Trade>, limit: Double, date: LocalDate, zone: ZoneId): DailyRisk {
    val net = trades.filter { !it.isOpen && it.exitTime != null && Instant.ofEpochMilli(it.exitTime).atZone(zone).toLocalDate() == date }.sumOf { it.pnl }
    val loss = (-net).coerceAtLeast(0.0)
    val level = when {
        !limit.isFinite() || limit <= 0 -> DailyRiskLevel.DISABLED
        loss >= limit -> DailyRiskLevel.REACHED
        loss >= limit * 0.8 -> DailyRiskLevel.NEAR
        else -> DailyRiskLevel.NORMAL
    }
    return DailyRisk(net, loss, limit, level)
}
