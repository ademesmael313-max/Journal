package com.ledgerline.journal.ui.screens.trades

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.ui.components.*
import com.ledgerline.journal.ui.screens.home.TradeRow
import com.ledgerline.journal.ui.theme.*

@Composable
fun TradeListScreen(viewModel: TradesViewModel, onOpenTrade: (String) -> Unit, onNewTrade: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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
        if (state.loading) item { CircularProgressIndicator() }
        if (!state.loading && state.shown == 0) item { LedgerCard { Text("Nothing here yet.", style = MaterialTheme.typography.titleMedium); Text("Add a trade or adjust your filters.", color = TextSecondary); TextButton(onClick = onNewTrade) { Text("New trade →") } } }
        state.groups.forEach { group ->
            item { Eyebrow(group.header) }
            items(group.trades, key = { it.id }) { trade -> TradeRow(trade, state.currency, state.hideAmounts) { onOpenTrade(trade.id) } }
        }
    }
}
