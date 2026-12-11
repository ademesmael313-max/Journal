package com.ledgerline.journal.ui.screens.review

import androidx.lifecycle.viewModelScope
import com.ledgerline.journal.data.model.DailyReview
import com.ledgerline.journal.data.model.DayGrade
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.data.repo.ProfileRepository
import com.ledgerline.journal.data.repo.ReviewRepository
import com.ledgerline.journal.data.repo.TradeRepository
import com.ledgerline.journal.domain.computeStats
import com.ledgerline.journal.domain.isClosed
import com.ledgerline.journal.ui.screens.JournalViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class ReviewUiState(
    val loading: Boolean = true,
    val date: LocalDate = LocalDate.now(),
    val review: DailyReview = DailyReview(),
    val profile: UserProfile = UserProfile(),
    val currency: String = "USD",
    val monthPnl: Double = 0.0,
    val monthTrades: Int = 0,
    val monthWinRate: Float = 0f,
    val saving: Boolean = false,
    val savingGoals: Boolean = false,
) {
    val hideAmounts: Boolean get() = profile.hideAmounts
    val pnlGoalProgress: Float
        get() = if (profile.monthlyPnlGoal <= 0.0) 0f
        else (monthPnl / profile.monthlyPnlGoal).toFloat().coerceIn(0f, 1f)
    val winRateGoalProgress: Float
        get() = if (profile.winRateGoal <= 0f) 0f
        else (monthWinRate / profile.winRateGoal).coerceIn(0f, 1f)
    val hasGoals: Boolean get() = profile.monthlyPnlGoal > 0.0 || profile.winRateGoal > 0f
}

sealed interface ReviewEvent {
    data object Saved : ReviewEvent
    data object GoalsSaved : ReviewEvent
    data class Error(val message: String) : ReviewEvent
}

class ReviewViewModel(
    tradeRepository: TradeRepository,
    profileRepository: ProfileRepository,
    private val reviewRepository: ReviewRepository,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : JournalViewModel(tradeRepository, profileRepository) {

    /** The copy being edited. It fills from today's stored review once, then the user owns it. */
    private val draft = MutableStateFlow<DailyReview?>(null)
    private val saving = MutableStateFlow(false)
    private val savingGoals = MutableStateFlow(false)

    private val _events = Channel<ReviewEvent>(Channel.BUFFERED)
    val events: Flow<ReviewEvent> = _events.receiveAsFlow()

    private val today: LocalDate get() = LocalDate.now(zone)

    init {
        viewModelScope.launch {
            reviewRepository.observeReviews().filterNotNull().collect { list ->
                val stored = list.firstOrNull { it.date == today.toString() }
                draft.update { current -> current ?: stored ?: DailyReview(date = today.toString()) }
            }
        }
    }

    val uiState: StateFlow<ReviewUiState> = combine(trades, profile, draft, saving, savingGoals) { list, p, draftReview, isSaving, goalsSaving ->
        val safeList = list.orEmpty()
        val prof = p ?: UserProfile()
        val month = YearMonth.from(today)
        val monthTrades = safeList.filter { it.isClosed && inMonth(it, month) }
        val monthStats = computeStats(monthTrades, prof.startingBalance)
        ReviewUiState(
            loading = list == null || draftReview == null,
            date = today,
            review = draftReview ?: DailyReview(date = today.toString()),
            profile = prof,
            currency = prof.currency,
            monthPnl = monthStats.netPnl,
            monthTrades = monthStats.closedTrades,
            monthWinRate = monthStats.winRate,
            saving = isSaving,
            savingGoals = goalsSaving,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReviewUiState())

    private fun inMonth(trade: Trade, month: YearMonth): Boolean {
        val millis = trade.exitTime ?: trade.entryTime
        return YearMonth.from(Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()) == month
    }

    fun setGrade(grade: DayGrade?) = updateDraft { it.copy(grade = if (it.grade == grade) null else grade) }

    fun setLessons(value: String) = updateDraft { it.copy(lessons = value) }

    fun setMood(value: String) = updateDraft { it.copy(mood = value) }

    fun setTomorrowFocus(value: String) = updateDraft { it.copy(tomorrowFocus = value) }

    private fun updateDraft(transform: (DailyReview) -> DailyReview) {
        val current = draft.value ?: DailyReview(date = today.toString())
        draft.value = transform(current).copy(date = today.toString())
    }

    fun save() {
        val current = draft.value ?: return
        val review = current.copy(
            date = today.toString(),
            lessons = current.lessons.trim(),
            mood = current.mood.trim(),
            tomorrowFocus = current.tomorrowFocus.trim(),
        )
        if (saving.value) return
        saving.value = true
        viewModelScope.launch {
            reviewRepository.save(review).fold(
                onSuccess = {
                    draft.value = review
                    saving.value = false
                    _events.send(ReviewEvent.Saved)
                },
                onFailure = { e ->
                    saving.value = false
                    _events.send(ReviewEvent.Error(e.message ?: "Could not save the review"))
                },
            )
        }
    }

    fun saveGoals(pnlText: String, winRateText: String) {
        if (savingGoals.value) return
        val pnl = pnlText.toDoubleOrNull()?.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
        val win = winRateText.toDoubleOrNull()?.takeIf { it.isFinite() }?.coerceIn(0.0, 100.0)?.toFloat() ?: 0f
        savingGoals.value = true
        viewModelScope.launch {
            profileRepository.save(effectiveProfile.copy(monthlyPnlGoal = pnl, winRateGoal = win)).fold(
                onSuccess = {
                    savingGoals.value = false
                    _events.send(ReviewEvent.GoalsSaved)
                },
                onFailure = { e ->
                    savingGoals.value = false
                    _events.send(ReviewEvent.Error(e.message ?: "Could not save the goals"))
                },
            )
        }
    }
}
