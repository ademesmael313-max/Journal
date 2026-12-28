package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Trade
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class LossBreakTest {
    private val zone = ZoneId.of("Africa/Addis_Ababa")
    private val now = Instant.parse("2026-12-04T09:10:00Z")
    private val settings = LossBreakSettings(enabled = true)
    private fun trade(id: String, exit: Instant, net: Double, entry: Instant = exit.minusSeconds(3600)) = Trade(
        id = id, entryPrice = 100.0, exitPrice = 101.0, quantity = 1.0,
        entryTime = entry.toEpochMilli(), exitTime = exit.toEpochMilli(), brokerNetPnl = net,
    )
    private fun result(rows: List<Trade>, at: Instant = now, dismissed: Set<String> = emptySet(), config: LossBreakSettings = settings) =
        calculateLossBreak(rows, config, dismissed, at, zone)

    @Test fun defaultsOffAndTwoLossesStartFifteenMinutesFromLatestExit() {
        val rows = listOf(trade("one", now.minusSeconds(300), -10.0), trade("two", now.minusSeconds(120), -5.0))
        assertNull(result(rows, config = LossBreakSettings()))
        val pause = result(rows)!!
        assertEquals("two", pause.lastTradeId)
        assertEquals(now.plusSeconds(13 * 60), pause.endsAt)
        assertEquals(13L, breakMinutesRemaining(pause))
        assertNull(result(rows, config = settings.copy(lossCount = 3)))
        assertNotNull(result(rows, config = settings.copy(lossCount = 1, minutes = 5)))
    }

    @Test fun winOrBreakevenBetweenLossesResetsSequence() {
        val first = trade("first", now.minusSeconds(240), -10.0)
        val last = trade("last", now.minusSeconds(30), -5.0)
        assertNull(result(listOf(first, trade("win", now.minusSeconds(120), 5.0), last)))
        assertNull(result(listOf(first, trade("flat", now.minusSeconds(120), 0.0), last)))
        assertNull(result(listOf(first, trade("rounded-flat", now.minusSeconds(120), -0.005), last)))
    }

    @Test fun localMidnightAndFutureExitsFollowDailyRiskDate() {
        val midnight = Instant.parse("2026-12-03T21:00:00Z") // midnight in Addis Ababa
        val at = midnight.plusSeconds(60)
        val yesterday = trade("yesterday", midnight.minusSeconds(60), -3.0)
        val today = trade("today", midnight.plusSeconds(30), -4.0)
        assertNull(result(listOf(yesterday, today), at))
        assertNotNull(result(listOf(trade("today2", midnight.plusSeconds(1), -2.0), today), at))
        assertNull(result(listOf(today, trade("future", at.plusSeconds(2), -7.0)), at))
        assertNull(result(listOf(today, trade("open", midnight.plusSeconds(2), -7.0).copy(exitPrice = null)), at))
    }

    @Test fun ordersByExitTimeNotEntryTime() {
        val first = trade("first", now.minusSeconds(300), -2.0, entry = now.minusSeconds(5))
        val win = trade("win", now.minusSeconds(200), 2.0, entry = now.minusSeconds(10000))
        val last = trade("last", now.minusSeconds(100), -3.0, entry = now.minusSeconds(20000))
        assertNull(result(listOf(last, first, win)))
        val active = result(listOf(last, first))!!
        assertEquals("last", active.lastTradeId)
    }

    @Test fun expiryAndOldBackfillsDoNotRestartBreak() {
        val a = trade("a", now.minusSeconds(1800), -1.0)
        val b = trade("b", now.minusSeconds(900), -1.0)
        assertNull(result(listOf(a, b)))
        val recent = b.copy(exitTime = now.minusSeconds(899).toEpochMilli())
        assertNotNull(result(listOf(a, recent)))
        assertEquals(1L, breakMinutesRemaining(result(listOf(a, recent))!!))
    }

    @Test fun editsAndDeletesRecalculateAndDismissalNeedsNewlyClosedTrade() {
        val a = trade("a", now.minusSeconds(300), -3.0)
        val b = trade("b", now.minusSeconds(200), -4.0)
        val c = trade("c", now.minusSeconds(100), -5.0)
        assertNull(result(listOf(a, b.copy(brokerNetPnl = 10.0))))
        assertNull(result(listOf(a)))
        assertEquals("b", result(listOf(a, b, c).filterNot { it.id == "c" })!!.lastTradeId)
        val dismissed = closedTradeIdsOnDate(listOf(a, b, c), now, zone)
        assertNull(result(listOf(a, b, c), dismissed = dismissed))
        assertNull(result(listOf(a, b, c.copy(exitTime = now.minusSeconds(20).toEpochMilli())), dismissed = dismissed))
        assertNull(result(listOf(a, b), dismissed = dismissed))
        val newLoss = trade("new", now.minusSeconds(10), -1.0)
        assertEquals("new", result(listOf(a, b, c, newLoss), dismissed = dismissed)!!.lastTradeId)
    }

    @Test fun userConfiguredThresholdAndNetFeesAreRespected() {
        val first = trade("a", now.minusSeconds(50), -1.0)
        val second = trade("b", now.minusSeconds(30), -1.0)
        val third = trade("c", now.minusSeconds(10), -1.0)
        assertNull(result(listOf(first, second), config = settings.copy(lossCount = 3)))
        assertNotNull(result(listOf(first, second, third), config = settings.copy(lossCount = 3)))
        val feesTurnLoss = third.copy(brokerNetPnl = null, entryPrice = 100.0, exitPrice = 101.0, quantity = 1.0, fees = 2.0)
        assertNotNull(result(listOf(second, feesTurnLoss)))
    }
}
