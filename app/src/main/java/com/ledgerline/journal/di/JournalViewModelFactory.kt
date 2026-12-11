package com.ledgerline.journal.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.ledgerline.journal.ui.screens.analytics.AnalyticsViewModel
import com.ledgerline.journal.ui.screens.home.HomeViewModel
import com.ledgerline.journal.ui.screens.review.ReviewViewModel
import com.ledgerline.journal.ui.screens.settings.SettingsViewModel
import com.ledgerline.journal.ui.screens.trade.TradeDetailViewModel
import com.ledgerline.journal.ui.screens.trade.TradeEditorViewModel
import com.ledgerline.journal.ui.screens.trades.TradesViewModel

/**
 * Builds ViewModels from the app container. [tradeId] is only used by the editor/detail models,
 * which read it from the navigation arguments.
 */
class JournalViewModelFactory(
    private val container: AppContainer,
    private val tradeId: String? = null,
    private val guest: Boolean = false,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val trades = if (guest) container.localTrades else requireNotNull(container.tradeRepository) { "Firebase is not configured yet" }
        val profiles = if (guest) container.localProfile else requireNotNull(container.profileRepository) { "Firebase is not configured yet" }
        val reviews = if (guest) container.localReviews else requireNotNull(container.reviewRepository) { "Firebase is not configured yet" }

        val viewModel: ViewModel = when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> HomeViewModel(trades, profiles)
            modelClass.isAssignableFrom(TradesViewModel::class.java) -> TradesViewModel(trades, profiles)
            modelClass.isAssignableFrom(AnalyticsViewModel::class.java) -> AnalyticsViewModel(trades, profiles)
            modelClass.isAssignableFrom(ReviewViewModel::class.java) -> ReviewViewModel(trades, profiles, reviews)
            modelClass.isAssignableFrom(TradeEditorViewModel::class.java) ->
                TradeEditorViewModel(trades, profiles, tradeId)
            modelClass.isAssignableFrom(TradeDetailViewModel::class.java) ->
                TradeDetailViewModel(trades, profiles, tradeId)
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(
                    trades,
                    profiles,
                    if (guest) null else requireNotNull(container.authRepository),
                    container.googleDriveSyncRepository,
                )
            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
        return viewModel as T
    }
}
