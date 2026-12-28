package com.ledgerline.journal.ui.screens.trades

import androidx.lifecycle.viewModelScope
import androidx.lifecycle.SavedStateHandle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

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
    val activeCount: Int get() = (if (result != ResultFilter.ALL) 1 else 0) + symbols.size + strategies.size + sessions.size
    val isActive: Boolean
        get() = query.isNotBlank() ||
            result != ResultFilter.ALL ||
            symbols.isNotEmpty() ||
            strategies.isNotEmpty() ||
            sessions.isNotEmpty()
}

data class TradeGroup(val date: LocalDate, val trades: List<Trade>)

internal fun matchesQuery(t: Trade, query: String): Boolean {
    if (query.isBlank()) return true
    val q = query.trim()
    return t.displaySymbol.contains(q, ignoreCase = true) || t.strategy.contains(q, ignoreCase = true) ||
        t.setup.contains(q, ignoreCase = true) || t.notes.contains(q, ignoreCase = true) ||
        t.tags.any { it.contains(q, ignoreCase = true) } || t.timeframe.equals(q, ignoreCase = true)
}

internal fun matchesResult(t: Trade, result: ResultFilter): Boolean = when (result) {
    ResultFilter.ALL -> true
    ResultFilter.WINS -> t.isClosed && t.result == Outcome.WIN
    ResultFilter.LOSSES -> t.isClosed && t.result == Outcome.LOSS
    ResultFilter.OPEN -> t.isOpen
    ResultFilter.OFF_PLAN -> !t.followedPlan
}

internal fun filterAndSortTrades(trades: List<Trade>, f: TradeFilters): List<Trade> {
    val filtered = trades.filter { t ->
        matchesQuery(t, f.query) && matchesResult(t, f.result) &&
            (f.symbols.isEmpty() || t.displaySymbol in f.symbols) &&
            (f.strategies.isEmpty() || t.strategy in f.strategies) &&
            (f.sessions.isEmpty() || t.session in f.sessions)
    }
    return when (f.sort) {
        SortOrder.NEWEST -> filtered.sortedByDescending { it.entryTime }
        SortOrder.OLDEST -> filtered.sortedBy { it.entryTime }
        SortOrder.BEST -> filtered.sortedByDescending { it.pnl }
        SortOrder.WORST -> filtered.sortedBy { it.pnl }
    }
}

/** Call on date-sorted trades; actual dates, not localized header text, identify groups. */
internal fun groupTradesByDate(trades: List<Trade>, zone: ZoneId = ZoneId.systemDefault()): List<TradeGroup> =
    trades.groupBy { Instant.ofEpochMilli(it.entryTime).atZone(zone).toLocalDate() }
        .map { (date, rows) -> TradeGroup(date, rows) }

data class TradesUiState(
    val loading: Boolean = true,
    val filters: TradeFilters = TradeFilters(),
    val groups: List<TradeGroup> = emptyList(),
    val sortedTrades: List<Trade> = emptyList(),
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
    private val savedState: SavedStateHandle = SavedStateHandle(),
) : JournalViewModel(tradeRepository, profileRepository) {

    private val filters = MutableStateFlow(TradeFilters(
        query = savedState["query"] ?: "",
        result = enumValues<ResultFilter>().firstOrNull { it.name == savedState.get<String>("result") } ?: ResultFilter.ALL,
        symbols = savedState.get<ArrayList<String>>("symbols")?.toSet().orEmpty(),
        strategies = savedState.get<ArrayList<String>>("strategies")?.toSet().orEmpty(),
        sessions = savedState.get<ArrayList<String>>("sessions")?.mapNotNull { name -> TradeSession.entries.firstOrNull { it.name == name } }?.toSet().orEmpty(),
        sort = enumValues<SortOrder>().firstOrNull { it.name == savedState.get<String>("sort") } ?: SortOrder.NEWEST,
    ))

    private fun changeFilters(transform: (TradeFilters) -> TradeFilters) {
        val next = transform(filters.value)
        savedState["query"] = next.query
        savedState["result"] = next.result.name
        savedState["symbols"] = ArrayList(next.symbols)
        savedState["strategies"] = ArrayList(next.strategies)
        savedState["sessions"] = ArrayList(next.sessions.map { it.name })
        savedState["sort"] = next.sort.name
        filters.value = next
    }

    val uiState: StateFlow<TradesUiState> = combine(
        combine(trades, profile) { list, p -> list to p },
        filters,
    ) { (list, p), f ->
        val all = list.orEmpty()
        val prof: UserProfile = p ?: UserProfile()

        val sorted = filterAndSortTrades(all, f)
        val groups = if (f.sort == SortOrder.NEWEST || f.sort == SortOrder.OLDEST) groupTradesByDate(sorted) else emptyList()

        TradesUiState(
            loading = list == null,
            filters = f,
            groups = groups,
            sortedTrades = sorted,
            shown = sorted.size,
            total = all.size,
            netPnl = sorted.sumOf { it.pnl },
            wins = sorted.count { it.result == Outcome.WIN },
            losses = sorted.count { it.result == Outcome.LOSS },
            symbols = all.map { it.displaySymbol }.distinct().sorted(),
            strategies = all.map { it.strategy }.filter { it.isNotBlank() }.distinct().sorted(),
            currency = prof.currency,
            hideAmounts = p?.hideAmounts ?: true,
            dailyWentWell = prof.dailyWentWell,
            dailyImprove = prof.dailyImprove,
            profileReady = p != null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TradesUiState.Empty)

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

    fun setQuery(query: String) = changeFilters { it.copy(query = query) }
    fun applyFilters(draft: TradeFilters) = changeFilters { draft.copy(query = it.query) }
    fun removeResult() = changeFilters { it.copy(result = ResultFilter.ALL) }
    fun removeSymbol(symbol: String) = changeFilters { it.copy(symbols = it.symbols - symbol) }
    fun removeStrategy(strategy: String) = changeFilters { it.copy(strategies = it.strategies - strategy) }
    fun removeSession(session: TradeSession) = changeFilters { it.copy(sessions = it.sessions - session) }
    fun clearFilters() = changeFilters { TradeFilters(sort = it.sort) }
}
