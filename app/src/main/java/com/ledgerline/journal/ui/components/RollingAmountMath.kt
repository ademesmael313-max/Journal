package com.ledgerline.journal.ui.components

internal enum class AmountDirection { UP, DOWN, NONE }

internal fun amountDirection(previous: Double?, current: Double): AmountDirection = when {
    previous == null || !previous.isFinite() || !current.isFinite() -> AmountDirection.NONE
    current > previous -> AmountDirection.UP
    current < previous -> AmountDirection.DOWN
    else -> AmountDirection.NONE
}

internal data class AmountCharacter(val positionFromRight: Int, val character: Char)

/** Logical left-to-right characters identified by their position from the right edge. */
internal fun alignAmountCharacters(formatted: String): List<AmountCharacter> =
    formatted.mapIndexed { index, char -> AmountCharacter(formatted.lastIndex - index, char) }
