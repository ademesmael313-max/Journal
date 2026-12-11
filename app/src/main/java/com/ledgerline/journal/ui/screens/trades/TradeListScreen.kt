package com.ledgerline.journal.ui.screens.trades

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.ui.components.EmptyState
import com.ledgerline.journal.ui.components.GroupHeader
import com.ledgerline.journal.ui.components.LedgerFilterChip
import com.ledgerline.journal.ui.components.LedgerTextField
import com.ledgerline.journal.ui.components.Pill
import com.ledgerline.journal.ui.components.ScreenHeader
import com.ledgerline.journal.ui.components.SkeletonTradeList
import com.ledgerline.journal.ui.components.TradeCard
import com.ledgerline.journal.ui.theme.Signal
import com.ledgerline.journal.ui.theme.SignalSoft
import com.ledgerline.journal.ui.theme.TextMuted
import com.ledgerline.journal.ui.theme.TextSecondary
import com.ledgerline.journal.ui.theme.pnlColor
import com.ledgerline.journal.ui.theme.staggerIn
import com.ledgerline.journal.util.Format

@Composable
fun TradeListScreen(
    viewModel: TradesViewModel,
    onOpenTrade: (String) -> Unit,
    onNewTrade: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TradeListContent(
        state = state,
        onOpenTrade = onOpenTrade,
        onNewTrade = onNewTrade,
        onQueryChange = viewModel::setQuery,
        onResult = viewModel::setResult,
        onSort = viewModel::setSort,
        onToggleSymbol = viewModel::toggleSymbol,
        onToggleStrategy = viewModel::toggleStrategy,
        onClearFilters = viewModel::clearFilters,
    )
}

/** Stateless journal body, split out so it can be rendered in @Preview without a ViewModel. */
@Composable
fun TradeListContent(
    state: TradesUiState,
    onOpenTrade: (String) -> Unit = {},
    onNewTrade: () -> Unit = {},
    onQueryChange: (String) -> Unit = {},
    onResult: (ResultFilter) -> Unit = {},
    onSort: (SortOrder) -> Unit = {},
    onToggleSymbol: (String) -> Unit = {},
    onToggleStrategy: (String) -> Unit = {},
    onClearFilters: () -> Unit = {},
) {
    val listState = rememberLazyListState()
    val collapse = when {
        listState.firstVisibleItemIndex > 0 -> 1f
        else -> (listState.firstVisibleItemScrollOffset / 240f).coerceIn(0f, 1f)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ScreenHeader(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = 1f - 0.45f * collapse
                        scaleX = 1f - 0.03f * collapse
                        scaleY = 1f - 0.03f * collapse
                        translationY = -6.dp.toPx() * collapse
                    },
                eyebrow = "Your record",
                title = "The journal",
                subtitle = "${state.shown} of ${state.total} trades",
                trailing = {
                    Pill(
                        text = if (state.hideAmounts) "••••" else Format.moneySigned(state.netPnl, state.currency),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        textColor = pnlColor(state.netPnl),
                    )
                },
            )
        }

        item {
            LedgerTextField(
                value = state.filters.query,
                onValueChange = onQueryChange,
                label = "Search",
                placeholder = "Symbol, strategy, notes…",
                leadingIcon = Icons.Rounded.Search,
                imeAction = ImeAction.Search,
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ResultFilter.entries.forEach { filter ->
                    LedgerFilterChip(
                        selected = state.filters.result == filter,
                        label = filter.label,
                        onClick = { onResult(filter) },
                    )
                }
                SortChip(
                    selected = state.filters.sort,
                    onSelect = onSort,
                )
            }
        }

        if (state.symbols.isNotEmpty() || state.strategies.isNotEmpty() || state.filters.isActive) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MultiSelectPill(
                        text = "Symbol",
                        icon = Icons.Rounded.Payments,
                        selected = state.filters.symbols,
                        options = state.symbols,
                        onToggle = onToggleSymbol,
                        onClear = { state.filters.symbols.forEach(onToggleSymbol) },
                    )
                    MultiSelectPill(
                        text = "Strategy",
                        icon = Icons.Rounded.Insights,
                        selected = state.filters.strategies,
                        options = state.strategies,
                        onToggle = onToggleStrategy,
                        onClear = { state.filters.strategies.forEach(onToggleStrategy) },
                    )
                    if (state.filters.isActive) {
                        Pill(
                            text = "Clear filters",
                            icon = Icons.Rounded.Close,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            textColor = TextSecondary,
                            onClick = onClearFilters,
                        )
                    }
                }
            }
        }

        if (state.loading) {
            item {
                SkeletonTradeList(count = 4)
            }
        }

        if (!state.loading && state.shown == 0) {
            item {
                EmptyState(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    title = if (state.filters.isActive) "No matches" else "Nothing here yet",
                    subtitle = if (state.filters.isActive) {
                        "Try a different search, or clear your filters."
                    } else {
                        "Add a trade and start building your record."
                    },
                    actionLabel = if (state.filters.isActive) "Clear filters" else "New trade",
                    onAction = if (state.filters.isActive) onClearFilters else onNewTrade,
                )
            }
        }

        state.groups.forEach { group ->
            item(key = "header-${group.header}") {
                GroupHeader(
                    label = group.header,
                    trailing = "${group.trades.size}",
                )
            }
            itemsIndexed(group.trades, key = { _, trade -> trade.id }) { index, trade ->
                TradeCard(
                    trade = trade,
                    currency = state.currency,
                    hideAmounts = state.hideAmounts,
                    modifier = Modifier
                        .staggerIn(index)
                        .animateItem(),
                    onClick = { onOpenTrade(trade.id) },
                )
            }
        }

        if (!state.loading && state.shown > 0) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    FooterStat("Net", Format.moneySigned(state.netPnl, state.currency))
                    FooterStat("Wins", "${state.wins}")
                    FooterStat("Losses", "${state.losses}")
                }
            }
        }
    }
}

/** Filter pill with a dropdown of multi-select options; stays open while picking. */
@Composable
private fun MultiSelectPill(
    text: String,
    icon: ImageVector,
    selected: Set<String>,
    options: List<String>,
    onToggle: (String) -> Unit,
    onClear: () -> Unit,
) {
    if (options.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }
    val active = selected.isNotEmpty()

    Box {
        Pill(
            text = if (active) "$text · ${selected.size}" else text,
            icon = icon,
            color = if (active) Signal.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerLow,
            textColor = if (active) SignalSoft else TextSecondary,
            onClick = { expanded = true },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            if (active) {
                DropdownMenuItem(
                    text = { Text("Clear $text", color = TextMuted) },
                    onClick = {
                        onClear()
                        expanded = false
                    },
                )
            }
            options.forEach { option ->
                val isSelected = option in selected
                DropdownMenuItem(
                    text = {
                        Text(
                            option,
                            color = if (isSelected) SignalSoft else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    onClick = { onToggle(option) },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = SignalSoft,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

@Composable
private fun SortChip(selected: SortOrder, onSelect: (SortOrder) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Pill(
            text = selected.label,
            icon = Icons.AutoMirrored.Rounded.Sort,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            textColor = TextSecondary,
            onClick = { expanded = true },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            SortOrder.entries.forEach { order ->
                DropdownMenuItem(
                    text = {
                        Text(
                            order.label,
                            color = if (order == selected) SignalSoft else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    onClick = {
                        onSelect(order)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun FooterStat(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(
            "  $value",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
