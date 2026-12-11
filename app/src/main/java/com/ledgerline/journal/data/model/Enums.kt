package com.ledgerline.journal.data.model

/** Direction of the position. */
enum class Side(val label: String) {
    LONG("Long"),
    SHORT("Short");

    val isLong: Boolean get() = this == LONG
}

/** The shape of the market when the trade was taken. Optional, so old trades keep loading. */
enum class MarketCondition(val label: String) {
    TRENDING("Trending"),
    RANGING("Ranging"),
    CHOPPY("Choppy");

    companion object {
        val all: List<MarketCondition> = entries
    }
}

/** What is being traded — drives the icon/tint used in lists. */
enum class AssetClass(val label: String, val tintHex: Long) {
    CRYPTO("Crypto", 0xFFF7931A),
    STOCKS("Stocks", 0xFF4DD6E8),
    FOREX("Forex", 0xFF3DDC97),
    FUTURES("Futures", 0xFFFFB454),
    OPTIONS("Options", 0xFFA48FFF),
    INDEX("Index", 0xFF7C5CFF),
    COMMODITIES("Commodities", 0xFFE0A458);

    companion object {
        val quickPick: List<AssetClass> = listOf(CRYPTO, STOCKS, FOREX, FUTURES, INDEX)
    }
}

/**
 * Trading session, derived from the UTC hour of the entry. Kept explicit so a trader can
 * override it (e.g. a late New York close).
 */
enum class TradeSession(val label: String, val utcStartHour: Int, val utcEndHour: Int) {
    ASIA("Asia", 0, 7),
    LONDON("London", 7, 13),
    NEW_YORK("New York", 13, 21),
    SYDNEY("Sydney", 21, 24);

    companion object {
        fun fromUtcHour(hour: Int): TradeSession {
            val h = ((hour % 24) + 24) % 24
            return entries.firstOrNull { h >= it.utcStartHour && h < it.utcEndHour } ?: SYDNEY
        }
    }
}

/** State of mind at entry — the part most journals skip. */
enum class Emotion(val label: String, val emoji: String, val redFlag: Boolean) {
    CALM("Calm", "🧘", false),
    CONFIDENT("Confident", "😎", false),
    PATIENT("Patient", "🕊️", false),
    FOCUSED("Focused", "🎯", false),
    FOMO("FOMO", "🫣", true),
    FEARFUL("Fearful", "😨", true),
    ANXIOUS("Anxious", "😬", true),
    GREEDY("Greedy", "🤑", true),
    REVENGE("Revenge", "😤", true),
    BORED("Bored", "🥱", true),
    TIRED("Tired", "😴", true),
    IMPATIENT("Impatient", "⏩", true);

    companion object {
        val all: List<Emotion> = entries
    }
}

/** The usual suspects. Multi-select. */
enum class Mistake(val label: String, val short: String) {
    NO_PLAN("No plan before entry", "No plan"),
    NO_STOP_LOSS("No stop loss", "No SL"),
    MOVED_STOP("Moved my stop", "Moved stop"),
    OVERSIZED("Position too large", "Oversized"),
    CHASING("Chased the move", "Chased"),
    EARLY_EXIT("Exited too early", "Early exit"),
    LATE_ENTRY("Entered too late", "Late entry"),
    HOLDING_LOSER("Held a loser", "Held loser"),
    TOO_MANY_TRADES("Overtraded", "Overtraded"),
    NO_TARGET("No profit target", "No target"),
    TILT("Traded on tilt", "Tilt"),
    OTHER("Other", "Other");

    companion object {
        val all: List<Mistake> = entries
    }
}

/** Grade a trader gives their own day, A (best) to F (worst). */
enum class DayGrade(val label: String) {
    A("A"),
    B("B"),
    C("C"),
    D("D"),
    F("F");

    companion object {
        val all: List<DayGrade> = entries
    }
}

/** Result of a closed trade. */
enum class Outcome(val label: String) {
    WIN("Win"),
    LOSS("Loss"),
    BREAKEVEN("Flat");

    companion object {
        fun of(pnl: Double): Outcome = when {
            pnl > 0.005 -> WIN
            pnl < -0.005 -> LOSS
            else -> BREAKEVEN
        }
    }
}
