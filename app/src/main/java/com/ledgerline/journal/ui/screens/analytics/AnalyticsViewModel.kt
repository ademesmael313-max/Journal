package com.ledgerline.journal.ui.screens.analytics

import androidx.lifecycle.viewModelScope
import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.data.repo.ProfileRepository
import com.ledgerline.journal.data.repo.TradeRepository
import com.ledgerline.journal.domain.JournalStats
import com.ledgerline.journal.domain.HourPerformance
import com.ledgerline.journal.domain.MistakeLoss
import com.ledgerline.journal.domain.performanceByEntryHour
import com.ledgerline.journal.domain.lossByMistake
import com.ledgerline.journal.ui.screens.JournalViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class AnalyticsUiState(
    val loading: Boolean = true,
    val stats: JournalStats = JournalStats(),
    val hours: List<HourPerformance> = emptyList(),
    val mistakeLosses: List<MistakeLoss> = emptyList(),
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
            hours = performanceByEntryHour(safeList, java.time.ZoneId.systemDefault()),
            mistakeLosses = lossByMistake(safeList),
            profile = prof,
            currency = prof.currency,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalyticsUiState.Empty)
}
