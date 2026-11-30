package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Side
import com.ledgerline.journal.data.model.Trade
import org.junit.Assert.*
import org.junit.Test

class TradeMathTest {
    @Test fun longAndShortIncludeFees() {
        assertEquals(18.0, TradeMath.netPnl(Side.LONG, 100.0, 110.0, 2.0, 2.0), 0.00001)
        assertEquals(18.0, TradeMath.netPnl(Side.SHORT, 110.0, 100.0, 2.0, 2.0), 0.00001)
    }
    @Test fun openTradesHaveNoRealizedPnl() {
        assertEquals(0.0, TradeMath.netPnl(Side.LONG, 100.0, null, 2.0, 2.0), 0.0)
    }
    @Test fun positionSizeAndRisk() {
        assertEquals(20.0, TradeMath.positionSize(10000.0, 1.0, 100.0, 95.0)!!, 0.00001)
        assertNull(TradeMath.positionSize(10000.0, 1.0, 100.0, 100.0))
        assertEquals(2.0, TradeMath.rMultiple(200.0, 100.0)!!, 0.00001)
    }
    @Test fun statisticsExcludeOpenTrades() {
        val trades = listOf(Trade(entryPrice = 100.0, exitPrice = 110.0, quantity = 1.0), Trade(entryPrice = 100.0, quantity = 1.0))
        val stats = computeStats(trades, 1000.0)
        assertEquals(1, stats.closedTrades)
        assertEquals(1, stats.openTrades)
        assertEquals(10.0, stats.netPnl, 0.00001)
        assertEquals(1f, stats.winRate, 0.00001f)
    }
}
