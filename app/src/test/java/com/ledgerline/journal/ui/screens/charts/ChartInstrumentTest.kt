package com.ledgerline.journal.ui.screens.charts

import org.junit.Assert.*
import org.junit.Test

class ChartInstrumentTest {
    @Test fun unverifiedGer40IsExplicitlyUnavailable() {
        assertFalse(ChartInstrument.GER40.supported)
        assertTrue(ChartInstrument.GBPUSD.supported)
        assertTrue(ChartInstrument.BTCUSDT.supported)
        assertTrue(ChartInstrument.USDCAD.supported)
    }
}
