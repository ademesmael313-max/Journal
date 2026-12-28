package com.ledgerline.journal.ui.screens.trades

import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.TradeSession
import com.ledgerline.journal.domain.displaySymbol
import com.ledgerline.journal.domain.pnl
import com.ledgerline.journal.ui.components.*
import com.ledgerline.journal.ui.screens.calendar.JournalCalendar
import com.ledgerline.journal.ui.screens.home.TradeRow
import com.ledgerline.journal.ui.theme.*
import com.ledgerline.journal.util.Format
import com.ledgerline.journal.util.TimeUtils

private enum class JournalView(val label: String) { LIST("List"), CARDS("Cards"), CALENDAR("Calendar") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TradeListScreen(viewModel: TradesViewModel, onOpenTrade: (String) -> Unit, onNewTrade: () -> Unit, onOpenCalendarTrade: (String) -> Unit = onOpenTrade, tradeCardModifier: @Composable (String) -> Modifier = { Modifier }, openCalendarRequest: Int = 0, onCalendarRequestHandled: () -> Unit = {}) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val reviewSaving by viewModel.reviewSaving.collectAsStateWithLifecycle()
    val reviewMessage by viewModel.reviewMessage.collectAsStateWithLifecycle()
    val context = LocalContext.current
    reviewMessage?.let { message -> LaunchedEffect(message) { Toast.makeText(context, message, Toast.LENGTH_LONG).show(); viewModel.dismissReviewMessage() } }
    var selectedView by rememberSaveable { mutableStateOf(JournalView.LIST) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(openCalendarRequest) {
        if (openCalendarRequest > 0) { selectedView = JournalView.CALENDAR; onCalendarRequestHandled() }
    }
    if (showFilters) FilterSheet(state.filters, state.symbols, state.strategies, onDismiss = { showFilters = false }, onApply = {
        viewModel.applyFilters(it); showFilters = false
    })
    LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp, top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "heading") { Eyebrow("YOUR RECORD", color = Signal); Text("The journal", style = MaterialTheme.typography.headlineMedium); Text("${state.shown} of ${state.total} trades", color = TextSecondary) }
        item(key = "search") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LedgerTextField(state.filters.query, viewModel::setQuery, "Search trades", modifier = Modifier.weight(1f), placeholder = "Symbol, strategy, notes…")
                OutlinedButton(onClick = { showFilters = true }) { Text(if (state.filters.activeCount == 0) "Filters" else "Filters (${state.filters.activeCount})") }
            }
        }
        item(key = "view") {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                JournalView.entries.forEachIndexed { index, view ->
                    SegmentedButton(selected = selectedView == view, onClick = { selectedView = view }, shape = SegmentedButtonDefaults.itemShape(index, JournalView.entries.size)) { Text(view.label, maxLines = 1) }
                }
            }
        }
        if (state.filters.activeCount > 0) item(key = "active-filters") {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.filters.result != ResultFilter.ALL) RemovableFilter(state.filters.result.label, viewModel::removeResult)
                state.filters.symbols.sorted().forEach { symbol -> RemovableFilter(symbol) { viewModel.removeSymbol(symbol) } }
                state.filters.strategies.sorted().forEach { strategy -> RemovableFilter(strategy) { viewModel.removeStrategy(strategy) } }
                state.filters.sessions.sortedBy { it.name }.forEach { session -> RemovableFilter(session.label) { viewModel.removeSession(session) } }
            }
        }
        if (state.loading) item(key = "loading") { CircularProgressIndicator() }
        if (!state.loading && state.total == 0) item(key = "empty") {
            LedgerCard { Text("No trades yet.", style = MaterialTheme.typography.titleMedium); Text("Your journal starts with your first trade.", color = TextSecondary); TextButton(onClick = onNewTrade) { Text("Add a trade") } }
        }
        if (!state.loading && state.total > 0 && state.shown == 0) item(key = "no-matches") {
            LedgerCard { Text("No matching trades.", style = MaterialTheme.typography.titleMedium); Text("Try a different search or filter.", color = TextSecondary); TextButton(onClick = viewModel::clearFilters) { Text("Clear filters") } }
        }
        if (!state.loading && selectedView == JournalView.CALENDAR) item(key = "calendar") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Search and filters apply to Calendar. Only closed trades are shown.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                JournalCalendar(state.sortedTrades, state.currency, state.hideAmounts, onOpenCalendarTrade, state.dailyWentWell, state.dailyImprove, state.profileReady, reviewSaving, viewModel::saveReview)
            }
        }
        if (!state.loading && selectedView != JournalView.CALENDAR) {
            if (selectedView == JournalView.LIST && state.filters.sort in listOf(SortOrder.NEWEST, SortOrder.OLDEST)) {
                state.groups.forEach { group ->
                    item(key = "group:${group.date}") {
                        val time = group.trades.first().entryTime
                        Eyebrow(if (group.date.year == java.time.LocalDate.now().year) TimeUtils.dayHeader(time) else TimeUtils.formatDate(time))
                    }
                    journalRows(group.trades, selectedView, state, onOpenTrade, tradeCardModifier)
                }
            } else journalRows(state.sortedTrades, selectedView, state, onOpenTrade, tradeCardModifier)
        }
    }
}

@Composable
private fun RemovableFilter(label: String, onRemove: () -> Unit) {
    InputChip(selected = true, onClick = onRemove, label = { Text(label) }, trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Remove $label", modifier = Modifier.size(18.dp)) })
}

private fun LazyListScope.journalRows(rows: List<Trade>, view: JournalView, state: TradesUiState, onOpenTrade: (String) -> Unit, modifier: @Composable (String) -> Modifier) {
    items(rows, key = { "trade:${it.id}" }) { trade ->
        Box(Modifier.animateItem()) {
            if (view == JournalView.CARDS) TradeRow(trade, state.currency, state.hideAmounts, modifier = modifier(trade.id)) { onOpenTrade(trade.id) }
            else LedgerCard(modifier = modifier(trade.id).fillMaxWidth().semantics(mergeDescendants = true) { role = Role.Button }, onClick = { onOpenTrade(trade.id) }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(trade.displaySymbol, style = MaterialTheme.typography.titleMedium)
                        Text("${trade.side.label} · ${TimeUtils.formatDateTime(trade.entryTime)}", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        Text(if (state.hideAmounts) "Entry •••• · Exit ••••" else "Entry ${Format.price(trade.entryPrice)} · Exit ${trade.exitPrice?.let { Format.price(it) } ?: "—"}", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    Box(Modifier.widthIn(min = 64.dp).heightIn(min = 40.dp).padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text(if (trade.isOpen) "Open" else if (state.hideAmounts) "••••" else Format.moneySigned(trade.pnl, state.currency), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSheet(current: TradeFilters, symbols: List<String>, strategies: List<String>, onDismiss: () -> Unit, onApply: (TradeFilters) -> Unit) {
    var result by rememberSaveable { mutableStateOf(current.result.name) }
    var sort by rememberSaveable { mutableStateOf(current.sort.name) }
    var selectedSymbols by rememberSaveable { mutableStateOf(ArrayList(current.symbols)) }
    var selectedStrategies by rememberSaveable { mutableStateOf(ArrayList(current.strategies)) }
    var selectedSessions by rememberSaveable { mutableStateOf(ArrayList(current.sessions.map { it.name })) }
    fun toggle(values: ArrayList<String>, value: String): ArrayList<String> = ArrayList(if (value in values) values - value else values + value)
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().imePadding().padding(horizontal = 20.dp)) {
            Text("Filters and sorting", style = MaterialTheme.typography.headlineSmall)
            Text("Reset clears the sheet selections and sort; Apply saves them. Search stays separate.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                item { Text("Result", style = MaterialTheme.typography.titleMedium) }
                items(ResultFilter.entries, key = { "result:${it.name}" }) { option -> FilterChoice(option.label, result == option.name) { result = option.name } }
                item { Text("Sort", style = MaterialTheme.typography.titleMedium) }
                items(SortOrder.entries, key = { "sort:${it.name}" }) { option -> FilterChoice(option.label, sort == option.name) { sort = option.name } }
                item { Text("Symbols", style = MaterialTheme.typography.titleMedium) }
                items((symbols + selectedSymbols).distinct().sorted(), key = { "symbol:$it" }) { option -> FilterChoice(option, option in selectedSymbols) { selectedSymbols = toggle(selectedSymbols, option) } }
                item { Text("Strategies", style = MaterialTheme.typography.titleMedium) }
                items((strategies + selectedStrategies).distinct().sorted(), key = { "strategy:$it" }) { option -> FilterChoice(option, option in selectedStrategies) { selectedStrategies = toggle(selectedStrategies, option) } }
                item { Text("Sessions", style = MaterialTheme.typography.titleMedium) }
                items(TradeSession.entries, key = { "session:${it.name}" }) { option -> FilterChoice(option.label, option.name in selectedSessions) { selectedSessions = toggle(selectedSessions, option.name) } }
            }
            Row(Modifier.fillMaxWidth().navigationBarsPadding(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { result = ResultFilter.ALL.name; sort = SortOrder.NEWEST.name; selectedSymbols = arrayListOf(); selectedStrategies = arrayListOf(); selectedSessions = arrayListOf() }, modifier = Modifier.weight(1f)) { Text("Reset") }
                Button(onClick = { onApply(current.copy(result = ResultFilter.valueOf(result), sort = SortOrder.valueOf(sort), symbols = selectedSymbols.toSet(), strategies = selectedStrategies.toSet(), sessions = selectedSessions.mapNotNull { name -> TradeSession.entries.firstOrNull { it.name == name } }.toSet())) }, modifier = Modifier.weight(1f)) { Text("Apply") }
            }
        }
    }
}

@Composable
private fun FilterChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) }, modifier = Modifier.fillMaxWidth())
}
