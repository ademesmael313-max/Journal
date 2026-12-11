package com.ledgerline.journal.data.model

/**
 * One round-trip trade. Everything except `id`/timestamps is user supplied; P&L and R-multiple
 * are derived on demand (see `domain/TradeMath.kt`) so the record never drifts.
 *
 * Persisted in Cloud Firestore at `users/{uid}/trades/{tradeId}`.
 */
data class Trade(
    val id: String = "",
    val symbol: String = "",
    val assetClass: AssetClass = AssetClass.CRYPTO,
    val side: Side = Side.LONG,
    val timeframe: String = "",
    val quantity: Double = 0.0,
    val entryPrice: Double = 0.0,
    val exitPrice: Double? = null,
    val stopLoss: Double? = null,
    val takeProfit: Double? = null,
    val fees: Double = 0.0,
    val entryTime: Long = 0L,
    val exitTime: Long? = null,
    val session: TradeSession = TradeSession.NEW_YORK,
    val strategy: String = "",
    val setup: String = "",
    /** Market shape at entry. Null on trades logged before this field existed. */
    val marketCondition: MarketCondition? = null,
    val tags: List<String> = emptyList(),
    val emotion: Emotion? = null,
    /** Self-rated focus before entry, 1 (scattered) .. 10 (locked in). 0 = not rated. */
    val focusLevel: Int = 0,
    /** Hours slept before the session. 0 = not recorded. */
    val sleepHours: Double = 0.0,
    val mistakes: List<Mistake> = emptyList(),
    val followedPlan: Boolean = true,
    /** Self-rated execution quality, 1 (poor) .. 5 (textbook). */
    val rating: Int = 3,
    /** The part of the trade that worked. Blank on older trades. */
    val wentWell: String = "",
    /** The part of the trade that did not work. Blank on older trades. */
    val wentWrong: String = "",
    val notes: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    /** A trade is open while it has no exit price. Open trades never count towards P&L. */
    val isOpen: Boolean get() = exitPrice == null
}
