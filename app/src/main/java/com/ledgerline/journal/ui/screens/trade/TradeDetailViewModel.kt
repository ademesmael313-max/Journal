package com.ledgerline.journal.ui.screens.trade

import androidx.lifecycle.viewModelScope
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.data.repo.ProfileRepository
import com.ledgerline.journal.data.repo.TradeRepository
import com.ledgerline.journal.domain.CloseTradeInput
import com.ledgerline.journal.domain.CloseTradeOperations
import com.ledgerline.journal.domain.CloseTradeReceipt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.ledgerline.journal.ui.screens.JournalViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TradeDetailUiState(
    val loading: Boolean = true,
    val trade: Trade? = null,
    val notFound: Boolean = false,
    val profile: UserProfile = UserProfile(),
    val currency: String = "USD",
    val hideAmounts: Boolean = true,
) {
    companion object {
        val Empty = TradeDetailUiState()
    }
}

sealed interface DetailEvent {
    data class Deleted(val trade: Trade) : DetailEvent
    data class Duplicated(val newId: String) : DetailEvent
    data class Closed(val receipt: CloseTradeReceipt) : DetailEvent
    data class Error(val message: String) : DetailEvent
}

class TradeDetailViewModel(
    tradeRepository: TradeRepository,
    profileRepository: ProfileRepository,
    private val tradeId: String?,
) : JournalViewModel(tradeRepository, profileRepository) {

    private val _events = Channel<DetailEvent>(Channel.BUFFERED)
    val events: Flow<DetailEvent> = _events.receiveAsFlow()

    private val _closing = MutableStateFlow(false)
    val closing = _closing.asStateFlow()
    private val _closeError = MutableStateFlow<String?>(null)
    val closeError = _closeError.asStateFlow()

    fun clearCloseError() { _closeError.value = null }

    fun closeTrade(input: CloseTradeInput) {
        if (_closing.value) return
        val trade = uiState.value.trade ?: return
        _closing.value = true
        _closeError.value = null
        viewModelScope.launch {
            try {
                CloseTradeOperations(tradeRepository).close(trade, input).fold(
                    onSuccess = { receipt ->
                        _events.send(DetailEvent.Closed(receipt))
                        // Keep the guard in place until the observed open version disappears.
                        trades.filterNotNull().first { list -> list.none { it.id == receipt.before.id && it.isOpen } }
                    },
                    onFailure = { _closeError.value = it.message ?: "Could not close the trade" },
                )
            } finally {
                _closing.value = false
            }
        }
    }

    val uiState: StateFlow<TradeDetailUiState> = combine(trades, profile) { list, p ->
        val all = list.orEmpty()
        val trade = tradeId?.let { id -> all.firstOrNull { it.id == id } }
        val prof = p ?: UserProfile()
        TradeDetailUiState(
            loading = list == null,
            trade = trade,
            notFound = list != null && trade == null,
            profile = prof,
            currency = prof.currency,
            hideAmounts = p?.hideAmounts ?: true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TradeDetailUiState.Empty)

    fun delete() {
        val trade = uiState.value.trade ?: return
        viewModelScope.launch {
            tradeRepository.delete(trade.id).fold(
                onSuccess = { _events.send(DetailEvent.Deleted(trade)) },
                onFailure = { e -> _events.send(DetailEvent.Error(e.message ?: "Could not delete the trade")) },
            )
        }
    }

    /** Saves an open copy of this trade — handy for re-running the same setup. */
    fun duplicate() {
        val trade = uiState.value.trade ?: return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val copy = trade.copy(
                id = "",
                exitPrice = null,
                exitTime = null,
                brokerNetPnl = null,
                checklistCompleted = emptyList(),
                entryTime = now,
                notes = "",
                createdAt = now,
                updatedAt = now,
            )
            tradeRepository.save(copy).fold(
                onSuccess = { id -> _events.send(DetailEvent.Duplicated(id)) },
                onFailure = { e -> _events.send(DetailEvent.Error(e.message ?: "Could not duplicate the trade")) },
            )
        }
    }
}
