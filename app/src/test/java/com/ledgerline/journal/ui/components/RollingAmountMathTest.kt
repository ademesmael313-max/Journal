package com.ledgerline.journal.ui.components

import com.ledgerline.journal.util.Format
import org.junit.Assert.assertEquals
import org.junit.Test

class RollingAmountMathTest {
    @Test fun directionIncludesZeroAndSignChanges() {
        assertEquals(AmountDirection.NONE, amountDirection(null, 10.0))
        assertEquals(AmountDirection.NONE, amountDirection(0.0, 0.0))
        assertEquals(AmountDirection.DOWN, amountDirection(10.0, -10.0))
        assertEquals(AmountDirection.UP, amountDirection(-10.0, 0.0))
        assertEquals(AmountDirection.UP, amountDirection(0.0, 10.0))
        assertEquals(AmountDirection.NONE, amountDirection(Double.NaN, 10.0))
    }

    @Test fun alignsCharactersFromRightWhenThousandsBoundaryChanges() {
        val before = alignAmountCharacters(Format.moneySigned(999.0))
        val after = alignAmountCharacters(Format.moneySigned(1000.0))
        assertEquals(listOf('0', '0', '.', '9', '9', '9', '$', '+'), before.reversed().map { it.character })
        assertEquals(listOf('0', '0', '.', '0', '0', '0', ',', '1', '$', '+'), after.reversed().map { it.character })
        assertEquals(before.map { it.positionFromRight }.reversed(), after.map { it.positionFromRight }.reversed().take(before.size))
    }

    @Test fun alignsSignedAndZeroValuesFromRight() {
        val positive = alignAmountCharacters(Format.moneySigned(2.0))
        val negative = alignAmountCharacters(Format.moneySigned(-2.0))
        val zero = alignAmountCharacters(Format.moneySigned(0.0))
        assertEquals(positive.drop(1), negative.drop(1))
        assertEquals(negative.last().positionFromRight, zero.last().positionFromRight)
        assertEquals('−', negative.first().character)
        assertEquals('$', zero.first().character)
    }
}
