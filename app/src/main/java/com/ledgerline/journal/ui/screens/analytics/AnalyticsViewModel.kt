package com.ledgerline.journal.ui.screens.analytics

import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.functions.FirebaseFunctions
import com.ledgerline.journal.domain.WeeklyReviewSummary
import com.ledgerline.journal.domain.weeklyReviewSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.ZoneId
import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.data.repo.ProfileRepository
import com.ledgerline.journal.data.repo.TradeRepository
import com.ledgerline.journal.domain.JournalStats
import com.ledgerline.journal.domain.HourPerformance
import com.ledgerline.journal.domain.MistakeLoss
import com.ledgerline.journal.domain.PlanComparison
import com.ledgerline.journal.domain.comparePlanResults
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
    val planComparison: PlanComparison = PlanComparison(),
    val profile: UserProfile = UserProfile(),
    val currency: String = "USD",
) {
    companion object {
        val Empty = AnalyticsUiState()
    }
}

data class AiReviewState(val preview: WeeklyReviewSummary? = null, val loading: Boolean = false, val output: String? = null, val error: String? = null)

class AnalyticsViewModel(
    tradeRepository: TradeRepository,
    profileRepository: ProfileRepository,
) : JournalViewModel(tradeRepository, profileRepository) {

    private val _aiReview = MutableStateFlow(AiReviewState())
    val aiReview = _aiReview.asStateFlow()

    fun previewWeeklyReview() {
        if (_aiReview.value.loading) return
        if (runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() == null) {
            _aiReview.value = AiReviewState(error = "Sign in to a configured Firebase account to use AI review.")
            return
        }
        val list = trades.value
        val currentProfile = profile.value
        if (list == null || currentProfile == null) { _aiReview.value = AiReviewState(error = "Journal is still loading. Try again."); return }
        val zone = ZoneId.systemDefault()
        val summary = runCatching { weeklyReviewSummary(list, currentProfile.currency, LocalDate.now(zone), zone) }.getOrElse {
            _aiReview.value = AiReviewState(error = "Could not calculate a valid summary from your journal.")
            return
        }
        if (summary.closed == 0) { _aiReview.value = AiReviewState(error = "No closed trades in the last seven days."); return }
        _aiReview.value = AiReviewState(preview = summary)
    }

    fun cancelWeeklyReview() { if (!_aiReview.value.loading) _aiReview.value = AiReviewState() }

    fun generateWeeklyReview() {
        val summary = _aiReview.value.preview ?: return
        if (_aiReview.value.loading) return
        _aiReview.update { it.copy(loading = true, error = null, output = null) }
        viewModelScope.launch {
            val result = runCatching {
                val response = FirebaseFunctions.getInstance("us-central1").getHttpsCallable("weeklyReview").call(summary.payload()).await().data as? Map<*, *>
                (response?.get("review") as? String)?.takeIf { it.isNotBlank() } ?: error("No review was returned.")
            }
            _aiReview.update { state -> state.copy(loading = false, output = result.getOrNull(), error = result.exceptionOrNull()?.message) }
        }
    }

    val uiState: StateFlow<AnalyticsUiState> = combine(trades, profile) { list, p ->
        val safeList = list.orEmpty()
        val prof = p ?: UserProfile()
        AnalyticsUiState(
            loading = list == null,
            stats = statsFor(safeList, prof),
            hours = performanceByEntryHour(safeList, java.time.ZoneId.systemDefault()),
            mistakeLosses = lossByMistake(safeList),
            planComparison = comparePlanResults(safeList),
            profile = prof,
            currency = prof.currency,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalyticsUiState.Empty)
}
