package com.ledgerline.journal.ui.screens.calendar

import com.ledgerline.journal.data.model.Trade
import java.time.*
import org.junit.Assert.assertEquals
import org.junit.Test

class JournalCalendarTest {
    @Test fun groupsClosedTradesByLocalExitDateAndExcludesOpenAndMissingDates() {
        val exit = Instant.parse("2026-12-01T22:00:00Z").toEpochMilli()
        val trades = listOf(
            Trade(id = "closed", entryTime = exit - 86400000, exitTime = exit, exitPrice = 2.0),
            Trade(id = "open", entryTime = exit),
            Trade(id = "missing", entryTime = exit, exitPrice = 2.0),
        )
        val grouped = closedTradesByDay(trades, ZoneId.of("Africa/Addis_Ababa"))
        assertEquals(listOf("closed"), grouped[LocalDate.of(2026, 12, 2)]?.map { it.id })
        assertEquals(1, grouped.size)
    }
}
