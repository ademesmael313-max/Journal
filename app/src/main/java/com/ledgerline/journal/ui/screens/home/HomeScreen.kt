package com.ledgerline.journal.ui.screens.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.domain.*
import com.ledgerline.journal.ui.components.*
import com.ledgerline.journal.ui.theme.*
import com.ledgerline.journal.util.Format
import com.ledgerline.journal.util.TimeUtils

@Composable
fun HomeScreen(viewModel: HomeViewModel, onOpenTrade: (String) -> Unit, onNewTrade: () -> Unit, onOpenJournal: () -> Unit, onOpenAnalytics: () -> Unit, onOpenSessions: () -> Unit, onOpenRisk: () -> Unit, onOpenCharts: () -> Unit, onOpenSettings: () -> Unit, tradeCardModifier: @Composable (String) -> Modifier = { Modifier }) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val stats = state.stats
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Eyebrow("LEDGERLINE / TODAY", color = Signal)
                Text("Today", style = MaterialTheme.typography.headlineMedium)
            }
            val name = state.profile.displayName.ifBlank { state.profile.email.substringBefore('@') }
            val initials = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(2).mapNotNull { it.firstOrNull()?.uppercase() }.joinToString("")
            IconButton(onClick = onOpenSettings, modifier = Modifier.size(48.dp).semantics { contentDescription = "Open settings" }) {
                if (initials.isNotEmpty()) Text(initials, style = MaterialTheme.typography.labelLarge) else Icon(Icons.Rounded.Person, contentDescription = null)
            }
        }
        Text("Review your performance and trading process.", color = TextSecondary)
        SecondaryButton("Open market charts", onOpenCharts)
        SecondaryButton("View market sessions", onOpenSessions)
        SecondaryButton("Risk calculator", onOpenRisk)
        if (!state.loading) DailyRiskCard(state.dailyRisk, state.currency, state.hideAmounts)
        if (!state.loading && state.profile.propTrackerEnabled) PropTrackerCard(state.profile)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DashboardPeriod.entries.forEach { period ->
                LedgerFilterChip(state.period == period, period.label, { viewModel.setPeriod(period) })
            }
        }
        Text("Closed trades by exit date · open trades by entry date", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        LedgerCard {
            Eyebrow("NET PERFORMANCE")
            Spacer(Modifier.height(8.dp))
            key(state.loading) {
                RollingAmount(stats.netPnl, state.currency, state.hideAmounts)
            }
            Text("${stats.closedTrades} closed trades · ${stats.openTrades} open", color = TextSecondary)
            Spacer(Modifier.height(12.dp))
            EquityCurve(stats.equityCurve, Modifier.fillMaxWidth().height(120.dp), hideAmounts = state.hideAmounts, scrubbable = true, currency = state.currency)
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
        MistakeCostCard(state.mistakeLosses, state.currency, state.hideAmounts, state.loading, onOpenAnalytics)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Recent trades", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onOpenJournal) { Text("See all →") }
        }
        Crossfade(targetState = state.loading, animationSpec = tween(250), label = "recent trades loading") { loading ->
            if (loading) {
                RecentTradesPlaceholder()
            } else if (state.recent.isEmpty()) {
                LedgerCard { Text("Your first entry starts here.", style = MaterialTheme.typography.titleMedium); Text("Capture the trade and the thinking behind it.", color = TextSecondary); TextButton(onClick = onNewTrade) { Text("Add a trade →") } }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.recent.forEach { trade -> TradeRow(trade, state.currency, state.hideAmounts, modifier = tradeCardModifier(trade.id)) { onOpenTrade(trade.id) } }
                }
            }
        }
        TextButton(onClick = onOpenAnalytics) { Text("Explore your insights →") }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun MistakeCostCard(losses: List<MistakeLoss>, currency: String, hideAmounts: Boolean, loading: Boolean, onClick: () -> Unit) {
    LedgerCard(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { role = Role.Button },
        onClick = onClick,
    ) {
        Text("Cost of mistakes", style = MaterialTheme.typography.titleLarge)
        Text("Losses on tagged trades in this period", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(Modifier.height(8.dp))
        if (loading) {
            Text("Loading…", color = TextSecondary)
        } else if (losses.isEmpty()) {
            Text("No tagged losses in this period.", color = TextSecondary)
        } else {
            val highest = losses.first().loss
            losses.forEach { row ->
                Text(row.mistake.label, style = MaterialTheme.typography.titleSmall)
                Text("${row.count} ${if (row.count == 1) "losing trade" else "losing trades"} · ${if (hideAmounts) "••••" else Format.money(row.loss, currency)}", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                if (!hideAmounts) {
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = (row.loss / highest).toFloat().coerceIn(0f, 1f),
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = Loss,
                        trackColor = SurfaceHighest,
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
        }
        Text("Tags can overlap and don't prove a mistake caused the loss.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
    }
}

@Composable
private fun RecentTradesPlaceholder() {
    val pulse = rememberInfiniteTransition(label = "placeholder")
    val alpha by pulse.animateFloat(initialValue = 0.35f, targetValue = 0.7f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "placeholder pulse")
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(2) {
            LedgerCard(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.fillMaxWidth(0.45f).height(14.dp).background(TextMuted.copy(alpha = alpha), RoundedCornerShape(6.dp)))
                Spacer(Modifier.height(10.dp))
                Spacer(Modifier.fillMaxWidth(0.7f).height(10.dp).background(TextMuted.copy(alpha = alpha * 0.7f), RoundedCornerShape(6.dp)))
            }
        }
    }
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
                Text(if (trade.isOpen) "OPEN" else if (hide) "••••" else Format.moneySigned(trade.pnl, currency), color = if (trade.isOpen) Signal else pnlColor(trade.pnl), style = MaterialTheme.typography.titleMedium)
                Text(trade.strategy.ifBlank { trade.assetClass.label }, color = TextMuted, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun DailyRiskCard(risk: DailyRisk, currency: String, hide: Boolean) {
    val levelColor by animateColorAsState(
        targetValue = when (risk.level) { DailyRiskLevel.REACHED -> Loss; DailyRiskLevel.NEAR -> Amber; DailyRiskLevel.NORMAL -> Profit; DailyRiskLevel.DISABLED -> TextMuted },
        animationSpec = tween(500), label = "risk color",
    )
    val target = if (risk.limit > 0.0 && risk.limit.isFinite()) (risk.loss / risk.limit).coerceIn(0.0, 1.0).toFloat() else 0f
    val progress by animateFloatAsState(targetValue = target, animationSpec = tween(700), label = "risk progress")
    LedgerCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Eyebrow("DAILY RISK")
            Text(when (risk.level) { DailyRiskLevel.DISABLED -> "OFF"; DailyRiskLevel.NORMAL -> "WITHIN LIMIT"; DailyRiskLevel.NEAR -> "NEAR LIMIT"; DailyRiskLevel.REACHED -> "LIMIT REACHED" }, color = levelColor, style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.height(10.dp))
        if (risk.level == DailyRiskLevel.DISABLED) {
            Text("Set a daily loss warning in Settings.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        } else {
            Text(if (hide) "•••• / ••••" else "${Format.money(risk.loss, currency)} / ${Format.money(risk.limit, currency)}", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth().height(6.dp), color = levelColor, trackColor = SurfaceHighest)
            Spacer(Modifier.height(8.dp))
            Text("Today’s net realized loss · device time zone", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(6.dp))
        Text("Journal estimate only; excludes open P&L and broker-specific rules.", color = TextMuted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun PropTrackerCard(profile: com.ledgerline.journal.data.model.UserProfile) {
    val progress = propProgress(profile.startingBalance, profile.propCurrentBalance, profile.propMaxLoss, profile.propProfitTarget)
    LedgerCard {
        Eyebrow("PROP TRACKER · MANUAL", color = Signal)
        Spacer(Modifier.height(8.dp))
        Text("Your challenge, in focus.", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        if (progress == null) {
            Text("Complete the tracker amounts in Settings to see your estimate.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        } else {
            val targetProgress by animateFloatAsState((progress.netChange / profile.propProfitTarget).coerceIn(0.0, 1.0).toFloat(), tween(700), label = "target progress")
            val lossProgress by animateFloatAsState((progress.lossUsed / profile.propMaxLoss).coerceIn(0.0, 1.0).toFloat(), tween(700), label = "loss progress")
            val hide = profile.hideAmounts
            Text("Profit target · ${if (hide) "••••" else Format.moneySigned(progress.netChange, profile.currency)} / ${if (hide) "••••" else Format.money(profile.propProfitTarget, profile.currency)}", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(progress = targetProgress, modifier = Modifier.fillMaxWidth().height(6.dp), color = Signal, trackColor = SurfaceHighest)
            Spacer(Modifier.height(14.dp))
            Text("Fixed loss remaining · ${if (hide) "••••" else Format.money(progress.remainingLoss, profile.currency)}", color = if (progress.remainingLoss <= 0) Loss else TextSecondary, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(progress = lossProgress, modifier = Modifier.fillMaxWidth().height(6.dp), color = if (lossProgress >= .8f) Loss else Amber, trackColor = SurfaceHighest)
            Spacer(Modifier.height(8.dp))
            Text("Based on the balance you entered in Settings, not live account equity.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Spacer(Modifier.height(6.dp))
        Text("Estimate only. Daily, trailing, floating-loss and firm-specific rules are not included.", color = TextMuted, style = MaterialTheme.typography.bodySmall)
    }
}
