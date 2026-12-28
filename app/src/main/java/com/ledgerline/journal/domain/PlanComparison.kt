package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Trade
import java.util.Locale

const val PLAN_COMPARISON_MIN_TRADES = 5

/** Checklist membership matches the dashboard; the separate followedPlan flag is not used. */
enum class ChecklistStatus { FOLLOWED, BROKE, NO_CHECKLIST }

fun checklistStatus(trade: Trade): ChecklistStatus = when {
    trade.checklistRules.isEmpty() -> ChecklistStatus.NO_CHECKLIST
    trade.checklistRules.all { it in trade.checklistCompleted } -> ChecklistStatus.FOLLOWED
    else -> ChecklistStatus.BROKE
}

/** Only closed trades with at least one checklist rule are eligible. */
fun checklistCompletion(trades: List<Trade>): Pair<Int, Int> {
    val statuses = trades.filter { it.isClosed }.map(::checklistStatus)
    return statuses.count { it == ChecklistStatus.FOLLOWED } to statuses.count { it != ChecklistStatus.NO_CHECKLIST }
}

data class PlanGroup(
    val tradeCount: Int = 0,
    val winRate: Float = 0f,
    val avgR: Double? = null,
    val rCount: Int = 0,
    val avgPnl: Double? = null,
    val netPnl: Double = 0.0,
)

data class UncheckedRule(val rule: String, val count: Int)

data class PlanComparison(
    val followed: PlanGroup = PlanGroup(),
    val broke: PlanGroup = PlanGroup(),
    val noChecklist: Int = 0,
    val uncheckedRules: List<UncheckedRule> = emptyList(),
) {
    val hasEnoughData: Boolean get() = followed.tradeCount >= PLAN_COMPARISON_MIN_TRADES && broke.tradeCount >= PLAN_COMPARISON_MIN_TRADES
}

/**
 * Compares closed trades only. Each distinct rule is counted at most once per trade;
 * identical rule text across models is grouped together. Ties sort by rule text.
 */
fun comparePlanResults(trades: List<Trade>): PlanComparison {
    val closed = trades.filter { it.isClosed }.sortedBy { it.exitTime ?: it.entryTime }
    val followed = mutableListOf<Trade>()
    val broke = mutableListOf<Trade>()
    var noChecklist = 0
    for (trade in closed) when (checklistStatus(trade)) {
        ChecklistStatus.FOLLOWED -> followed += trade
        ChecklistStatus.BROKE -> broke += trade
        ChecklistStatus.NO_CHECKLIST -> noChecklist++
    }
    fun group(rows: List<Trade>): PlanGroup {
        val result = closedTradeResults(rows)
        return PlanGroup(result.count, result.winRate, result.avgR, result.rCount, result.avgPnl, result.netPnl)
    }
    val unchecked = broke.flatMap { trade ->
        trade.checklistRules.distinct().filter { it !in trade.checklistCompleted }
    }.groupingBy { it }.eachCount()
        .map { (rule, count) -> UncheckedRule(rule, count) }
        .sortedWith(compareByDescending<UncheckedRule> { it.count }.thenBy { it.rule.lowercase(Locale.ROOT) }.thenBy { it.rule })
        .take(3)
    return PlanComparison(group(followed), group(broke), noChecklist, unchecked)
}
