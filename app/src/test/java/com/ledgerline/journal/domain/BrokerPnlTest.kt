package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.tradeFromDocument
import com.ledgerline.journal.data.model.toDocument
import org.junit.Assert.*
import org.junit.Test

class BrokerPnlTest {
    @Test fun reportedResultSurvivesStorageAndDoesNotInventRisk() {
        val trade = Trade(id = "1", quantity = 0.1, entryPrice = 1.0, exitPrice = 1.2, brokerNetPnl = 150.0)
        val restored = tradeFromDocument(trade.id, trade.toDocument())
        assertEquals(150.0, restored.pnl, 0.0)
        assertNull(restored.risk)
        assertNull(restored.r)
    }
    @Test fun openTradesNeverReportRealizedProfit() {
        assertEquals(0.0, Trade(brokerNetPnl = 100.0).pnl, 0.0)
    }
}
