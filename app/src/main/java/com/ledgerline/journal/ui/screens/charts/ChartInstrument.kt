package com.ledgerline.journal.ui.screens.charts

/** Fixed provider symbols; not an assertion of live entitlement or broker prices. */
enum class ChartInstrument(val label: String, val symbol: String, val feed: String) {
    GBPUSD("GBP/USD", "OANDA:GBPUSD", "OANDA forex"),
    BTCUSDT("BTC/USDT", "BINANCE:BTCUSDT", "Binance spot"),
    USDCAD("USD/CAD", "OANDA:USDCAD", "OANDA forex"),
    GER40("GER40", "PEPPERSTONE:GER40", "Pepperstone Germany 40 CFD"),
}

internal fun chartHtml(instrument: ChartInstrument): String = """
<!doctype html><html><head><meta name="viewport" content="width=device-width, initial-scale=1" />
<style>html,body,.tradingview-widget-container,.tradingview-widget-container__widget{height:100%;width:100%;margin:0;background:#0e131b;color:#aab8cd;font:14px sans-serif} #failure{display:none;padding:20px;box-sizing:border-box}</style></head>
<body><div id="failure">Chart could not load. Check your connection or open it in TradingView.</div>
<div class="tradingview-widget-container"><div class="tradingview-widget-container__widget"></div>
<script type="text/javascript" src="https://s3.tradingview.com/external-embedding/embed-widget-advanced-chart.js" async onerror="document.getElementById('failure').style.display='block'">
{"autosize":true,"symbol":"${instrument.symbol}","interval":"60","timezone":"exchange","theme":"dark","style":"1","locale":"en","allow_symbol_change":false,"hide_side_toolbar":false,"support_host":"https://www.tradingview.com"}
</script></div></body></html>
""".trimIndent()
