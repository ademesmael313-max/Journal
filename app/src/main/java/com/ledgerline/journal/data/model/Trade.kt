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
    val checklistStrategy: String = "",
    val checklistRules: List<String> = emptyList(),
    val checklistCompleted: List<String> = emptyList(),
    val setup: String = "",
    val tags: List<String> = emptyList(),
    val emotion: Emotion? = null,
    val emotionAfter: Emotion? = null,
    val marketCondition: MarketCondition? = null,
    val focusLevel: Int? = null,
    val sleepHours: Double? = null,
    val wentWell: String = "",
    val wentWrong: String = "",
    val mistakes: List<Mistake> = emptyList(),
    val followedPlan: Boolean = true,
    /** Self-rated execution quality, 1 (poor) .. 5 (textbook). */
    val rating: Int = 3,
    val notes: String = "",
    val screenshotUri: String? = null,
    /** Broker-reported net result in account currency, when imported. */
    val brokerNetPnl: Double? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    /** A trade is open while it has no exit price. Open trades never count towards P&L. */
    val isOpen: Boolean get() = exitPrice == null
}
