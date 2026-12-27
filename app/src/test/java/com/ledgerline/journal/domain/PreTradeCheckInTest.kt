package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Emotion
import org.junit.Assert.assertEquals
import org.junit.Test

class PreTradeCheckInTest {
    @Test fun emptyAnswersAndNoRulesHaveNoWarnings() {
        assertEquals(emptyList<CheckInWarning>(), preTradeWarnings(null, null, null, emptyList(), emptyList()))
        assertEquals(emptyList<CheckInWarning>(), preTradeWarnings(Emotion.CALM, 5, 6.0, emptyList(), emptyList()))
    }

    @Test fun onlyRedFlagEmotionsWarn() {
        Emotion.entries.forEach { emotion ->
            val expected = if (emotion.redFlag) listOf(CheckInWarning.EMOTION) else emptyList()
            assertEquals(expected, preTradeWarnings(emotion, null, null, emptyList(), emptyList()))
        }
    }

    @Test fun sleepThresholdIsStrictAndMissingIsAllowed() {
        assertEquals(listOf(CheckInWarning.SLEEP), preTradeWarnings(null, null, 5.99, emptyList(), emptyList()))
        assertEquals(emptyList<CheckInWarning>(), preTradeWarnings(null, null, 6.0, emptyList(), emptyList()))
        assertEquals(emptyList<CheckInWarning>(), preTradeWarnings(null, null, 6.01, emptyList(), emptyList()))
        assertEquals(emptyList<CheckInWarning>(), preTradeWarnings(null, null, Double.NaN, emptyList(), emptyList()))
    }

    @Test fun focusThresholdIsStrict() {
        assertEquals(listOf(CheckInWarning.FOCUS), preTradeWarnings(null, 4, null, emptyList(), emptyList()))
        assertEquals(emptyList<CheckInWarning>(), preTradeWarnings(null, 5, null, emptyList(), emptyList()))
        assertEquals(emptyList<CheckInWarning>(), preTradeWarnings(null, 6, null, emptyList(), emptyList()))
    }

    @Test fun warnsOnlyWhenSomeSelectedStrategyRuleIsUnchecked() {
        val rules = listOf("Rule A", "Rule B")
        assertEquals(listOf(CheckInWarning.UNCHECKED_RULES), preTradeWarnings(null, null, null, rules, listOf("Rule A")))
        assertEquals(emptyList<CheckInWarning>(), preTradeWarnings(null, null, null, rules, rules))
        assertEquals(emptyList<CheckInWarning>(), preTradeWarnings(null, null, null, emptyList(), listOf("Old rule")))
    }

    @Test fun combinesAllReasons() {
        assertEquals(CheckInWarning.entries, preTradeWarnings(Emotion.FOMO, 4, 5.0, listOf("Rule"), emptyList()))
    }
}
