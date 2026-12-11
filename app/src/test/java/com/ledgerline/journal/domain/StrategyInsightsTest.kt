package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Trade
import org.junit.Assert.*
import org.junit.Test

class StrategyInsightsTest {
    @Test fun groupsOnlyClosedTradesAndUsesReportedPnl() {
        val trades = listOf(
            Trade(id = "1", strategy = "Breakout", exitPrice = 2.0, brokerNetPnl = 100.0),
            Trade(id = "2", strategy = "Breakout", exitPrice = 2.0, brokerNetPnl = -40.0),
            Trade(id = "3", strategy = "Breakout"),
            Trade(id = "4", strategy = "", exitPrice = 2.0, brokerNetPnl = 10.0),
        )
        val bucket = computeStats(trades, 10000.0).byStrategy.single()
        assertEquals(2, bucket.trades)
        assertEquals(1, bucket.wins)
        assertEquals(1, bucket.losses)
        assertEquals(60.0, bucket.pnl, 0.0)
        assertEquals(30.0, bucket.avgPnl, 0.0)
    }
}
