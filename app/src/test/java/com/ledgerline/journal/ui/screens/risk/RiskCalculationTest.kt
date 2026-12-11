package com.ledgerline.journal.ui.screens.risk

import java.math.BigDecimal
import org.junit.Assert.*
import org.junit.Test

class RiskCalculationTest {
    private fun d(value: String) = BigDecimal(value)
    @Test fun roundsDownWithoutExceedingBudget() {
        val r = calculateRisk(d("14000"), d("1"), d("52"), d("10"), d("0.01"), d("250"))
        assertEquals(0, r.lots.compareTo(d("0.26")))
        assertEquals(0, r.actualRisk.compareTo(d("135.20")))
        assertEquals(0, r.reward!!.compareTo(d("650")))
    }
    @Test fun returnsZeroWhenBudgetIsTooSmall() {
        val r = calculateRisk(d("1"), d("1"), d("10"), d("10"), d("0.01"), null)
        assertEquals(0, r.lots.compareTo(BigDecimal.ZERO))
    }
    @Test(expected = IllegalArgumentException::class) fun rejectsZeroStop() {
        calculateRisk(d("100"), d("1"), d("0"), d("10"), d("0.01"), null)
    }
}
