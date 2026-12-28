package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Trade
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class DisciplineStreakTest {
    private val zone = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 12, 4)
    private val rules = listOf("Setup", "Risk")
    private fun trade(date: LocalDate, completed: List<String> = rules, id: String = date.toString()) = Trade(
        id = id, entryTime = date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli(),
        checklistRules = rules, checklistCompleted = completed,
    )
    private fun calculate(trades: List<Trade>) = calculateDisciplineStreak(trades, today, zone)

    @Test fun emptyHistoryAndNoChecklistHistory() {
        val empty = calculate(emptyList())
        assertEquals(0, empty.current)
        assertEquals(0, empty.best)
        assertTrue(empty.recentDays.isEmpty())
        assertFalse(empty.hasChecklistHistory)
        val missing = calculate(listOf(trade(today).copy(checklistRules = emptyList())))
        assertFalse(missing.hasChecklistHistory)
        assertEquals(0, missing.current)
        assertEquals(1, missing.recentDays.single().missingChecklistCount)
    }

    @Test fun gapsDoNotBreakOrAddAndBestUsesAllHistory() {
        val days = listOf(today.minusDays(50), today.minusDays(30), today.minusDays(15), today.minusDays(8), today.minusDays(1))
        val rows = days.map { trade(it) }.toMutableList()
        rows[3] = trade(days[3], emptyList())
        val result = calculate(rows.reversed())
        assertEquals(1, result.current)
        assertEquals(3, result.best)
        assertEquals(days.reversed(), result.recentDays.map { it.date })
        assertEquals(2, calculate(listOf(trade(today.minusDays(100)), trade(today.minusDays(1)))).current)
    }

    @Test fun todayCountsImmediatelyAndMixedDayOrMissingChecklistBreaks() {
        val yesterday = trade(today.minusDays(1))
        val first = trade(today, id = "first") // open trade
        assertEquals(2, calculate(listOf(yesterday, first)).current)
        val incomplete = trade(today, listOf("Setup"), "second")
        val mixed = calculate(listOf(yesterday, first, incomplete))
        assertEquals(0, mixed.current)
        assertEquals(1, mixed.best)
        assertEquals(1, mixed.recentDays.first().incompleteChecklistCount)
        val noRules = first.copy(id = "third", checklistRules = emptyList(), checklistCompleted = rules)
        assertEquals(0, calculate(listOf(yesterday, first, noRules)).current)
        assertEquals(1, calculate(listOf(yesterday, first, noRules)).recentDays.first().missingChecklistCount)
    }

    @Test fun editsAndDeletesRecalculateHistory() {
        val older = trade(today.minusDays(2))
        val bad = trade(today.minusDays(1), emptyList())
        val last = trade(today)
        assertEquals(1, calculate(listOf(older, bad, last)).current)
        assertEquals(3, calculate(listOf(older, bad.copy(checklistCompleted = rules), last)).current)
        assertEquals(2, calculate(listOf(older, last)).current)
        assertEquals(0, calculate(listOf(older, bad)).current)
        val sameDayMissing = trade(today, id = "missing").copy(checklistRules = emptyList())
        assertEquals(0, calculate(listOf(last, sameDayMissing)).current)
        assertEquals(1, calculate(listOf(last)).current)
    }

    @Test fun entryDateAndDeviceZoneNotExitDateDetermineDay() {
        val nearMidnight = trade(today).copy(entryTime = Instant.parse("2026-12-03T22:30:00Z").toEpochMilli(), exitPrice = 1.0, exitTime = Instant.parse("2026-12-05T10:00:00Z").toEpochMilli())
        val utc = calculateDisciplineStreak(listOf(nearMidnight), today, zone)
        val addis = calculateDisciplineStreak(listOf(nearMidnight), today, ZoneId.of("Africa/Addis_Ababa"))
        assertEquals(today.minusDays(1), utc.recentDays.single().date)
        assertEquals(today, addis.recentDays.single().date)
        assertEquals(1, addis.current)
        assertEquals(0, calculateDisciplineStreak(listOf(nearMidnight), today.minusDays(1), ZoneId.of("Africa/Addis_Ababa")).current)
    }

    @Test fun onlyLatestFourteenTradingDaysShownAndPnlAndFlagIgnored() {
        val rows = (0..19).map { trade(today.minusDays(it.toLong())).copy(exitPrice = 1.0, brokerNetPnl = if (it % 2 == 0) -100.0 else 100.0, followedPlan = false) }
        val result = calculate(rows)
        assertEquals(20, result.current)
        assertEquals(20, result.best)
        assertTrue(result.hasChecklistHistory)
        assertEquals(14, result.recentDays.size)
        assertEquals(today, result.recentDays.first().date)
        assertEquals(today.minusDays(13), result.recentDays.last().date)
        assertEquals(result, calculate(rows.map { it.copy(brokerNetPnl = 0.0, followedPlan = true) }))
    }
}
