package com.ledgerline.journal.ui.screens.trades

import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.ui.components.*
import com.ledgerline.journal.ui.screens.home.TradeRow
import com.ledgerline.journal.ui.screens.calendar.JournalCalendar
import com.ledgerline.journal.ui.theme.*
import com.ledgerline.journal.domain.displaySymbol
import com.ledgerline.journal.domain.pnl
import com.ledgerline.journal.util.Format
import com.ledgerline.journal.util.TimeUtils

private enum class JournalView { LIST, CARDS, CALENDAR }

@Composable
fun TradeListScreen(viewModel: TradesViewModel, onOpenTrade: (String) -> Unit, onNewTrade: () -> Unit, onOpenCalendarTrade: (String) -> Unit = onOpenTrade, tradeCardModifier: @Composable (String) -> Modifier = { Modifier }, openCalendarRequest: Int = 0, onCalendarRequestHandled: () -> Unit = {}) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val reviewSaving by viewModel.reviewSaving.collectAsStateWithLifecycle()
    val reviewMessage by viewModel.reviewMessage.collectAsStateWithLifecycle()
    val context = LocalContext.current
    reviewMessage?.let { message -> LaunchedEffect(message) { Toast.makeText(context, message, Toast.LENGTH_LONG).show(); viewModel.dismissReviewMessage() } }
    var selectedView by rememberSaveable { mutableStateOf(JournalView.LIST) }
    LaunchedEffect(openCalendarRequest) {
        if (openCalendarRequest > 0) {
            selectedView = JournalView.CALENDAR
            onCalendarRequestHandled()
        }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 100.dp, top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Eyebrow("YOUR RECORD", color = Signal); Text("The journal", style = MaterialTheme.typography.headlineMedium); Text("${state.shown} of ${state.total} trades", color = TextSecondary) }
        item { LedgerTextField(state.filters.query, viewModel::setQuery, "Search trades", placeholder = "Symbol, strategy, notes…") }
        item { Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { ResultFilter.entries.forEach { filter -> LedgerFilterChip(state.filters.result == filter, filter.label, { viewModel.setResult(filter) }) } } }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SortOrder.entries.forEach { sort ->
                    LedgerFilterChip(state.filters.sort == sort, sort.label, { viewModel.setSort(sort) })
                }
            }
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LedgerFilterChip(selectedView == JournalView.LIST, "List", { selectedView = JournalView.LIST })
                LedgerFilterChip(selectedView == JournalView.CARDS, "Cards", { selectedView = JournalView.CARDS })
                LedgerFilterChip(selectedView == JournalView.CALENDAR, "Calendar", { selectedView = JournalView.CALENDAR })
                TextButton(onClick = onNewTrade) { Text("+ Add trade") }
            }
        }
        if (state.loading) item { CircularProgressIndicator() }
        if (!state.loading && selectedView == JournalView.CALENDAR) item { JournalCalendar(state.groups.flatMap { it.trades }, state.currency, state.hideAmounts, onOpenCalendarTrade, state.dailyWentWell, state.dailyImprove, state.profileReady, reviewSaving, viewModel::saveReview) }
        if (selectedView != JournalView.CALENDAR && !state.loading && state.shown == 0) item { LedgerCard { Text("Nothing here yet.", style = MaterialTheme.typography.titleMedium); Text("Add a trade or adjust your filters.", color = TextSecondary); TextButton(onClick = onNewTrade) { Text("New trade →") } } }
        if (selectedView != JournalView.CALENDAR) state.groups.forEach { group ->
            item(key = "group:${group.header}") { Eyebrow(group.header) }
            items(group.trades, key = { "trade:${it.id}" }) { trade ->
                Box(Modifier.animateItem()) {
                if (selectedView == JournalView.CARDS) {
                    TradeRow(trade, state.currency, state.hideAmounts, modifier = tradeCardModifier(trade.id)) { onOpenTrade(trade.id) }
                } else {
                    LedgerCard(
                        modifier = tradeCardModifier(trade.id).fillMaxWidth().semantics(mergeDescendants = true) { role = Role.Button },
                        onClick = { onOpenTrade(trade.id) },
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(trade.displaySymbol, style = MaterialTheme.typography.titleMedium)
                                Text("${trade.side.label} · ${TimeUtils.formatDateTime(trade.entryTime)}", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                                Text("Entry ${Format.price(trade.entryPrice)} · Exit ${trade.exitPrice?.let { Format.price(it) } ?: "—"}", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                            }
                            Box(
                                modifier = Modifier.widthIn(min = 64.dp).heightIn(min = 40.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (trade.isOpen) "Open" else if (state.hideAmounts) "••••" else Format.moneySigned(trade.pnl, state.currency),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
                }
            }
        }
    }
}
