package com.ledgerline.journal.ui.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.domain.*
import com.ledgerline.journal.ui.components.*
import com.ledgerline.journal.ui.screens.trade.CloseTradeSheet
import com.ledgerline.journal.ui.theme.*
import com.ledgerline.journal.util.Format
import com.ledgerline.journal.util.TimeUtils
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun HomeScreen(viewModel: HomeViewModel, onOpenTrade: (String) -> Unit, onNewTrade: () -> Unit, onOpenJournal: () -> Unit, onOpenAnalytics: () -> Unit, onOpenSessions: () -> Unit, onOpenRisk: () -> Unit, onOpenCharts: () -> Unit, onOpenSettings: () -> Unit, onClosed: (CloseTradeReceipt) -> Unit, tradeCardModifier: @Composable (String) -> Modifier = { Modifier }) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val discipline by viewModel.disciplineStreak.collectAsStateWithLifecycle()
    var showDiscipline by rememberSaveable { mutableStateOf(false) }
    if (showDiscipline && discipline != null) DisciplineDialog(discipline!!, onDismiss = { showDiscipline = false })
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, viewModel) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) { viewModel.refreshClock(); delay(30_000) }
        }
    }
    val busy by viewModel.privacyBusy.collectAsStateWithLifecycle()
    val privacyError by viewModel.privacyError.collectAsStateWithLifecycle()
    val closing by viewModel.closeBusy.collectAsStateWithLifecycle()
    val closeError by viewModel.closeError.collectAsStateWithLifecycle()
    var closeId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(viewModel) { viewModel.closeEvents.collect { receipt -> closeId = null; onClosed(receipt) } }
    closeId?.let { id -> state.openTrades.firstOrNull { it.id == id }?.let { trade ->
        CloseTradeSheet(trade, state.currency, state.hideAmounts, closing, closeError,
            onDismiss = { closeId = null; viewModel.clearCloseError() }, onSave = { viewModel.closeTrade(trade, it) })
    } }
    val stats = state.stats
    val numeric = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Today", style = MaterialTheme.typography.headlineMedium)
                Text(state.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)), color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Amounts", style = MaterialTheme.typography.labelSmall)
                Switch(checked = !state.hideAmounts, onCheckedChange = { viewModel.setHidden(!it) }, enabled = !busy && !state.loading,
                    modifier = Modifier.semantics { contentDescription = "Show amounts" })
            }
            IconButton(onClick = onOpenSettings, modifier = Modifier.size(48.dp).semantics { contentDescription = "Open settings" }) {
                if (state.initials.isNotEmpty()) Text(state.initials, style = MaterialTheme.typography.labelLarge) else Icon(Icons.Rounded.Person, contentDescription = null)
            }
        }
        privacyError?.let { Text(it, color = Loss); TextButton(onClick = viewModel::dismissPrivacyError) { Text("Dismiss") } }
        if (state.loading) CircularProgressIndicator() else DailyRiskCard(state, onOpenSettings)
        state.lossBreak?.let { pause ->
            LedgerCard {
                Text("A moment to pause", style = MaterialTheme.typography.titleMedium)
                Text("You may want to take a short break. About ${breakMinutesRemaining(pause)} min remaining.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = viewModel::dismissLossBreak) { Text("Dismiss") }
            }
        }
        DisciplineCard(discipline, onClick = { showDiscipline = true })
        if (!state.loading && state.openTrades.isNotEmpty()) {
            Text("Open trades", style = MaterialTheme.typography.titleLarge)
            state.openTrades.forEach { trade ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).clickable { onOpenTrade(trade.id) }.padding(vertical = 8.dp)) {
                        Text(trade.displaySymbol, style = MaterialTheme.typography.titleMedium)
                        Text("${trade.side.label} · Open", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                    if (trade.brokerNetPnl == null) TextButton(onClick = { viewModel.clearCloseError(); closeId = trade.id }) { Text("Close") }
                    else TextButton(onClick = { onOpenTrade(trade.id) }) { Text("Open") }
                }
            }
        }
        Text("Performance", style = MaterialTheme.typography.titleLarge)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DashboardPeriod.entries.forEach { period -> LedgerFilterChip(state.period == period, period.label, { viewModel.setPeriod(period) }) }
        }
        Text("Closed trades by exit date · open trades by entry date", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        Eyebrow("NET P&L")
        RollingAmount(stats.netPnl, state.currency, state.hideAmounts)
        Text("${stats.closedTrades} closed trades · ${stats.openTrades} open", color = TextSecondary)
        EquityCurve(stats.equityCurve, Modifier.fillMaxWidth().height(120.dp), hideAmounts = state.hideAmounts, scrubbable = true, currency = state.currency)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Metric("WIN RATE", Format.percent(stats.winRate * 100.0), Modifier.weight(1f))
            Metric("AVG R", Format.r(stats.avgR), Modifier.weight(1f))
            Metric("PLAN FOLLOWED", Format.percentOf(state.planComplete, state.planEligible), Modifier.weight(1f))
        }
        Text("Plan followed: completed checklists on closed trades; trades without a checklist are excluded.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Recent trades", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = onOpenJournal) { Text("See all") }
        }
        Crossfade(targetState = state.loading, animationSpec = tween(250), label = "recent trades loading") { loading ->
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (loading) Text("Loading trades…", color = TextSecondary)
        else if (!state.hasTrades) {
            Text("Your first entry starts here.", color = TextSecondary)
            PrimaryButton("Add your first trade", onNewTrade)
        } else if (state.recent.isEmpty()) Text("No trades in this period.", color = TextSecondary)
        else state.recent.forEach { trade ->
            Row(tradeCardModifier(trade.id).fillMaxWidth().clickable { onOpenTrade(trade.id) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(trade.displaySymbol, style = MaterialTheme.typography.titleMedium)
                    Text("${trade.side.label} · ${TimeUtils.formatDateTime(trade.entryTime)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(if (trade.isOpen) "OPEN" else if (state.hideAmounts) "••••" else Format.moneySigned(trade.pnl, state.currency), style = numeric, color = if (state.hideAmounts) TextSecondary else if (trade.isOpen) SignalSoft else pnlColor(trade.pnl))
                    Text(trade.strategy.ifBlank { trade.assetClass.label }, color = TextMuted, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        }
        }
        Text("Tools", style = MaterialTheme.typography.titleLarge)
        SecondaryButton("Open market charts", onOpenCharts)
        SecondaryButton("View market sessions", onOpenSessions)
        SecondaryButton("Risk calculator", onOpenRisk)
        Text("More performance", style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Metric("PROFIT FACTOR", Format.ratio(stats.profitFactor), Modifier.weight(1f))
            Metric("WINNING DAYS", Format.percentOf(state.winningDays, stats.daily.size), Modifier.weight(1f))
        }
        Text("${state.winningDays} of ${stats.daily.size} active days · ${stats.wins} wins", color = TextMuted, style = MaterialTheme.typography.bodySmall)
        Text("Average win / loss · ${if (state.hideAmounts) "•••• / ••••" else "${Format.money(stats.avgWin, state.currency, 0)} / ${Format.money(state.averageLossMagnitude, state.currency, 0)}"}", style = numeric)
        MistakeSummary(state.mistakeLosses, state.mistakeFractions, state.currency, state.hideAmounts, state.loading, onOpenAnalytics)
        if (!state.loading && state.profile.propTrackerEnabled) PropTracker(state)
        TextButton(onClick = onOpenAnalytics) { Text("Explore your insights →") }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun DisciplineCard(streak: DisciplineStreak?, onClick: () -> Unit) {
    LedgerCard(modifier = Modifier.fillMaxWidth(), onClick = if (streak != null) onClick else null) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Discipline streak", style = MaterialTheme.typography.titleSmall)
                Text(if (streak == null) "Calculating…" else "Current ${streak.current} · Best ${streak.best} trading days", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                if (streak != null && !streak.hasChecklistHistory) Text("Add playbook rules to get started", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            }
            if (streak != null) Text("Details ›", color = SignalSoft, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun DisciplineDialog(streak: DisciplineStreak, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Discipline streak") },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("A trading day counts when every trade has a checklist and every rule is completed. Days without trades are skipped; a missing or incomplete checklist breaks the streak. Open and closed trades count by entry date in your device time zone. Profit and loss do not affect it.")
                if (!streak.hasChecklistHistory) {
                    Text("To start, create and save a model with rules in Playbook. Choose that model in your trade check-in and complete its checklist.", color = TextSecondary)
                }
                Text("Last 14 trading days", style = MaterialTheme.typography.titleSmall)
                if (streak.recentDays.isEmpty()) Text("No trading days yet.", color = TextSecondary)
                streak.recentDays.forEach { day ->
                    val status = when {
                        day.disciplined -> "All rules completed"
                        day.missingChecklistCount > 0 && day.incompleteChecklistCount > 0 -> "Missing and incomplete checklists"
                        day.missingChecklistCount > 0 -> "Missing checklist"
                        else -> "Incomplete checklist"
                    }
                    Text("${day.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))} · $status · ${day.tradeCount} ${if (day.tradeCount == 1) "trade" else "trades"}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
    }
}

@Composable
private fun DailyRiskCard(state: HomeUiState, onSettings: () -> Unit) {
    val risk = state.dailyRisk
    val color by animateColorAsState(when (risk.level) { DailyRiskLevel.REACHED -> Loss; DailyRiskLevel.NEAR -> Amber; DailyRiskLevel.NORMAL -> Profit; DailyRiskLevel.DISABLED -> TextMuted }, tween(500), label = "risk color")
    val progress by animateFloatAsState(state.riskProgress, tween(700), label = "risk progress")
    LedgerCard(dominant = true) {
        Text("TODAY'S DAILY RISK", style = MaterialTheme.typography.labelLarge, color = SignalSoft)
        Text(when (risk.level) { DailyRiskLevel.DISABLED -> "Limit off"; DailyRiskLevel.NORMAL -> "Within limit"; DailyRiskLevel.NEAR -> "Near limit"; DailyRiskLevel.REACHED -> "Limit reached" }, color = color, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(8.dp))
        if (risk.level == DailyRiskLevel.DISABLED) {
            Text("Today's realized P&L", color = TextSecondary)
            RollingAmount(risk.realizedNet, state.currency, state.hideAmounts, style = MaterialTheme.typography.headlineMedium)
            TextButton(onClick = onSettings) { Text("Set a limit") }
        } else {
            Text("Remaining daily loss allowance", color = TextSecondary)
            Text(if (state.hideAmounts) "••••" else Format.money(state.remaining, state.currency), style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"))
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth().height(6.dp), color = color, trackColor = SurfaceHighest)
            Text(if (state.hideAmounts) "Loss and limit hidden" else "${Format.money(risk.loss, state.currency)} of ${Format.money(risk.limit, state.currency)} used", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(8.dp))
        Text("Net realized loss in your device time zone; excludes open P&L and broker-specific rules.", color = TextMuted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun MistakeSummary(losses: List<MistakeLoss>, fractions: List<Float>, currency: String, hide: Boolean, loading: Boolean, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)) {
        Text("Cost of mistakes", style = MaterialTheme.typography.titleLarge)
        Text("Losses on tagged trades in this period", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        if (loading) Text("Loading…", color = TextSecondary)
        else if (losses.isEmpty()) Text("No tagged losses in this period.", color = TextSecondary)
        else losses.forEachIndexed { index, loss ->
            Text("${loss.mistake.label} · ${loss.count} ${if (loss.count == 1) "losing trade" else "losing trades"} · ${if (hide) "••••" else Format.money(loss.loss, currency)}", color = TextSecondary)
            if (!hide) LinearProgressIndicator(progress = fractions.getOrElse(index) { 0f }, modifier = Modifier.fillMaxWidth().height(6.dp), color = Loss, trackColor = SurfaceHighest)
        }
        Text("Tags can overlap and don't prove a mistake caused the loss.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
    }
}

@Composable
private fun PropTracker(state: HomeUiState) {
    val p = state.profile
    val progress = state.prop
    Text("Prop tracker · manual", style = MaterialTheme.typography.titleLarge)
    if (progress == null) Text("Complete the tracker amounts in Settings to see your estimate.", color = TextSecondary)
    else {
        val target by animateFloatAsState(state.propTargetProgress, tween(700), label = "target progress")
        val loss by animateFloatAsState(state.propLossProgress, tween(700), label = "loss progress")
        Text("Profit target · ${if (state.hideAmounts) "••••" else Format.moneySigned(progress.netChange, p.currency)} / ${if (state.hideAmounts) "••••" else Format.money(p.propProfitTarget, p.currency)}", color = TextSecondary)
        LinearProgressIndicator(progress = target, modifier = Modifier.fillMaxWidth().height(6.dp), color = Signal, trackColor = SurfaceHighest)
        Spacer(Modifier.height(8.dp))
        Text("Fixed loss remaining · ${if (state.hideAmounts) "••••" else Format.money(progress.remainingLoss, p.currency)}", color = TextSecondary)
        LinearProgressIndicator(progress = loss, modifier = Modifier.fillMaxWidth().height(6.dp), color = if (loss >= .8f) Loss else Amber, trackColor = SurfaceHighest)
    }
    Text("Based on your manual balance, not live equity. Daily, trailing, floating-loss and firm-specific rules are not included.", color = TextMuted, style = MaterialTheme.typography.bodySmall)
}

@Composable
fun TradeRow(trade: Trade, currency: String, hide: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    LedgerCard(
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) { role = Role.Button },
        onClick = onClick,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(trade.displaySymbol, style = MaterialTheme.typography.titleMedium)
                Text("${trade.side.label} · ${TimeUtils.formatDateTime(trade.entryTime)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Column {
                Text(if (trade.isOpen) "OPEN" else if (hide) "••••" else Format.moneySigned(trade.pnl, currency), color = if (trade.isOpen) SignalSoft else pnlColor(trade.pnl), style = MaterialTheme.typography.titleMedium)
                Text(trade.strategy.ifBlank { trade.assetClass.label }, color = TextMuted, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
