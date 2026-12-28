package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Trade
import org.junit.Assert.*
import org.junit.Test

class PlanComparisonTest {
    private val rules = listOf("Entry", "Risk")
    private fun trade(exit: Double? = 110.0, completed: List<String> = rules, stop: Double? = 90.0) = Trade(
        entryPrice = 100.0, exitPrice = exit, stopLoss = stop, quantity = 1.0,
        checklistRules = rules, checklistCompleted = completed,
    )

    @Test fun noChecklistAndOpenTradesAreExcludedAndBooleansIgnored() {
        val rows = listOf(
            trade().copy(followedPlan = false),
            trade(completed = listOf("Entry")).copy(followedPlan = true),
            trade().copy(checklistRules = emptyList(), checklistCompleted = listOf("Entry")),
            trade(exit = null),
            trade(exit = null, completed = emptyList()),
            Trade(),
        )
        val result = comparePlanResults(rows)
        assertEquals(1, result.followed.tradeCount)
        assertEquals(1, result.broke.tradeCount)
        assertEquals(1, result.noChecklist)
        assertEquals(1 to 2, checklistCompletion(rows))
        assertEquals(listOf(UncheckedRule("Risk", 1)), result.uncheckedRules)
    }

    @Test fun missingRCountsOnlyUsableStopsAndBrokerResults() {
        val rows = listOf(trade(), trade(stop = null), trade().copy(brokerNetPnl = 20.0))
        val result = comparePlanResults(rows).followed
        assertEquals(3, result.tradeCount)
        assertEquals(1, result.rCount)
        assertEquals(1.0, result.avgR!!, 0.00001)
        assertEquals(40.0, result.netPnl, 0.00001)
        assertEquals(40.0 / 3, result.avgPnl!!, 0.00001)
        val none = comparePlanResults(listOf(trade(stop = null))).followed
        assertEquals(0, none.rCount)
        assertNull(none.avgR)
    }

    @Test fun breakevenCountsInWinRateDenominator() {
        val group = comparePlanResults(listOf(trade(exit = 110.0), trade(exit = 100.0), trade(exit = 90.0))).followed
        assertEquals(3, group.tradeCount)
        assertEquals(1f / 3f, group.winRate, 0.00001f)
        val stats = computeStats(listOf(trade(exit = 110.0), trade(exit = 100.0), trade(exit = 90.0)), 0.0)
        assertEquals(stats.winRate, group.winRate, 0.00001f)
        assertEquals(stats.avgR!!, group.avgR!!, 0.00001)
        assertEquals(stats.netPnl, group.netPnl, 0.00001)
    }

    @Test fun smallGroupsRequireFiveInBoth() {
        val followed = List(5) { trade() }
        val broke = List(5) { trade(completed = emptyList()) }
        assertFalse(comparePlanResults(emptyList()).hasEnoughData)
        assertFalse(comparePlanResults(followed + broke.take(4)).hasEnoughData)
        assertFalse(comparePlanResults(followed.take(4) + broke).hasEnoughData)
        assertTrue(comparePlanResults(followed + broke).hasEnoughData)
    }

    @Test fun uncheckedRulesAreCountedPerTradeAndTiesAreStable() {
        val trades = listOf(
            trade(completed = emptyList()).copy(checklistRules = listOf("B", "A", "A", "C", "D")),
            trade(completed = listOf("C")).copy(checklistRules = listOf("B", "A", "C", "D")),
            trade(exit = null, completed = emptyList()).copy(checklistRules = listOf("C")),
        )
        assertEquals(listOf(UncheckedRule("A", 2), UncheckedRule("B", 2), UncheckedRule("D", 2)), comparePlanResults(trades).uncheckedRules)
    }
}
