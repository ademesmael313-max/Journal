package com.ledgerline.journal.ui.screens.home

import androidx.lifecycle.viewModelScope
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.data.repo.ProfileRepository
import com.ledgerline.journal.data.repo.TradeRepository
import com.ledgerline.journal.domain.JournalStats
import com.ledgerline.journal.ui.screens.JournalViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class DashboardPeriod(val label: String) {
    DAY("Day"), WEEK("Week"), MONTH("Month"), YEAR("Year"), ALL("All time"),
}

internal fun filterDashboardTrades(trades: List<Trade>, period: DashboardPeriod, today: java.time.LocalDate = java.time.LocalDate.now()): List<Trade> {
    val start = when (period) {
        DashboardPeriod.DAY -> today
        DashboardPeriod.WEEK -> today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        DashboardPeriod.MONTH -> today.withDayOfMonth(1)
        DashboardPeriod.YEAR -> today.withDayOfYear(1)
        DashboardPeriod.ALL -> return trades
    }
    val zone = java.time.ZoneId.systemDefault()
    return trades.filter { trade ->
        val date = java.time.Instant.ofEpochMilli(trade.exitTime ?: trade.entryTime).atZone(zone).toLocalDate()
        !date.isBefore(start) && !date.isAfter(today)
    }
}

data class HomeUiState(
    val loading: Boolean = true,
    val period: DashboardPeriod = DashboardPeriod.ALL,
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

    private val period = MutableStateFlow(DashboardPeriod.ALL)

    fun setPeriod(value: DashboardPeriod) { period.value = value }

    val uiState: StateFlow<HomeUiState> = combine(trades, profile, period) { list, p, selected ->
        val safeList = list.orEmpty()
        val prof = p ?: UserProfile()
        val filtered = filterDashboardTrades(safeList, selected)
        HomeUiState(
            loading = list == null,
            period = selected,
            profile = prof,
            stats = statsFor(filtered, prof),
            recent = filtered.sortedByDescending { it.entryTime }.take(5),
            currency = prof.currency,
            hideAmounts = prof.hideAmounts,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Empty)
}
