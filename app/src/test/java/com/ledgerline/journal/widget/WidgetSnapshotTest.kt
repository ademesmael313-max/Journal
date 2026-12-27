package com.ledgerline.journal.widget

import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.domain.DailyRiskLevel
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class WidgetSnapshotTest {
    private val now = Instant.parse("2026-12-04T12:00:00Z")
    private val zone = ZoneId.of("Africa/Addis_Ababa")
    private val trades = listOf(Trade(exitPrice = 2.0, exitTime = now.toEpochMilli(), brokerNetPnl = -80.0))
    private fun snapshot(limit: Double = 100.0, hidden: Boolean = false, locked: Boolean = false) =
        makeWidgetSnapshot("user:1", trades, limit, "USD", hidden, locked, now, zone)

    @Test fun usesDailyRiskCalculation() {
        val result = snapshot()
        assertEquals(DailyRiskLevel.NEAR, result.level)
        assertEquals(-80.0, result.realized!!, 0.001)
        assertEquals(20.0, result.remaining!!, 0.001)
    }
    @Test fun privacyOmitsAmountsAndCurrency() {
        listOf(snapshot(hidden = true), snapshot(locked = true)).forEach {
            assertNull(it.realized); assertNull(it.remaining); assertNull(it.currency)
        }
    }
    @Test fun disabledLimitHasNoRemainingAmount() {
        assertEquals(DailyRiskLevel.DISABLED, snapshot(limit = 0.0).level)
        assertNull(snapshot(limit = 0.0).remaining)
    }
    @Test fun dateChangeTimeZoneChangeAndSignOutInvalidate() {
        val value = snapshot()
        assertNotNull(currentWidgetSnapshot(value, "user:1", now, zone))
        assertNull(currentWidgetSnapshot(value, null, now, zone))
        assertNull(currentWidgetSnapshot(value, "user:2", now, zone))
        assertNull(currentWidgetSnapshot(value, "user:1", now.plusSeconds(86400), zone))
        assertNull(currentWidgetSnapshot(value, "user:1", now, ZoneId.of("UTC")))
        assertNull(currentWidgetSnapshot(value, "user:1", now.minusSeconds(1), zone))
    }
}
