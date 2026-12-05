package com.ledgerline.journal.ui.screens.trades

import com.ledgerline.journal.data.model.Trade
import org.junit.Assert.assertEquals
import org.junit.Test

/** Covers the filtering the journal view model applies to its trade list. */
class TradeFiltersTest {

    private val trades = listOf(
        closed("btc-win", "BTCUSDT", "Breakout", entry = 100.0, exit = 110.0),
        closed("btc-loss", "BTCUSDT", "Pullback", entry = 100.0, exit = 95.0),
        closed("eth-win", "ETHUSDT", "Pullback", entry = 100.0, exit = 104.0),
        open("eth-open", "ETHUSDT", "Breakout"),
        closed("sol-off-plan", "SOLUSDT", "Breakout", entry = 100.0, exit = 101.0, followedPlan = false),
    )

    @Test
    fun symbolFilterNarrowsToOneOrMoreSymbols() {
        assertEquals(
            listOf("btc-win", "btc-loss"),
            ids(TradeFilters(symbols = setOf("BTCUSDT"))),
        )
        assertEquals(
            listOf("btc-win", "btc-loss", "eth-win", "eth-open"),
            ids(TradeFilters(symbols = setOf("BTCUSDT", "ETHUSDT"))),
        )
    }

    @Test
    fun strategyFilterNarrowsToSelectedStrategies() {
        assertEquals(
            listOf("btc-loss", "eth-win"),
            ids(TradeFilters(strategies = setOf("Pullback"))),
        )
    }

    @Test
    fun outcomeFilterSplitsWinsLossesAndOpenTrades() {
        assertEquals(listOf("btc-win", "eth-win", "sol-off-plan"), ids(TradeFilters(result = ResultFilter.WINS)))
        assertEquals(listOf("btc-loss"), ids(TradeFilters(result = ResultFilter.LOSSES)))
        assertEquals(listOf("eth-open"), ids(TradeFilters(result = ResultFilter.OPEN)))
        assertEquals(listOf("sol-off-plan"), ids(TradeFilters(result = ResultFilter.OFF_PLAN)))
    }

    @Test
    fun filtersCombineWithAnd() {
        val filters = TradeFilters(
            symbols = setOf("BTCUSDT", "ETHUSDT"),
            strategies = setOf("Pullback"),
            result = ResultFilter.LOSSES,
        )
        assertEquals(listOf("btc-loss"), ids(filters))
    }

    @Test
    fun emptyFiltersKeepEveryTrade() {
        assertEquals(trades.map { it.id }, ids(TradeFilters()))
    }

    private fun ids(filters: TradeFilters): List<String> =
        filterTrades(trades, filters).map { it.id }

    private fun closed(
        id: String,
        symbol: String,
        strategy: String,
        entry: Double,
        exit: Double,
        followedPlan: Boolean = true,
    ) = Trade(
        id = id,
        symbol = symbol,
        quantity = 1.0,
        entryPrice = entry,
        exitPrice = exit,
        strategy = strategy,
        followedPlan = followedPlan,
    )

    private fun open(id: String, symbol: String, strategy: String) = Trade(
        id = id,
        symbol = symbol,
        quantity = 1.0,
        entryPrice = 100.0,
        strategy = strategy,
    )
}
