package com.ledgerline.journal.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ledgerline.journal.data.demo.DemoTrades
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.data.repo.ProfileRepository
import com.ledgerline.journal.data.repo.TradeRepository
import com.ledgerline.journal.domain.JournalStats
import com.ledgerline.journal.domain.computeStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Shared plumbing for every screen: one live trade list, one live profile, a helper that turns
 * them into statistics, and a one-shot notice channel for "demo trades added" style messages.
 */
abstract class JournalViewModel(
    protected val tradeRepository: TradeRepository,
    protected val profileRepository: ProfileRepository,
) : ViewModel() {

    /** `null` until Firestore delivers the first snapshot. */
    val trades: StateFlow<List<Trade>?> = tradeRepository.observeTrades()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val profile: StateFlow<UserProfile?> = profileRepository.observeProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Profile with safe defaults, usable before the document lands. */
    val effectiveProfile: UserProfile get() = profile.value ?: UserProfile()

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    protected fun statsFor(list: List<Trade>, p: UserProfile): JournalStats =
        computeStats(list, p.startingBalance)

    /** Fills an empty journal with realistic sample trades. */
    fun loadDemoTrades() {
        val p = effectiveProfile
        viewModelScope.launch {
            tradeRepository.insertAll(DemoTrades.build(accountSize = p.startingBalance, riskPercent = p.riskPercent))
                .fold(
                    onSuccess = { count -> _notice.value = "Added $count demo trades" },
                    onFailure = { e -> _notice.value = e.message ?: "Could not add demo trades" },
                )
        }
    }

    fun dismissNotice() {
        _notice.value = null
    }
}
