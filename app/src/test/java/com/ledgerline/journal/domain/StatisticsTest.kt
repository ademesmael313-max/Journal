package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Mistake
import com.ledgerline.journal.data.model.Trade
import org.junit.Assert.assertEquals
import org.junit.Test

/** Covers the newer numbers on the insights screen: expectancy, drawdown and the bands. */
class StatisticsTest {

    private fun trade(
        id: String,
        entry: Double,
        exit: Double,
        order: Long,
        focus: Int = 0,
        sleep: Double = 0.0,
    ) = Trade(
        id = id,
        symbol = "BTCUSDT",
        quantity = 1.0,
        entryPrice = entry,
        exitPrice = exit,
        entryTime = order,
        exitTime = order + 1,
        focusLevel = focus,
        sleepHours = sleep,
    )

    /** One +100 trade, then one −250 trade. */
    private val twoTrades = listOf(
        trade("win", entry = 100.0, exit = 200.0, order = 1_000L),
        trade("loss", entry = 300.0, exit = 50.0, order = 2_000L),
    )

    @Test
    fun expectancyIsWinRateTimesAverageResult() {
        val stats = computeStats(twoTrades, startingBalance = 1_000.0)
        // 0.5 × 100 − 0.5 × 250 = −75
        assertEquals(-75.0, stats.expectancy, 0.00001)
    }

    @Test
    fun maxDrawdownIsTheLargestFallFromAPeak() {
        val stats = computeStats(twoTrades, startingBalance = 1_000.0)
        // 1000 → 1100 → 850, so the fall is 250 from a peak of 1100.
        assertEquals(250.0, stats.maxDrawdown, 0.00001)
        assertEquals(250.0 / 1_100.0 * 100.0, stats.maxDrawdownPercent, 0.00001)
    }

    @Test
    fun mistakeCostsAddUpPerTagWorstFirst() {
        val fomoLoss = trade("a", 300.0, 50.0, 1_000L).copy(mistakes = listOf(Mistake.CHASING))
        val fomoWin = trade("b", 100.0, 150.0, 2_000L).copy(mistakes = listOf(Mistake.CHASING))
        val other = trade("c", 100.0, 40.0, 3_000L).copy(mistakes = listOf(Mistake.EARLY_EXIT))

        val stats = computeStats(listOf(fomoLoss, fomoWin, other), startingBalance = 1_000.0)

        assertEquals(listOf(Mistake.CHASING.short, Mistake.EARLY_EXIT.short), stats.byMistake.map { it.label })
        assertEquals(-200.0, stats.byMistake.first().pnl, 0.00001)
        assertEquals(2, stats.byMistake.first().trades)
        assertEquals(-60.0, stats.byMistake.last().pnl, 0.00001)
    }

    @Test
    fun noClosedTradesGiveNoExpectancyOrDrawdown() {
        val stats = computeStats(emptyList(), startingBalance = 1_000.0)
        assertEquals(0.0, stats.expectancy, 0.0)
        assertEquals(0.0, stats.maxDrawdown, 0.0)
        assertEquals(0.0, stats.maxDrawdownPercent, 0.0)
    }

    @Test
    fun focusBandsCoverRatedTradesOnly() {
        val stats = computeStats(
            listOf(
                trade("a", 100.0, 110.0, 1_000L, focus = 2),
                trade("b", 100.0, 120.0, 2_000L, focus = 6),
                trade("c", 100.0, 130.0, 3_000L, focus = 9),
                trade("d", 100.0, 140.0, 4_000L, focus = 0),
            ),
            startingBalance = 1_000.0,
        )
        assertEquals(listOf("Focus 1–4", "Focus 5–7", "Focus 8–10"), stats.byFocus.map { it.label })
        assertEquals(listOf(1, 1, 1), stats.byFocus.map { it.trades })
    }

    @Test
    fun sleepBandsIgnoreUnrecordedNights() {
        val stats = computeStats(
            listOf(
                trade("a", 100.0, 110.0, 1_000L, sleep = 5.0),
                trade("b", 100.0, 120.0, 2_000L, sleep = 6.5),
                trade("c", 100.0, 130.0, 3_000L, sleep = 7.5),
                trade("d", 100.0, 140.0, 4_000L, sleep = 8.5),
                trade("e", 100.0, 150.0, 5_000L, sleep = 0.0),
            ),
            startingBalance = 1_000.0,
        )
        assertEquals(listOf("Under 6h", "6–7h", "7–8h", "8h+"), stats.bySleep.map { it.label })
    }
}
