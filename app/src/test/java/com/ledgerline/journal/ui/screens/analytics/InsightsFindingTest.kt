package com.ledgerline.journal.ui.screens.analytics

import com.ledgerline.journal.domain.Bucket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InsightsFindingTest {
    private fun bucket(label: String, trades: Int, average: Double, key: String = label) = Bucket(
        key = key, label = label, trades = trades, wins = 0, losses = trades,
        pnl = average * trades, winRate = 0f, avgR = null, totalR = 0.0, avgPnl = average,
    )

    @Test fun emptyDataHasNoFinding() {
        assertNull(selectFinding(emptyList()))
        assertNull(selectFinding(listOf("Day" to emptyList())))
    }

    @Test fun tooFewTradesAreExcludedIncludingInEarlierGroups() {
        assertNull(selectFinding(listOf("Day" to listOf(bucket("Mon", MIN_FINDING_TRADES - 1, 99.0)))))
        val selected = selectFinding(listOf("Day" to listOf(bucket("Mon", 4, 99.0)), "Symbol" to listOf(bucket("EURUSD", 5, 1.0))))
        assertEquals("Symbol", selected?.group)
        assertEquals("EURUSD", selected?.bucket?.label)
    }

    @Test fun tiesAreDeterministicAndGroupPriorityIsExplicit() {
        val tied = listOf(bucket("Zulu", 9, 10.0), bucket("alpha", 5, 10.0), bucket("Alpha", 6, 10.0, "A"))
        val finding = selectFinding(listOf("Day" to tied, "Symbol" to listOf(bucket("Other", 5, 100.0))))
        assertEquals("Day", finding?.group)
        assertEquals("A", finding?.bucket?.key)
        assertEquals(finding, selectFinding(listOf("Day" to tied.reversed())))
    }

    @Test fun allLossesSelectLeastNegativeAverage() {
        val finding = selectFinding(listOf("Strategy" to listOf(bucket("Larger loss", 8, -20.0), bucket("Smaller loss", 5, -2.0))))
        assertEquals("Smaller loss", finding?.bucket?.label)
        assertEquals(-2.0, finding!!.bucket.avgPnl, 0.0)
    }
}
