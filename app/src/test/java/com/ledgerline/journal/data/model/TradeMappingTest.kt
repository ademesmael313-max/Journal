package com.ledgerline.journal.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The Firestore mapping must keep new fields and still load documents written before them. */
class TradeMappingTest {

    @Test
    fun fieldsRoundTripThroughFirestore() {
        val original = Trade(
            id = "t1",
            symbol = "btc",
            entryPrice = 100.0,
            exitPrice = 110.0,
            quantity = 1.0,
            marketCondition = MarketCondition.TRENDING,
            focusLevel = 8,
            sleepHours = 7.5,
            wentWell = "Waited for the retest",
            wentWrong = "Moved my stop",
        )

        val copy = tradeFromDocument("t1", original.toDocument())

        assertEquals(MarketCondition.TRENDING, copy.marketCondition)
        assertEquals(8, copy.focusLevel)
        assertEquals(7.5, copy.sleepHours, 0.0)
        assertEquals("Waited for the retest", copy.wentWell)
        assertEquals("Moved my stop", copy.wentWrong)
    }

    @Test
    fun documentWithoutNewKeysLoadsWithDefaults() {
        val old = mapOf<String, Any?>(
            "symbol" to "ETHUSDT",
            "entryPrice" to 100.0,
            "quantity" to 2.0,
            "notes" to "old trade",
        )

        val trade = tradeFromDocument("old", old)

        assertNull(trade.marketCondition)
        assertEquals(0, trade.focusLevel)
        assertEquals(0.0, trade.sleepHours, 0.0)
        assertEquals("", trade.wentWell)
        assertEquals("", trade.wentWrong)
        assertEquals("old trade", trade.notes)
    }

    @Test
    fun dailyReviewRoundTrip() {
        val original = DailyReview(
            date = "2026-12-11",
            grade = DayGrade.B,
            mood = "Calm",
            lessons = "Wait for the retest",
            tomorrowFocus = "Size down",
        )

        val copy = reviewFromDocument(original.date, original.toDocument())

        assertEquals(original.date, copy.date)
        assertEquals(DayGrade.B, copy.grade)
        assertEquals("Calm", copy.mood)
        assertEquals("Wait for the retest", copy.lessons)
        assertEquals("Size down", copy.tomorrowFocus)
    }

    @Test
    fun profileGoalsRoundTrip() {
        val profile = UserProfile(monthlyPnlGoal = 1_500.0, winRateGoal = 55f)

        val copy = profileFromDocument(profile.toDocument())

        assertEquals(1_500.0, copy.monthlyPnlGoal, 0.00001)
        assertEquals(55f, copy.winRateGoal, 0.00001f)
    }

    @Test
    fun profileWithoutGoalsLoadsZero() {
        val copy = profileFromDocument(mapOf("uid" to "u1"))

        assertEquals(0.0, copy.monthlyPnlGoal, 0.0)
        assertEquals(0f, copy.winRateGoal, 0f)
    }

    @Test
    fun outOfRangeValuesAreClipped() {
        val trade = tradeFromDocument(
            "t2",
            mapOf("focusLevel" to 99, "sleepHours" to -3.0, "marketCondition" to "NOT_A_CONDITION", "winRateGoal" to 250.0),
        )

        assertEquals(10, trade.focusLevel)
        assertEquals(0.0, trade.sleepHours, 0.0)
        assertNull(trade.marketCondition)
    }
}
