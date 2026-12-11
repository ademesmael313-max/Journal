package com.ledgerline.journal.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScreenshotMappingTest {
    @Test fun screenshotReferenceRoundTrips() {
        val trade = Trade(id = "1", screenshotUri = "content://example/image/1")
        assertEquals(trade.screenshotUri, tradeFromDocument(trade.id, trade.toDocument()).screenshotUri)
    }

    @Test fun oldTradesDoNotNeedScreenshot() {
        assertNull(tradeFromDocument("1", emptyMap()).screenshotUri)
    }
}
