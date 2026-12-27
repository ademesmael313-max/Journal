package com.ledgerline.journal.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EquityScrubMathTest {
    @Test fun clampsEdgesAndRoundsToNearestPoint() {
        assertEquals(0, nearestEquityPointIndex(-5f, 100f, 5))
        assertEquals(0, nearestEquityPointIndex(12f, 100f, 5))
        assertEquals(1, nearestEquityPointIndex(13f, 100f, 5))
        assertEquals(2, nearestEquityPointIndex(50f, 100f, 5))
        assertEquals(4, nearestEquityPointIndex(120f, 100f, 5))
        assertEquals(1, nearestEquityPointIndex(100f, 100f, 2))
    }

    @Test fun rejectsInsufficientPointsAndInvalidGeometry() {
        assertNull(nearestEquityPointIndex(0f, 100f, 0))
        assertNull(nearestEquityPointIndex(0f, 100f, 1))
        assertNull(nearestEquityPointIndex(0f, 0f, 2))
        assertNull(nearestEquityPointIndex(Float.NaN, 100f, 2))
        assertNull(nearestEquityPointIndex(0f, Float.POSITIVE_INFINITY, 2))
    }
}
