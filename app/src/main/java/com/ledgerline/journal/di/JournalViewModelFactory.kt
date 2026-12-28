package com.ledgerline.journal.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import com.ledgerline.journal.ui.screens.analytics.AnalyticsViewModel
import com.ledgerline.journal.ui.screens.home.HomeViewModel
import com.ledgerline.journal.ui.screens.playbook.PlaybookViewModel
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

    override fun <T : ViewModel> create(modelClass: Class<T>): T = createModel(modelClass, SavedStateHandle())

    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
        createModel(modelClass, if (modelClass.isAssignableFrom(TradeEditorViewModel::class.java) || modelClass.isAssignableFrom(TradesViewModel::class.java)) extras.createSavedStateHandle() else SavedStateHandle())

    @Suppress("UNCHECKED_CAST")
    private fun <T : ViewModel> createModel(modelClass: Class<T>, savedState: SavedStateHandle): T {
        val trades = if (guest) container.localTrades else requireNotNull(container.tradeRepository) { "Firebase is not configured yet" }
        val profiles = if (guest) container.localProfile else requireNotNull(container.profileRepository) { "Firebase is not configured yet" }
        val breakOwner = if (guest) "guest" else "uid:${container.authRepository?.currentUser()?.uid.orEmpty()}"

        val viewModel: ViewModel = when {
            modelClass.isAssignableFrom(PlaybookViewModel::class.java) -> PlaybookViewModel(profiles)
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> HomeViewModel(trades, profiles, container.lossBreakPreferences, breakOwner)
            modelClass.isAssignableFrom(TradesViewModel::class.java) -> TradesViewModel(trades, profiles, savedState)
            modelClass.isAssignableFrom(AnalyticsViewModel::class.java) -> AnalyticsViewModel(trades, profiles)
            modelClass.isAssignableFrom(TradeEditorViewModel::class.java) ->
                TradeEditorViewModel(trades, profiles, tradeId, savedState, container.lossBreakPreferences, breakOwner)
            modelClass.isAssignableFrom(TradeDetailViewModel::class.java) ->
                TradeDetailViewModel(trades, profiles, tradeId)
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(
                    trades,
                    profiles,
                    if (guest) null else requireNotNull(container.authRepository),
                    container.googleDriveSyncRepository,
                    container.notionSyncRepository,
                )
            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
        return viewModel as T
    }
}
