package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Outcome
import com.ledgerline.journal.data.model.Side
import com.ledgerline.journal.data.model.Trade
import kotlin.math.abs

/**
 * Everything the journal derives from the raw numbers a trader types in.
 * Pure functions — unit-tested in `app/src/test/.../TradeMathTest.kt`.
 */
object TradeMath {

    /** Signed price move per unit, respecting direction. */
    fun priceMove(side: Side, entry: Double, exit: Double): Double =
        if (side == Side.LONG) exit - entry else entry - exit

    /** P&L before fees. Open trades (no exit) are worth 0. */
    fun grossPnl(side: Side, entry: Double, exit: Double?, quantity: Double): Double {
        if (exit == null) return 0.0
        return priceMove(side, entry, exit) * quantity
    }

    /** P&L after fees. Open trades (no exit) are worth 0. */
    fun netPnl(side: Side, entry: Double, exit: Double?, quantity: Double, fees: Double): Double {
        if (exit == null) return 0.0
        return priceMove(side, entry, exit) * quantity - fees
    }

    /** Distance between entry and stop, per unit. */
    fun riskPerUnit(entry: Double, stop: Double?): Double? {
        if (stop == null || stop <= 0.0 || entry <= 0.0) return null
        val distance = abs(entry - stop)
        return if (distance <= 0.0) null else distance
    }

    /** Cash at risk for the whole position. */
    fun riskAmount(entry: Double, stop: Double?, quantity: Double): Double? {
        val perUnit = riskPerUnit(entry, stop) ?: return null
        if (quantity <= 0.0) return null
        return perUnit * quantity
    }

    /** Cash targeted for the whole position. */
    fun rewardAmount(entry: Double, target: Double?, quantity: Double): Double? {
        if (target == null || target <= 0.0 || quantity <= 0.0) return null
        val distance = abs(target - entry)
        return if (distance <= 0.0) null else distance * quantity
    }

    /** Realised R-multiple: net P&L divided by cash risked. */
    fun rMultiple(pnl: Double, risk: Double?): Double? =
        if (risk == null || risk <= 0.0) null else pnl / risk

    /** Planned reward:risk ratio from entry, stop and target. */
    fun plannedR(entry: Double, stop: Double?, target: Double?): Double? {
        val perUnit = riskPerUnit(entry, stop) ?: return null
        if (target == null || target <= 0.0) return null
        val reward = abs(target - entry)
        return if (reward <= 0.0) null else reward / perUnit
    }

    /** Position size that risks [riskPercent] of [accountSize] between entry and stop. */
    fun positionSize(accountSize: Double, riskPercent: Double, entry: Double, stop: Double?): Double? {
        if (accountSize <= 0.0 || riskPercent <= 0.0) return null
        val perUnit = riskPerUnit(entry, stop) ?: return null
        return (accountSize * riskPercent / 100.0) / perUnit
    }

    fun outcome(pnl: Double): Outcome = Outcome.of(pnl)
}

/* ------------------------- Trade extensions ------------------------- */

/** Net realised P&L (0 while the trade is open). */
val Trade.pnl: Double get() = if (isOpen) 0.0 else brokerNetPnl ?: TradeMath.netPnl(side, entryPrice, exitPrice, quantity, fees)

/** Gross P&L before fees. */
val Trade.gross: Double get() = TradeMath.grossPnl(side, entryPrice, exitPrice, quantity)

/** Cash risked, or null when there is no usable stop loss. */
val Trade.risk: Double? get() = if (brokerNetPnl != null) null else TradeMath.riskAmount(entryPrice, stopLoss, quantity)

/** Realised R-multiple, or null when risk cannot be determined. */
val Trade.r: Double? get() = TradeMath.rMultiple(pnl, risk)

/** Reward:risk that was planned at entry. */
val Trade.plannedR: Double? get() = TradeMath.plannedR(entryPrice, stopLoss, takeProfit)

val Trade.result: Outcome get() = Outcome.of(pnl)

val Trade.displaySymbol: String get() = symbol.trim().uppercase()

val Trade.isClosed: Boolean get() = !isOpen

/** Time in the trade, in milliseconds (null while open). */
val Trade.holdMillis: Long? get() {
    val exit = exitTime ?: return null
    return (exit - entryTime).coerceAtLeast(0L)
}

/** A one-line summary used in lists, e.g. "BTCUSDT · 15m · Breakout". */
fun Trade.summary(): String = buildString {
    append(displaySymbol)
    if (timeframe.isNotBlank()) append(" · ").append(timeframe)
    if (strategy.isNotBlank()) append(" · ").append(strategy)
}

/** Live risk numbers for the trade editor. */
data class RiskPlan(
    val riskPerUnit: Double?,
    val riskAmount: Double?,
    val rewardAmount: Double?,
    val plannedR: Double?,
    val realizedR: Double?,
    val pnl: Double,
    val suggestedQuantity: Double?,
) {
    companion object {
        fun of(
            side: Side,
            entry: Double,
            exit: Double?,
            stop: Double?,
            target: Double?,
            quantity: Double,
            fees: Double,
            accountSize: Double,
            riskPercent: Double,
        ): RiskPlan {
            val pnl = TradeMath.netPnl(side, entry, exit, quantity, fees)
            val risk = TradeMath.riskAmount(entry, stop, quantity)
            return RiskPlan(
                riskPerUnit = TradeMath.riskPerUnit(entry, stop),
                riskAmount = risk,
                rewardAmount = TradeMath.rewardAmount(entry, target, quantity),
                plannedR = TradeMath.plannedR(entry, stop, target),
                realizedR = TradeMath.rMultiple(pnl, risk),
                pnl = pnl,
                suggestedQuantity = TradeMath.positionSize(accountSize, riskPercent, entry, stop),
            )
        }
    }
}
