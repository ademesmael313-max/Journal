package com.ledgerline.journal.ui.screens.trades

import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.TradeSession
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class TradeFilteringTest {
    private val trade = Trade(symbol = "eurusd", strategy = "Breakout", setup = "Reclaim", tags = listOf("Patient"), notes = "Wait for confirmation", timeframe = "1H")
    @Test fun queryMatchesExistingFieldsCaseInsensitively() {
        listOf("EURUSD", "break", "CLAIM", "tient", "CONFIRM", "1h", "  eur  ").forEach { assertTrue(it, matchesQuery(trade, it)) }
        assertFalse(matchesQuery(trade, "not present"))
        assertFalse(matchesQuery(trade, "1")) // timeframe is an exact match
        assertTrue(matchesQuery(trade, " "))
    }
    @Test fun combinesSearchResultSymbolStrategyAndSession() {
        val win = trade.copy(id = "win", exitPrice = 2.0, brokerNetPnl = 5.0, session = TradeSession.NEW_YORK)
        val wrongSession = win.copy(id = "other", session = TradeSession.LONDON)
        val loss = win.copy(id = "loss", brokerNetPnl = -5.0)
        val open = trade.copy(id = "open", session = TradeSession.NEW_YORK)
        val f = TradeFilters(query = "patient", result = ResultFilter.WINS, symbols = setOf("EURUSD"), strategies = setOf("Breakout"), sessions = setOf(TradeSession.NEW_YORK))
        assertEquals(listOf("win"), filterAndSortTrades(listOf(wrongSession, loss, open, win), f).map { it.id })
        assertEquals(4, f.activeCount)
        assertEquals(listOf("open"), filterAndSortTrades(listOf(win, open), TradeFilters(result = ResultFilter.OPEN)).map { it.id })
        assertEquals(listOf("win"), filterAndSortTrades(listOf(win.copy(followedPlan = false)), TradeFilters(result = ResultFilter.OFF_PLAN)).map { it.id })
    }
    @Test fun sortingKeepsGlobalPnlOrderAcrossDates() {
        val rows = listOf(
            trade.copy(id = "first", entryTime = 1, exitPrice = 1.0, brokerNetPnl = 10.0),
            trade.copy(id = "middle", entryTime = 2, exitPrice = 1.0, brokerNetPnl = -20.0),
            trade.copy(id = "last", entryTime = 3, exitPrice = 1.0, brokerNetPnl = 5.0),
        )
        fun ids(sort: SortOrder) = filterAndSortTrades(rows, TradeFilters(sort = sort)).map { it.id }
        assertEquals(listOf("last", "middle", "first"), ids(SortOrder.NEWEST))
        assertEquals(listOf("first", "middle", "last"), ids(SortOrder.OLDEST))
        assertEquals(listOf("first", "last", "middle"), ids(SortOrder.BEST))
        assertEquals(listOf("middle", "last", "first"), ids(SortOrder.WORST))
    }
    @Test fun groupsByActualLocalDateWithoutCollisionsAcrossYears() {
        val zone = ZoneId.of("Africa/Addis_Ababa")
        fun row(id: String, timestamp: String) = trade.copy(id = id, entryTime = Instant.parse(timestamp).toEpochMilli())
        val rows = listOf(row("new", "2026-12-04T00:00:00Z"), row("same-local-day", "2026-12-03T22:00:00Z"), row("old", "2025-12-04T00:00:00Z"))
        val groups = groupTradesByDate(rows, zone)
        assertEquals(listOf(LocalDate.of(2026, 12, 4), LocalDate.of(2025, 12, 4)), groups.map { it.date })
        assertEquals(listOf("new", "same-local-day"), groups.first().trades.map { it.id })
    }
}
