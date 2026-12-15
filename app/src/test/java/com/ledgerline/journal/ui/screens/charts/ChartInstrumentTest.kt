package com.ledgerline.journal.ui.screens.charts

import org.junit.Assert.*
import org.junit.Test

class ChartInstrumentTest {
    @Test fun chartsUseOnlyTheFourFixedProviderSymbols() {
        assertEquals(listOf("OANDA:GBPUSD", "BINANCE:BTCUSDT", "OANDA:USDCAD", "PEPPERSTONE:GER40"), ChartInstrument.entries.map { it.symbol })
        ChartInstrument.entries.forEach { instrument ->
            val html = chartHtml(instrument)
            assertTrue(html.contains("\"symbol\":\"${instrument.symbol}\""))
            assertTrue(html.contains("https://s3.tradingview.com/"))
        }
    }
}
