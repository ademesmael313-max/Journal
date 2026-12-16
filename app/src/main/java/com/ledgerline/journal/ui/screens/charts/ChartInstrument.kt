package com.ledgerline.journal.ui.screens.charts

/** GER40 stays disabled until the provider's exact instrument and entitlement are verified. */
enum class ChartInstrument(val label: String, val source: String, val supported: Boolean = true) {
    GBPUSD("GBP/USD", "Twelve Data · forex"),
    BTCUSDT("BTC/USDT", "Twelve Data · Binance spot"),
    USDCAD("USD/CAD", "Twelve Data · forex"),
    GER40("GER40", "Provider instrument not configured", false),
}
enum class ChartInterval(val label: String) { M5("5m"), M15("15m"), H1("1h"), D1("1d") }
data class ChartPoint(val time: Long, val close: Double)
data class ChartSeries(val points: List<ChartPoint>, val source: String, val symbol: String, val fetchedAt: Long)
