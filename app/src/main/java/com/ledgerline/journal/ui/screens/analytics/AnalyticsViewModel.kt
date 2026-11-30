package com.ledgerline.journal.ui.screens.analytics

import androidx.lifecycle.viewModelScope
import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.data.repo.ProfileRepository
import com.ledgerline.journal.data.repo.TradeRepository
import com.ledgerline.journal.domain.JournalStats
import com.ledgerline.journal.ui.screens.JournalViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class AnalyticsUiState(
    val loading: Boolean = true,
    val stats: JournalStats = JournalStats(),
    val profile: UserProfile = UserProfile(),
    val currency: String = "USD",
) {
    companion object {
        val Empty = AnalyticsUiState()
    }
}

class AnalyticsViewModel(
    tradeRepository: TradeRepository,
    profileRepository: ProfileRepository,
) : JournalViewModel(tradeRepository, profileRepository) {

    val uiState: StateFlow<AnalyticsUiState> = combine(trades, profile) { list, p ->
        val safeList = list.orEmpty()
        val prof = p ?: UserProfile()
        AnalyticsUiState(
            loading = list == null,
            stats = statsFor(safeList, prof),
            profile = prof,
            currency = prof.currency,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalyticsUiState.Empty)
}
