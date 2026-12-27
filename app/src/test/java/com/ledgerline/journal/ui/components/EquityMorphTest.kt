package com.ledgerline.journal.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EquityMorphTest {
    private fun coordinate(a: Double, b: Double, c: Double, d: Double, t: Double): Double {
        val u = 1.0 - t
        return u * u * u * a + 3 * u * u * t * b + 3 * u * t * t * c + t * t * t * d
    }

    private fun yAt(curve: List<CurveSegment>, x: Double): Double {
        val c = curve.first { x <= it.p3.x + 1e-10 }
        var lo = 0.0
        var hi = 1.0
        repeat(60) {
            val t = (lo + hi) / 2
            if (coordinate(c.p0.x, c.p1.x, c.p2.x, c.p3.x, t) < x) lo = t else hi = t
        }
        return coordinate(c.p0.y, c.p1.y, c.p2.y, c.p3.y, (lo + hi) / 2)
    }

    @Test fun zeroAndOnePointAreEmptyAndTwoPointsPreserveEnds() {
        assertTrue(equityCurveSegments(emptyList()).isEmpty())
        assertTrue(equityCurveSegments(listOf(1.0)).isEmpty())
        val curve = equityCurveSegments(listOf(10.0, 20.0))
        assertEquals(0.0, curve.first().p0.x, 1e-9)
        assertEquals(1.0, curve.first().p0.y, 1e-9)
        assertEquals(1.0, curve.last().p3.x, 1e-9)
        assertEquals(0.0, curve.last().p3.y, 1e-9)
    }

    @Test fun flatCurveStaysAtOriginalBaseline() {
        val curve = equityCurveSegments(listOf(5.0, 5.0, 5.0))
        assertTrue(curve.all { it.p0.y == 1.0 && it.p1.y == 1.0 && it.p2.y == 1.0 && it.p3.y == 1.0 })
    }

    @Test fun unequalCountsPreserveSmoothShapesAndExtrema() {
        val old = equityCurveSegments(listOf(10.0, 30.0, 0.0, 20.0))
        val new = equityCurveSegments(listOf(0.0, 2.0, 5.0, -3.0, 4.0, 1.0))
        val pair = resampleEquityCurves(old, new)
        assertEquals(pair.from.size, pair.to.size)
        for (i in 0..100) {
            val x = i / 100.0
            assertEquals(yAt(old, x), yAt(pair.from, x), 1e-8)
            assertEquals(yAt(new, x), yAt(pair.to, x), 1e-8)
        }
        assertEquals(0.0, yAt(pair.from, 1.0 / 3.0), 1e-8)
        assertEquals(1.0, yAt(pair.from, 2.0 / 3.0), 1e-8)
        assertEquals(yAt(old, 0.0), yAt(pair.from, 0.0), 1e-8)
        assertEquals(yAt(new, 1.0), yAt(pair.to, 1.0), 1e-8)
    }

    @Test fun interruptedMorphCanBeResampledWithoutJump() {
        val a = equityCurveSegments(listOf(0.0, 10.0, 2.0))
        val b = equityCurveSegments(listOf(4.0, 1.0, 7.0, 0.0))
        val c = equityCurveSegments(listOf(2.0, 9.0))
        val current = interpolateEquityCurves(resampleEquityCurves(a, b), 0.37f)
        val next = resampleEquityCurves(current, c)
        for (i in 0..100) assertEquals(yAt(current, i / 100.0), yAt(next.from, i / 100.0), 1e-8)
    }
}
