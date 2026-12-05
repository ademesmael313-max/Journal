package com.ledgerline.journal.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.ledgerline.journal.data.demo.DemoTrades
import com.ledgerline.journal.data.model.AssetClass
import com.ledgerline.journal.data.model.Emotion
import com.ledgerline.journal.data.model.Mistake
import com.ledgerline.journal.data.model.Side
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.TradeSession
import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.domain.JournalStats
import com.ledgerline.journal.domain.computeStats
import com.ledgerline.journal.domain.displaySymbol
import com.ledgerline.journal.ui.screens.analytics.AnalyticsContent
import com.ledgerline.journal.ui.screens.analytics.AnalyticsUiState
import com.ledgerline.journal.ui.screens.auth.FirebaseSetupScreen
import com.ledgerline.journal.ui.screens.auth.SignInContent
import com.ledgerline.journal.ui.screens.home.HomeContent
import com.ledgerline.journal.ui.screens.home.HomeUiState
import com.ledgerline.journal.ui.screens.settings.SettingsContent
import com.ledgerline.journal.ui.screens.settings.SettingsUiState
import com.ledgerline.journal.ui.screens.trade.EditorUiState
import com.ledgerline.journal.ui.screens.trade.TradeDetailContent
import com.ledgerline.journal.ui.screens.trade.TradeDetailUiState
import com.ledgerline.journal.ui.screens.trade.TradeEditorContent
import com.ledgerline.journal.ui.screens.trade.TradeForm
import com.ledgerline.journal.ui.screens.trades.TradeGroup
import com.ledgerline.journal.ui.screens.trades.TradeListContent
import com.ledgerline.journal.ui.screens.trades.TradesUiState
import com.ledgerline.journal.ui.theme.LedgerBackdrop
import com.ledgerline.journal.ui.theme.LedgerlineTheme
import com.ledgerline.journal.util.TimeUtils

/*
 * Preview-only sample data. These previews render the stateless screen bodies with realistic
 * demo trades so layouts can be inspected in Android Studio without a device or Firebase.
 */

private val previewProfile = UserProfile(
    displayName = "Amael Tesfaye",
    email = "amael@ledgerline.app",
    startingBalance = 25_000.0,
    riskPercent = 1.0,
    currency = "USD",
)

private val previewTrades: List<Trade> = DemoTrades.build(
    accountSize = previewProfile.startingBalance,
    riskPercent = previewProfile.riskPercent,
    count = 34,
).sortedByDescending { it.entryTime }

private val previewStats = computeStats(previewTrades, previewProfile.startingBalance)

private val previewClosedTrade: Trade = previewTrades.firstOrNull { it.exitPrice != null }
    ?: previewTrades.first()

private val previewGroups: List<TradeGroup> = previewTrades
    .groupBy { TimeUtils.dayHeader(it.entryTime) }
    .map { (header, list) -> TradeGroup(header, list.first().entryTime, list) }
    .take(5)

private val previewHomeState = HomeUiState(
    loading = false,
    profile = previewProfile,
    stats = previewStats,
    recent = previewTrades.take(5),
    currency = previewProfile.currency,
    hideAmounts = false,
)

private val previewAnalyticsState = AnalyticsUiState(
    loading = false,
    stats = previewStats,
    profile = previewProfile,
    currency = previewProfile.currency,
)

private val previewEmptyAnalyticsState = AnalyticsUiState(
    loading = false,
    stats = JournalStats(),
    profile = previewProfile,
    currency = previewProfile.currency,
)

private val previewHiddenAnalyticsState = previewAnalyticsState.copy(
    profile = previewProfile.copy(hideAmounts = true),
)

private val previewLoadingAnalyticsState = AnalyticsUiState(loading = true, profile = previewProfile)

private val previewTradesState = TradesUiState(
    loading = false,
    groups = previewGroups,
    shown = previewTrades.size,
    total = previewTrades.size,
    netPnl = previewStats.netPnl,
    wins = previewStats.wins,
    losses = previewStats.losses,
    symbols = previewTrades.map { it.displaySymbol }.distinct().sorted(),
    strategies = previewTrades.map { it.strategy }.filter { it.isNotBlank() }.distinct().sorted(),
    currency = previewProfile.currency,
    hideAmounts = false,
)

private val previewDetailState = TradeDetailUiState(
    loading = false,
    trade = previewClosedTrade,
    profile = previewProfile,
    currency = previewProfile.currency,
    hideAmounts = false,
)

private val previewSettingsState = SettingsUiState(
    loading = false,
    profile = previewProfile,
    draft = previewProfile,
    dirty = false,
    tradeCount = previewTrades.size,
    displayName = previewProfile.displayName,
    email = previewProfile.email,
)

private val previewEditorState = EditorUiState(
    loading = false,
    profile = previewProfile,
    currency = previewProfile.currency,
    form = TradeForm(
        symbol = "BTCUSDT",
        assetClass = AssetClass.CRYPTO,
        side = Side.LONG,
        timeframe = "1H",
        quantity = "0.42",
        entryPrice = "68420",
        exitPrice = "69980",
        stopLoss = "67800",
        takeProfit = "70120",
        fees = "12.40",
        entryTime = previewClosedTrade.entryTime,
        exitTime = previewClosedTrade.exitTime,
        session = TradeSession.NEW_YORK,
        strategy = "Breakout",
        setup = "Opening range breakout",
        tags = listOf("trend day", "NY open"),
        emotion = Emotion.CALM,
        mistakes = setOf(Mistake.EARLY_EXIT),
        followedPlan = true,
        rating = 4,
        notes = "Waited for the reclaim, entered on the retest and let the target get hit.",
        isClosed = true,
    ),
)

/* ------------------------------ edge-case states ---------------------------- */

private val previewEmptyHomeState = HomeUiState(
    loading = false,
    profile = previewProfile,
    stats = JournalStats(),
    recent = emptyList(),
    currency = previewProfile.currency,
    hideAmounts = false,
)

private val previewEmptyTradesState = TradesUiState(
    loading = false,
    groups = emptyList(),
    shown = 0,
    total = 0,
    netPnl = 0.0,
    wins = 0,
    losses = 0,
    currency = previewProfile.currency,
    hideAmounts = false,
)

private val previewOpenTrade = Trade(
    id = "preview-open-trade",
    symbol = "ETHUSDT",
    assetClass = AssetClass.CRYPTO,
    side = Side.SHORT,
    timeframe = "4H",
    quantity = 2.5,
    entryPrice = 3_240.0,
    stopLoss = 3_312.0,
    takeProfit = 3_060.0,
    fees = 4.20,
    entryTime = System.currentTimeMillis() - 7_200_000L,
    session = TradeSession.NEW_YORK,
    strategy = "Pullback",
    setup = "VWAP reclaim",
    tags = listOf("trend day", "NY open"),
    emotion = Emotion.FOCUSED,
    followedPlan = true,
    rating = 4,
    notes = "Shorting into the failed reclaim; stop is above the swing high.",
)

private val previewOpenDetailState = TradeDetailUiState(
    loading = false,
    trade = previewOpenTrade,
    profile = previewProfile,
    currency = previewProfile.currency,
    hideAmounts = false,
)

private val previewErrorEditorState = EditorUiState(
    loading = false,
    profile = previewProfile,
    currency = previewProfile.currency,
    errors = mapOf(
        "symbol" to "Enter a symbol",
        "quantity" to "Enter a quantity",
        "entryPrice" to "Enter a valid entry price",
        "exitPrice" to "Enter the exit price",
        "save" to "Fix the highlighted fields before saving.",
    ),
    form = TradeForm(
        symbol = "",
        assetClass = AssetClass.CRYPTO,
        side = Side.SHORT,
        timeframe = "",
        quantity = "",
        entryPrice = "",
        exitPrice = "",
        stopLoss = "",
        takeProfit = "",
        fees = "0",
        entryTime = System.currentTimeMillis() - 5_400_000L,
        session = TradeSession.LONDON,
        strategy = "",
        setup = "",
        emotion = null,
        mistakes = emptySet(),
        followedPlan = false,
        rating = 2,
        notes = "",
        isClosed = true,
    ),
)

/* --------------------------------- previews -------------------------------- */

/** Wraps every preview in the real theme and ambient backdrop. */
@Composable
private fun PreviewSurface(content: @Composable () -> Unit) {
    LedgerlineTheme {
        LedgerBackdrop { content() }
    }
}

@Preview(name = "Home", widthDp = 412, heightDp = 1000, showBackground = true)
@Composable
private fun HomeScreenPreview() {
    PreviewSurface {
        HomeContent(
            state = previewHomeState,
            onOpenTrade = {},
            onNewTrade = {},
            onOpenJournal = {},
            onOpenAnalytics = {},
        )
    }
}

@Preview(name = "Home (empty)", widthDp = 412, heightDp = 900, showBackground = true)
@Composable
private fun HomeEmptyPreview() {
    PreviewSurface {
        HomeContent(
            state = previewEmptyHomeState,
            onOpenTrade = {},
            onNewTrade = {},
            onOpenJournal = {},
            onOpenAnalytics = {},
        )
    }
}

@Preview(name = "Insights", widthDp = 412, heightDp = 2100, showBackground = true)
@Composable
private fun AnalyticsScreenPreview() {
    PreviewSurface {
        AnalyticsContent(state = previewAnalyticsState, onOpenJournal = {})
    }
}

@Preview(name = "Insights (empty)", widthDp = 412, heightDp = 1000, showBackground = true)
@Composable
private fun AnalyticsEmptyPreview() {
    PreviewSurface {
        AnalyticsContent(state = previewEmptyAnalyticsState, onOpenJournal = {})
    }
}

@Preview(name = "Insights (amounts hidden)", widthDp = 412, heightDp = 2100, showBackground = true)
@Composable
private fun AnalyticsHiddenPreview() {
    PreviewSurface {
        AnalyticsContent(state = previewHiddenAnalyticsState, onOpenJournal = {})
    }
}

@Preview(name = "Insights (loading)", widthDp = 412, heightDp = 600, showBackground = true)
@Composable
private fun AnalyticsLoadingPreview() {
    PreviewSurface {
        AnalyticsContent(state = previewLoadingAnalyticsState, onOpenJournal = {})
    }
}

@Preview(name = "Journal", widthDp = 412, heightDp = 1200, showBackground = true)
@Composable
private fun TradeListScreenPreview() {
    PreviewSurface {
        TradeListContent(state = previewTradesState)
    }
}

@Preview(name = "Journal (empty)", widthDp = 412, heightDp = 900, showBackground = true)
@Composable
private fun TradeListEmptyPreview() {
    PreviewSurface {
        TradeListContent(state = previewEmptyTradesState)
    }
}

@Preview(name = "Trade detail", widthDp = 412, heightDp = 1350, showBackground = true)
@Composable
private fun TradeDetailScreenPreview() {
    PreviewSurface {
        TradeDetailContent(state = previewDetailState)
    }
}

@Preview(name = "Trade detail (open)", widthDp = 412, heightDp = 1150, showBackground = true)
@Composable
private fun TradeDetailOpenPreview() {
    PreviewSurface {
        TradeDetailContent(state = previewOpenDetailState)
    }
}

@Preview(name = "Settings", widthDp = 412, heightDp = 1400, showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    PreviewSurface {
        SettingsContent(state = previewSettingsState)
    }
}

@Preview(name = "Trade editor", widthDp = 412, heightDp = 1800, showBackground = true)
@Composable
private fun TradeEditorScreenPreview() {
    PreviewSurface {
        TradeEditorContent(state = previewEditorState)
    }
}

@Preview(name = "Trade editor (errors)", widthDp = 412, heightDp = 1900, showBackground = true)
@Composable
private fun TradeEditorErrorsPreview() {
    PreviewSurface {
        TradeEditorContent(state = previewErrorEditorState)
    }
}

@Preview(name = "Sign in", widthDp = 412, heightDp = 1250, showBackground = true)
@Composable
private fun SignInScreenPreview() {
    PreviewSurface {
        SignInContent(
            isCreateAccount = false,
            displayName = "",
            email = "amael@ledgerline.app",
            password = "ledgerline",
            loading = false,
            error = null,
        )
    }
}

@Preview(name = "Sign in (create account)", widthDp = 412, heightDp = 1350, showBackground = true)
@Composable
private fun SignInCreateAccountPreview() {
    PreviewSurface {
        SignInContent(
            isCreateAccount = true,
            displayName = "Amael Tesfaye",
            email = "amael@ledgerline.app",
            password = "ledgerline",
            loading = false,
            error = "Google sign-in is not linked to this app yet (web client ID)",
        )
    }
}

@Preview(name = "Firebase setup", widthDp = 412, heightDp = 950, showBackground = true)
@Composable
private fun FirebaseSetupScreenPreview() {
    PreviewSurface {
        FirebaseSetupScreen(
            firebaseConfigured = false,
            webClientIdPresent = false,
            onGuest = {},
        )
    }
}
