package com.ledgerline.journal.ui.screens.home

import androidx.lifecycle.viewModelScope
import com.ledgerline.journal.breaks.LossBreakPreferences
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.data.repo.ProfileRepository
import com.ledgerline.journal.data.repo.TradeRepository
import com.ledgerline.journal.domain.*
import com.ledgerline.journal.ui.screens.JournalViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class DashboardPeriod(val label: String) { DAY("Day"), WEEK("Week"), MONTH("Month"), YEAR("Year"), ALL("All time") }

internal fun filterDashboardTrades(trades: List<Trade>, period: DashboardPeriod, today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): List<Trade> {
    val start = when (period) {
        DashboardPeriod.DAY -> today
        DashboardPeriod.WEEK -> today.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        DashboardPeriod.MONTH -> today.withDayOfMonth(1)
        DashboardPeriod.YEAR -> today.withDayOfYear(1)
        DashboardPeriod.ALL -> return trades
    }
    return trades.filter { trade ->
        val date = Instant.ofEpochMilli(trade.exitTime ?: trade.entryTime).atZone(zone).toLocalDate()
        !date.isBefore(start) && !date.isAfter(today)
    }
}

internal fun dashboardMistakeLosses(periodTrades: List<Trade>): List<MistakeLoss> = lossByMistake(periodTrades.filter { !it.isOpen }).take(3)

/** Kept for existing callers; the shared domain definition drives both screens. */
internal fun checklistCompletion(trades: List<Trade>): Pair<Int, Int> = com.ledgerline.journal.domain.checklistCompletion(trades)

internal data class DailySections(val risk: DailyRisk, val open: List<Trade>)
internal fun dailySections(trades: List<Trade>, limit: Double, today: LocalDate, zone: ZoneId) = DailySections(
    calculateDailyRisk(trades, limit, today, zone), trades.filter { it.isOpen }.sortedByDescending { it.entryTime },
)

internal data class DashboardSections(val daily: DailySections, val periodTrades: List<Trade>)
internal fun dashboardSections(trades: List<Trade>, limit: Double, period: DashboardPeriod, today: LocalDate, zone: ZoneId) =
    DashboardSections(dailySections(trades, limit, today, zone), filterDashboardTrades(trades, period, today, zone))

data class HomeUiState(
    val loading: Boolean = true,
    val period: DashboardPeriod = DashboardPeriod.ALL,
    val profile: UserProfile = UserProfile(),
    val stats: JournalStats = JournalStats(),
    val mistakeLosses: List<MistakeLoss> = emptyList(),
    val dailyRisk: DailyRisk = DailyRisk(0.0, 0.0, 0.0, DailyRiskLevel.DISABLED),
    val remaining: Double = 0.0,
    val riskProgress: Float = 0f,
    val openTrades: List<Trade> = emptyList(),
    val hasTrades: Boolean = false,
    val recent: List<Trade> = emptyList(),
    val planComplete: Int = 0,
    val planEligible: Int = 0,
    val winningDays: Int = 0,
    val averageLossMagnitude: Double = 0.0,
    val mistakeFractions: List<Float> = emptyList(),
    val date: LocalDate = LocalDate.now(),
    val lossBreak: LossBreak? = null,
    val initials: String = "",
    val prop: PropProgress? = null,
    val propTargetProgress: Float = 0f,
    val propLossProgress: Float = 0f,
    val currency: String = "USD",
    val hideAmounts: Boolean = false,
) { companion object { val Empty = HomeUiState() } }

class HomeViewModel(tradeRepository: TradeRepository, profileRepository: ProfileRepository, private val breakPreferences: LossBreakPreferences, private val breakOwner: String) : JournalViewModel(tradeRepository, profileRepository) {
    private val period = MutableStateFlow(DashboardPeriod.ALL)
    private val clock = MutableStateFlow(Instant.now())
    private val privacyOverride = MutableStateFlow<Boolean?>(null)
    private val _privacyBusy = MutableStateFlow(false)
    val privacyBusy = _privacyBusy.asStateFlow()
    private val _closeBusy = MutableStateFlow(false)
    val closeBusy = _closeBusy.asStateFlow()
    private val _closeError = MutableStateFlow<String?>(null)
    val closeError = _closeError.asStateFlow()
    private val _events = Channel<CloseTradeReceipt>(Channel.BUFFERED)
    val closeEvents = _events.receiveAsFlow()
    private val _privacyError = MutableStateFlow<String?>(null)
    val privacyError = _privacyError.asStateFlow()
    // Refreshed by the visible screen; no background timer is started by this ViewModel.
    fun refreshClock() { clock.value = Instant.now() }
    fun dismissLossBreak() {
        val now = Instant.now()
        val zone = ZoneId.systemDefault()
        val current = trades.value ?: return
        if (calculateLossBreak(current, breakPreferences.settings(), breakPreferences.dismissedIds(breakOwner, now.atZone(zone).toLocalDate()), now, zone) == null) return
        if (!breakPreferences.dismiss(breakOwner, now.atZone(zone).toLocalDate(), closedTradeIdsOnDate(current, now, zone))) {
            _privacyError.value = "Could not dismiss the break on this device."
        }
        clock.value = now
    }
    fun setPeriod(value: DashboardPeriod) { period.value = value }
    fun dismissPrivacyError() { _privacyError.value = null }
    fun setHidden(hidden: Boolean) {
        if (_privacyBusy.value) return
        _privacyBusy.value = true
        _privacyError.value = null
        // Hiding is immediate; revealing waits for the preference write to succeed.
        if (hidden) privacyOverride.value = true
        viewModelScope.launch {
            profileRepository.saveHideAmounts(hidden).fold(
                onSuccess = { privacyOverride.value = hidden },
                onFailure = { _privacyError.value = it.message ?: "Could not update privacy setting"; if (!hidden) privacyOverride.value = true },
            )
            _privacyBusy.value = false
            if (privacyOverride.value == hidden && profile.value?.hideAmounts == hidden) privacyOverride.value = null
            else if (_privacyError.value == null) {
                profile.filterNotNull().first { it.hideAmounts == hidden }
                if (privacyOverride.value == hidden) privacyOverride.value = null
            }
        }
    }
    fun clearCloseError() { _closeError.value = null }
    fun closeTrade(trade: Trade, input: CloseTradeInput) {
        if (_closeBusy.value) return
        _closeBusy.value = true; _closeError.value = null
        viewModelScope.launch {
            try {
                val latest = trades.value?.firstOrNull { it.id == trade.id }
                if (latest == null || !latest.isOpen) { _closeError.value = "Trade is no longer open."; return@launch }
                CloseTradeOperations(tradeRepository).close(latest, input).fold(
                    onSuccess = { _events.send(it) }, onFailure = { _closeError.value = it.message ?: "Could not close the trade" },
                )
            } finally { _closeBusy.value = false }
        }
    }

    // This uses all trades rather than the selected dashboard period. Date/zone changes and
    // repository snapshots recompute on Default; the 30-second clock alone does not.
    private val disciplineDate = clock.map { now ->
        val zone = ZoneId.systemDefault()
        now.atZone(zone).toLocalDate() to zone
    }.distinctUntilChanged()
    val disciplineStreak: StateFlow<DisciplineStreak?> = combine(trades, disciplineDate) { list, (today, zone) ->
        list?.let { calculateDisciplineStreak(it, today, zone) }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val visibleClock = combine(clock, breakPreferences.changes) { now, _ -> now }
    val uiState: StateFlow<HomeUiState> = combine(trades, profile, period, visibleClock, privacyOverride) { list, p, selected, now, privacy ->
        val safe = list.orEmpty(); val prof = p ?: UserProfile(); val zone = ZoneId.systemDefault(); val today = now.atZone(zone).toLocalDate()
        val sections = dashboardSections(safe, prof.dailyLossLimit, selected, today, zone)
        val filtered = sections.periodTrades
        val stats = statsFor(filtered, prof)
        val risk = sections.daily.risk
        val (complete, eligible) = checklistCompletion(filtered)
        val prop = propProgress(prof.startingBalance, prof.propCurrentBalance, prof.propMaxLoss, prof.propProfitTarget)
        val mistakes = dashboardMistakeLosses(filtered)
        val biggestMistake = mistakes.firstOrNull()?.loss ?: 0.0
        val fractions = mistakes.map { if (biggestMistake > 0.0) (it.loss / biggestMistake).coerceIn(0.0, 1.0).toFloat() else 0f }
        val name = prof.displayName.ifBlank { prof.email.substringBefore('@') }
        HomeUiState(
            loading = list == null || p == null, period = selected, profile = prof, stats = stats,
            mistakeLosses = mistakes, mistakeFractions = fractions, dailyRisk = risk,
            remaining = if (risk.level == DailyRiskLevel.DISABLED) 0.0 else (risk.limit - risk.loss).coerceAtLeast(0.0),
            riskProgress = if (risk.level == DailyRiskLevel.DISABLED) 0f else (risk.loss / risk.limit).coerceIn(0.0, 1.0).toFloat(),
            openTrades = sections.daily.open, hasTrades = safe.isNotEmpty(), recent = filtered.sortedByDescending { it.entryTime }.take(5),
            planComplete = complete, planEligible = eligible, winningDays = stats.daily.count { it.pnl > 0.0 }, averageLossMagnitude = kotlin.math.abs(stats.avgLoss), date = today,
            initials = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(2).mapNotNull { it.firstOrNull()?.uppercase() }.joinToString(""),
            prop = prop, propTargetProgress = if (prop == null) 0f else (prop.netChange / prof.propProfitTarget).coerceIn(0.0, 1.0).toFloat(),
            propLossProgress = if (prop == null) 0f else (prop.lossUsed / prof.propMaxLoss).coerceIn(0.0, 1.0).toFloat(),
            currency = prof.currency, hideAmounts = privacy ?: p?.hideAmounts ?: true,
            lossBreak = calculateLossBreak(safe, breakPreferences.settings(), breakPreferences.dismissedIds(breakOwner, today), now, zone),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Empty)
}
