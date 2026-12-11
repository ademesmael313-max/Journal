package com.ledgerline.journal.ui.screens.trades

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import com.ledgerline.journal.data.model.Outcome
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.TradeSession
import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.data.repo.ProfileRepository
import com.ledgerline.journal.data.repo.TradeRepository
import com.ledgerline.journal.domain.displaySymbol
import com.ledgerline.journal.domain.isClosed
import com.ledgerline.journal.domain.pnl
import com.ledgerline.journal.domain.result
import com.ledgerline.journal.ui.screens.JournalViewModel
import com.ledgerline.journal.util.TimeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

enum class ResultFilter(val label: String) {
    ALL("All"),
    WINS("Wins"),
    LOSSES("Losses"),
    OPEN("Open"),
    OFF_PLAN("Off plan"),
}

enum class SortOrder(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    BEST("Best P&L"),
    WORST("Worst P&L"),
}

data class TradeFilters(
    val query: String = "",
    val result: ResultFilter = ResultFilter.ALL,
    val symbols: Set<String> = emptySet(),
    val strategies: Set<String> = emptySet(),
    val sessions: Set<TradeSession> = emptySet(),
    val sort: SortOrder = SortOrder.NEWEST,
) {
    val isActive: Boolean
        get() = query.isNotBlank() ||
            result != ResultFilter.ALL ||
            symbols.isNotEmpty() ||
            strategies.isNotEmpty() ||
            sessions.isNotEmpty()
}

data class TradeGroup(val header: String, val dayMillis: Long, val trades: List<Trade>)

data class TradesUiState(
    val loading: Boolean = true,
    val filters: TradeFilters = TradeFilters(),
    val groups: List<TradeGroup> = emptyList(),
    val shown: Int = 0,
    val total: Int = 0,
    val netPnl: Double = 0.0,
    val wins: Int = 0,
    val losses: Int = 0,
    val symbols: List<String> = emptyList(),
    val strategies: List<String> = emptyList(),
    val currency: String = "USD",
    val hideAmounts: Boolean = false,
    val dailyWentWell: Map<String, String> = emptyMap(),
    val dailyImprove: Map<String, String> = emptyMap(),
    val profileReady: Boolean = false,
) {
    companion object {
        val Empty = TradesUiState()
    }
}

class TradesViewModel(
    tradeRepository: TradeRepository,
    profileRepository: ProfileRepository,
) : JournalViewModel(tradeRepository, profileRepository) {

    private val filters = MutableStateFlow(TradeFilters())

    val uiState: StateFlow<TradesUiState> = combine(
        combine(trades, profile) { list, p -> list to p },
        filters,
    ) { (list, p), f ->
        val all = list.orEmpty()
        val prof: UserProfile = p ?: UserProfile()

        val filtered = all.asSequence()
            .filter { matchesQuery(it, f.query) }
            .filter { matchesResult(it, f.result) }
            .filter { f.symbols.isEmpty() || it.displaySymbol in f.symbols }
            .filter { f.strategies.isEmpty() || it.strategy in f.strategies }
            .filter { f.sessions.isEmpty() || it.session in f.sessions }
            .toList()

        val sorted = when (f.sort) {
            SortOrder.NEWEST -> filtered.sortedByDescending { it.entryTime }
            SortOrder.OLDEST -> filtered.sortedBy { it.entryTime }
            SortOrder.BEST -> filtered.sortedByDescending { it.pnl }
            SortOrder.WORST -> filtered.sortedBy { it.pnl }
        }

        val groups = sorted
            .groupBy { TimeUtils.dayHeader(it.entryTime) }
            .map { (header, list) -> TradeGroup(header, list.first().entryTime, list) }

        TradesUiState(
            loading = list == null,
            filters = f,
            groups = groups,
            shown = sorted.size,
            total = all.size,
            netPnl = sorted.sumOf { it.pnl },
            wins = sorted.count { it.result == Outcome.WIN },
            losses = sorted.count { it.result == Outcome.LOSS },
            symbols = all.map { it.displaySymbol }.distinct().sorted(),
            strategies = all.map { it.strategy }.filter { it.isNotBlank() }.distinct().sorted(),
            currency = prof.currency,
            hideAmounts = prof.hideAmounts,
            dailyWentWell = prof.dailyWentWell,
            dailyImprove = prof.dailyImprove,
            profileReady = p != null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TradesUiState.Empty)

    private fun matchesQuery(t: Trade, query: String): Boolean {
        if (query.isBlank()) return true
        val q = query.trim()
        return t.displaySymbol.contains(q, ignoreCase = true) ||
            t.strategy.contains(q, ignoreCase = true) ||
            t.setup.contains(q, ignoreCase = true) ||
            t.notes.contains(q, ignoreCase = true) ||
            t.tags.any { it.contains(q, ignoreCase = true) } ||
            t.timeframe.equals(q, ignoreCase = true)
    }

    private fun matchesResult(t: Trade, result: ResultFilter): Boolean = when (result) {
        ResultFilter.ALL -> true
        ResultFilter.WINS -> t.isClosed && t.result == Outcome.WIN
        ResultFilter.LOSSES -> t.isClosed && t.result == Outcome.LOSS
        ResultFilter.OPEN -> t.isOpen
        ResultFilter.OFF_PLAN -> !t.followedPlan
    }

    private val _reviewSaving = MutableStateFlow(false)
    val reviewSaving: StateFlow<Boolean> = _reviewSaving
    private val _reviewMessage = MutableStateFlow<String?>(null)
    val reviewMessage: StateFlow<String?> = _reviewMessage

    fun dismissReviewMessage() { _reviewMessage.value = null }

    fun saveReview(date: java.time.LocalDate, wentWell: String, improve: String) {
        if (_reviewSaving.value || profile.value == null) return
        _reviewSaving.value = true
        viewModelScope.launch {
            profileRepository.saveDailyReview(date.toString(), wentWell.trim(), improve.trim()).fold(
                onSuccess = { _reviewMessage.value = "Daily review saved" },
                onFailure = { _reviewMessage.value = it.message ?: "Could not save daily review" },
            )
            _reviewSaving.value = false
        }
    }

    /* ------------------------------ filter actions ------------------------------ */

    fun setQuery(query: String) = filters.update { it.copy(query = query) }

    fun setResult(result: ResultFilter) = filters.update { it.copy(result = result) }

    fun setSort(sort: SortOrder) = filters.update { it.copy(sort = sort) }

    fun toggleSymbol(symbol: String) = filters.update {
        val next = if (symbol in it.symbols) it.symbols - symbol else it.symbols + symbol
        it.copy(symbols = next)
    }

    fun toggleStrategy(strategy: String) = filters.update {
        val next = if (strategy in it.strategies) it.strategies - strategy else it.strategies + strategy
        it.copy(strategies = next)
    }

    fun toggleSession(session: TradeSession) = filters.update {
        val next = if (session in it.sessions) it.sessions - session else it.sessions + session
        it.copy(sessions = next)
    }

    fun clearFilters() = filters.update { TradeFilters(sort = it.sort) }
}
