package com.ledgerline.journal.data.demo

import com.ledgerline.journal.data.model.AssetClass
import com.ledgerline.journal.data.model.Emotion
import com.ledgerline.journal.data.model.Mistake
import com.ledgerline.journal.data.model.Side
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.TradeSession
import com.ledgerline.journal.data.model.UserProfile
import java.time.Instant
import java.time.ZoneOffset
import kotlin.random.Random

/**
 * Realistic sample trades so a new account can explore the dashboard before entering real data.
 * Loaded only on request ("Load demo trades" in Settings / the empty states).
 */
object DemoTrades {

    private data class Spec(val symbol: String, val asset: AssetClass, val basePrice: Double)

    private val specs = listOf(
        Spec("BTCUSDT", AssetClass.CRYPTO, 68_420.0),
        Spec("ETHUSDT", AssetClass.CRYPTO, 3_512.0),
        Spec("NVDA", AssetClass.STOCKS, 132.4),
        Spec("EURUSD", AssetClass.FOREX, 1.0842),
        Spec("ES", AssetClass.FUTURES, 5_982.5),
        Spec("SOLUSDT", AssetClass.CRYPTO, 172.35),
        Spec("TSLA", AssetClass.STOCKS, 342.8),
        Spec("XAUUSD", AssetClass.COMMODITIES, 2_654.0),
    )

    private val strategies = listOf(
        "Breakout", "Pullback", "Trend continuation", "Reversal", "Range", "Swing",
    )
    private val setups = UserProfile.DEFAULT_SETUPS
    private val timeframes = listOf("5m", "15m", "1H", "4H", "1D")

    private val winNotes = listOf(
        "Textbook. Waited for the reclaim, entered on the retest and let the target get hit.",
        "Clean break of structure. Scaled out half at 1R and trailed the rest into the close.",
        "Patient entry after the fakeout — this is the setup worth repeating.",
        "Volume confirmed the move. No urge to interfere, the plan played out on its own.",
        "Took it exactly as written in the morning watchlist. Zero improvisation.",
    )

    private val lossNotes = listOf(
        "Entered before confirmation, got stopped, then it went my way without me.",
        "Chased the candle instead of waiting for the pullback. Paid for the impatience.",
        "Sized up after two wins — the wrong reason to add risk.",
        "Stopped out on a wick. No real damage, but the entry itself was rushed.",
        "Traded the first five minutes of the open with no level in mind.",
    )

    private val tagPool = listOf(
        "trend day", "NY open", "news", "range", "breakout retest", "earnings", "liquidity sweep",
    )

    fun build(
        now: Long = System.currentTimeMillis(),
        accountSize: Double = 10_000.0,
        riskPercent: Double = 1.0,
        count: Int = 28,
    ): List<Trade> {
        val rnd = Random(7_2026)
        val riskBudget = accountSize * riskPercent / 100.0
        val day = 86_400_000L
        val trades = ArrayList<Trade>(count)

        for (i in 0 until count) {
            val spec = specs[(i * 3) % specs.size]
            val isWin = rnd.nextDouble() < 0.56
            val side = if (rnd.nextBoolean()) Side.LONG else Side.SHORT
            val entry = spec.basePrice * (1.0 + (rnd.nextDouble() - 0.5) * 0.012)

            val stopDistance = entry * (0.004 + rnd.nextDouble() * 0.008)
            val quantity = riskBudget / stopDistance
            val stop = if (side.isLong) entry - stopDistance else entry + stopDistance
            val rr = 1.5 + rnd.nextDouble() * 1.6
            val target = if (side.isLong) entry + stopDistance * rr else entry - stopDistance * rr

            val r = if (isWin) 0.6 + rnd.nextDouble() * 2.0 else -(1.0 + rnd.nextDouble() * 0.35)
            val fees = quantity * entry * 0.0004 + if (spec.asset == AssetClass.STOCKS) 1.0 else 0.0
            val gross = r * riskBudget + fees
            val move = gross / quantity
            val exit = if (side.isLong) entry + move else entry - move

            val entryTime = now - (i * 29L * day) / count + (7L + rnd.nextInt(10)) * 3_600_000L
            val exitTime = entryTime + (5L + rnd.nextInt(1_500)) * 60_000L
            val utcHour = Instant.ofEpochMilli(entryTime).atZone(ZoneOffset.UTC).hour

            val emotion = pickEmotion(rnd, isWin)
            val mistakes = if (emotion.redFlag || rnd.nextDouble() < 0.2) pickMistakes(rnd) else emptyList()

            trades += Trade(
                symbol = spec.symbol,
                assetClass = spec.asset,
                side = side,
                timeframe = timeframes[rnd.nextInt(timeframes.size)],
                quantity = quantity,
                entryPrice = entry,
                exitPrice = exit,
                stopLoss = stop,
                takeProfit = target,
                fees = fees,
                entryTime = entryTime,
                exitTime = exitTime,
                session = TradeSession.fromUtcHour(utcHour),
                strategy = strategies[rnd.nextInt(strategies.size)],
                setup = setups[rnd.nextInt(setups.size)],
                tags = tagPool.shuffled(rnd).take(1 + rnd.nextInt(2)),
                emotion = emotion,
                mistakes = mistakes,
                followedPlan = mistakes.isEmpty() || rnd.nextDouble() < 0.35,
                rating = if (isWin) 3 + rnd.nextInt(3) else 1 + rnd.nextInt(3),
                notes = if (isWin) winNotes[rnd.nextInt(winNotes.size)] else lossNotes[rnd.nextInt(lossNotes.size)],
            )
        }
        return trades
    }

    private fun pickEmotion(rnd: Random, isWin: Boolean): Emotion {
        val pool = if (isWin || rnd.nextDouble() < 0.5) {
            listOf(Emotion.CALM, Emotion.CONFIDENT, Emotion.PATIENT, Emotion.FOCUSED)
        } else {
            listOf(Emotion.FOMO, Emotion.FEARFUL, Emotion.REVENGE, Emotion.GREEDY, Emotion.ANXIOUS, Emotion.BORED)
        }
        return pool[rnd.nextInt(pool.size)]
    }

    private fun pickMistakes(rnd: Random): List<Mistake> {
        val pool = Mistake.all.filter { it != Mistake.OTHER }
        return pool.shuffled(rnd).take(1 + rnd.nextInt(2))
    }
}
