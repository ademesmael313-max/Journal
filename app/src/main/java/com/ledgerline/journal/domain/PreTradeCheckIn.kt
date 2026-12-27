package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Emotion

const val CHECK_IN_MIN_SLEEP_HOURS = 6.0
const val CHECK_IN_MIN_FOCUS = 5

enum class CheckInWarning { EMOTION, SLEEP, FOCUS, UNCHECKED_RULES }

/** Missing answers and strategies without rules do not produce warnings. */
fun preTradeWarnings(
    emotion: Emotion?,
    focus: Int?,
    sleepHours: Double?,
    rules: List<String>,
    completed: List<String>,
): List<CheckInWarning> = buildList {
    if (emotion?.redFlag == true) add(CheckInWarning.EMOTION)
    if (sleepHours != null && sleepHours.isFinite() && sleepHours < CHECK_IN_MIN_SLEEP_HOURS) add(CheckInWarning.SLEEP)
    if (focus != null && focus < CHECK_IN_MIN_FOCUS) add(CheckInWarning.FOCUS)
    if (rules.any { it !in completed }) add(CheckInWarning.UNCHECKED_RULES)
}
