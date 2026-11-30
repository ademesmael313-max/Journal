package com.ledgerline.journal.ui.screens.home

import androidx.lifecycle.viewModelScope
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.data.repo.ProfileRepository
import com.ledgerline.journal.data.repo.TradeRepository
import com.ledgerline.journal.domain.JournalStats
import com.ledgerline.journal.ui.screens.JournalViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val loading: Boolean = true,
    val profile: UserProfile = UserProfile(),
    val stats: JournalStats = JournalStats(),
    val recent: List<Trade> = emptyList(),
    val currency: String = "USD",
    val hideAmounts: Boolean = false,
) {
    companion object {
        val Empty = HomeUiState()
    }
}

class HomeViewModel(
    tradeRepository: TradeRepository,
    profileRepository: ProfileRepository,
) : JournalViewModel(tradeRepository, profileRepository) {

    val uiState: StateFlow<HomeUiState> = combine(trades, profile) { list, p ->
        val safeList = list.orEmpty()
        val prof = p ?: UserProfile()
        HomeUiState(
            loading = list == null,
            profile = prof,
            stats = statsFor(safeList, prof),
            recent = safeList.take(5),
            currency = prof.currency,
            hideAmounts = prof.hideAmounts,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Empty)
}
