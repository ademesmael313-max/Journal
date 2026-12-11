package com.ledgerline.journal.data.model

/**
 * Per-account settings, stored at `users/{uid}/profile/main`.
 * The strategy/setup lists are the options offered in the trade editor.
 */
data class UserProfile(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val startingBalance: Double = 10_000.0,
    /** Risk per trade, in percent of [startingBalance]. Used by the position-size helper. */
    val riskPercent: Double = 1.0,
    /** Net realized loss warning amount; zero disables it. */
    val dailyLossLimit: Double = 0.0,
    val propTrackerEnabled: Boolean = false,
    val propCurrentBalance: Double = 0.0,
    val propMaxLoss: Double = 0.0,
    val propProfitTarget: Double = 0.0,
    val currency: String = "USD",
    val defaultSymbol: String = "",
    val defaultAssetClass: AssetClass = AssetClass.CRYPTO,
    val strategies: List<String> = DEFAULT_STRATEGIES,
    /** Strategy name to newline-separated rule text. */
    val playbook: Map<String, String> = emptyMap(),
    val dailyWentWell: Map<String, String> = emptyMap(),
    val dailyImprove: Map<String, String> = emptyMap(),
    val setups: List<String> = DEFAULT_SETUPS,
    val hideAmounts: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    companion object {
        val DEFAULT_STRATEGIES: List<String> = listOf(
            "Breakout", "Pullback", "Trend continuation", "Reversal", "Range", "Scalp", "Swing",
        )
        val DEFAULT_SETUPS: List<String> = listOf(
            "Opening range breakout", "VWAP reclaim", "Liquidity sweep",
            "Supply / demand", "EMA stack", "News fade", "Gap fill",
        )
        val DEFAULT_TIMEFRAMES: List<String> = listOf("1m", "5m", "15m", "1H", "4H", "1D")
        val CURRENCIES: List<String> = listOf(
            "USD", "EUR", "GBP", "ETB", "KES", "NGN", "ZAR", "INR", "CAD", "AUD", "JPY", "CHF", "USDT",
        )
    }
}
