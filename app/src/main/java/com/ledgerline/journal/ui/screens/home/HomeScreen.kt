package com.ledgerline.journal.ui.screens.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.domain.*
import com.ledgerline.journal.ui.components.*
import com.ledgerline.journal.ui.theme.*
import com.ledgerline.journal.util.Format
import com.ledgerline.journal.util.TimeUtils

@Composable
fun HomeScreen(viewModel: HomeViewModel, onOpenTrade: (String) -> Unit, onNewTrade: () -> Unit, onOpenJournal: () -> Unit, onOpenAnalytics: () -> Unit, onOpenSessions: () -> Unit, onOpenRisk: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val stats = state.stats
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Spacer(Modifier.height(10.dp))
        Eyebrow("LEDGERLINE / DASHBOARD", color = Signal)
        Text("Dashboard", style = MaterialTheme.typography.headlineMedium)
        Text("Review your performance and trading process.", color = TextSecondary)
        SecondaryButton("View market sessions", onOpenSessions)
        SecondaryButton("Risk calculator", onOpenRisk)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DashboardPeriod.entries.forEach { period ->
                LedgerFilterChip(state.period == period, period.label, { viewModel.setPeriod(period) })
            }
        }
        Text("Closed trades by exit date · open trades by entry date", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        LedgerCard {
            Eyebrow("NET PERFORMANCE")
            Spacer(Modifier.height(8.dp))
            Text(if (state.hideAmounts) "••••••" else Format.moneySigned(stats.netPnl, state.currency), style = MaterialTheme.typography.headlineLarge, color = pnlColor(stats.netPnl))
            Text("${stats.closedTrades} closed trades · ${stats.openTrades} open", color = TextSecondary)
            Spacer(Modifier.height(12.dp))
            EquityCurve(stats.equityCurve, Modifier.fillMaxWidth().height(120.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LedgerCard(modifier = Modifier.weight(1f)) { Eyebrow("WIN RATE"); Text(Format.percent(stats.winRate * 100.0), style = MaterialTheme.typography.headlineSmall); Text("${stats.wins} wins", color = TextMuted) }
            LedgerCard(modifier = Modifier.weight(1f)) { Eyebrow("PROFIT FACTOR"); Text(Format.ratio(stats.profitFactor), style = MaterialTheme.typography.headlineSmall); Text("gross win / loss", color = TextMuted) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val winningDays = stats.daily.count { it.pnl > 0.0 }
            LedgerCard(modifier = Modifier.weight(1f)) {
                Eyebrow("WINNING DAYS")
                Text(Format.percentOf(winningDays, stats.daily.size), style = MaterialTheme.typography.headlineSmall)
                Text("$winningDays of ${stats.daily.size} active days", color = TextMuted)
            }
            LedgerCard(modifier = Modifier.weight(1f)) {
                Eyebrow("AVG WIN / LOSS")
                Text(if (state.hideAmounts) "•••• / ••••" else "${Format.money(stats.avgWin, state.currency, 0)} / ${Format.money(kotlin.math.abs(stats.avgLoss), state.currency, 0)}", style = MaterialTheme.typography.titleMedium)
                Text("per closed trade", color = TextMuted)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LedgerCard(modifier = Modifier.weight(1f)) { Eyebrow("AVG R"); Text(Format.r(stats.avgR), style = MaterialTheme.typography.headlineSmall); Text("risk multiple", color = TextMuted) }
            LedgerCard(modifier = Modifier.weight(1f)) { Eyebrow("PLAN FOLLOWED"); Text(Format.percent(stats.disciplineRate * 100.0), style = MaterialTheme.typography.headlineSmall); Text("trade discipline", color = TextMuted) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Recent trades", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onOpenJournal) { Text("See all →") }
        }
        if (state.loading) CircularProgressIndicator() else if (state.recent.isEmpty()) {
            LedgerCard { Text("Your first entry starts here.", style = MaterialTheme.typography.titleMedium); Text("Capture the trade and the thinking behind it.", color = TextSecondary); TextButton(onClick = onNewTrade) { Text("Add a trade →") } }
        } else state.recent.forEach { trade -> TradeRow(trade, state.currency, state.hideAmounts) { onOpenTrade(trade.id) } }
        TextButton(onClick = onOpenAnalytics) { Text("Explore your insights →") }
        Spacer(Modifier.height(85.dp))
    }
}

@Composable
fun TradeRow(trade: Trade, currency: String, hide: Boolean, onClick: () -> Unit) {
    LedgerCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(trade.displaySymbol, style = MaterialTheme.typography.titleMedium)
                Text("${trade.side.label} · ${TimeUtils.formatDateTime(trade.entryTime)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Column {
                Text(if (trade.isOpen) "OPEN" else if (hide) "••••" else Format.moneySigned(trade.pnl, currency), color = if (trade.isOpen) Signal else pnlColor(trade.pnl), style = MaterialTheme.typography.titleMedium)
                Text(trade.strategy.ifBlank { trade.assetClass.label }, color = TextMuted, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
