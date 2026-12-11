package com.ledgerline.journal.ui.screens.calendar

import androidx.lifecycle.viewModelScope
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.data.repo.ProfileRepository
import com.ledgerline.journal.data.repo.TradeRepository
import com.ledgerline.journal.domain.MonthResult
import com.ledgerline.journal.domain.monthResult
import com.ledgerline.journal.domain.tradesByDay
import com.ledgerline.journal.ui.screens.JournalViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val loading: Boolean = true,
    val month: MonthResult = MonthResult.empty(YearMonth.now()),
    val days: Map<LocalDate, List<Trade>> = emptyMap(),
    val profile: UserProfile = UserProfile(),
    val currency: String = "USD",
) {
    val hideAmounts: Boolean get() = profile.hideAmounts
}

class CalendarViewModel(
    tradeRepository: TradeRepository,
    profileRepository: ProfileRepository,
) : JournalViewModel(tradeRepository, profileRepository) {

    private val shown = MutableStateFlow(YearMonth.now())

    val uiState: StateFlow<CalendarUiState> = combine(trades, profile, shown) { list, p, month ->
        val safeList = list.orEmpty()
        val prof = p ?: UserProfile()
        CalendarUiState(
            loading = list == null,
            month = monthResult(safeList, month),
            days = tradesByDay(safeList, month),
            profile = prof,
            currency = prof.currency,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarUiState())

    fun previousMonth() = shown.update { it.minusMonths(1) }

    fun nextMonth() = shown.update { it.plusMonths(1) }

    fun thisMonth() = shown.update { YearMonth.now() }
}
