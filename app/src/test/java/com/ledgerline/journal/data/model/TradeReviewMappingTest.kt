package com.ledgerline.journal.data.model

import org.junit.Assert.*
import org.junit.Test

class TradeReviewMappingTest {
    @Test fun reviewFieldsRoundTrip() {
        val trade = Trade(id = "x", marketCondition = MarketCondition.CHOPPY, emotion = Emotion.FOMO, emotionAfter = Emotion.CALM, focusLevel = 7, sleepHours = 6.5, wentWell = "Waited", wentWrong = "Exited early")
        val restored = tradeFromDocument(trade.id, trade.toDocument())
        assertEquals(trade, restored)
    }
    @Test fun olderTradesKeepUnknownContextEmpty() {
        val trade = tradeFromDocument("old", emptyMap())
        assertNull(trade.marketCondition)
        assertNull(trade.focusLevel)
        assertNull(trade.sleepHours)
        assertEquals("", trade.wentWell)
    }
}
