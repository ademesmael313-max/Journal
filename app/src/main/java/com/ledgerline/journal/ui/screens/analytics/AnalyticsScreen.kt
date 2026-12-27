package com.ledgerline.journal.ui.screens.analytics

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.ui.components.*
import com.ledgerline.journal.ui.theme.*
import com.ledgerline.journal.util.Format

@Composable
fun AnalyticsScreen(viewModel: AnalyticsViewModel, onOpenJournal: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ai by viewModel.aiReview.collectAsStateWithLifecycle()
    val stats = state.stats
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Eyebrow("THE BIG PICTURE", color = Signal)
        Text("Insights", style = MaterialTheme.typography.headlineMedium)
        Text("Patterns worth paying attention to.", color = TextSecondary)
        if (state.loading) CircularProgressIndicator()
        LedgerCard {
            Text("Weekly AI review", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text("Review the last 7 calendar days using aggregate closed-trade results. No notes, symbols, screenshots or trade IDs are sent.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
            SecondaryButton("Preview data for AI review", viewModel::previewWeeklyReview, enabled = !state.loading && !ai.loading)
            ai.preview?.let { summary ->
                Spacer(Modifier.height(12.dp))
                Text("Data sent to Google Gemini through your Firebase project", style = MaterialTheme.typography.titleSmall)
                Text("${summary.start} to ${summary.end} · ${summary.currency}", color = TextSecondary)
                Text("Closed: ${summary.closed} · Wins: ${summary.wins} · Losses: ${summary.losses} · Flat: ${summary.flat}", color = TextSecondary)
                Text("Net P&L: ${if (state.profile.hideAmounts) "••••" else Format.moneySigned(summary.net, summary.currency)} · Followed plan: ${summary.planFollowed}", color = TextSecondary)
                if (state.profile.hideAmounts) Text("Your net P&L is hidden here but will still be sent.", color = Amber, style = MaterialTheme.typography.bodySmall)
                Text("Amounts and counts above will be sent. The service is limited to three requests per UTC day, including unsuccessful requests. Responses are not stored by the app. Provider processing and charges may apply.", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                PrimaryButton("Send data and generate", viewModel::generateWeeklyReview, enabled = !ai.loading, loading = ai.loading)
                TextButton(onClick = viewModel::cancelWeeklyReview, enabled = !ai.loading) { Text("Cancel") }
            }
            ai.error?.let { Text(it, color = Loss, style = MaterialTheme.typography.bodySmall) }
            ai.output?.let { text ->
                Spacer(Modifier.height(12.dp))
                Text("AI-generated review", style = MaterialTheme.typography.titleMedium)
                Text(text, color = TextSecondary)
                Text("AI can be wrong. Check the data and do not treat this as financial advice.", color = TextMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
        ChartFrame("Equity curve", subtitle = "Based on closed trades") { EquityCurve(stats.equityCurve, Modifier.fillMaxWidth().height(150.dp), hideAmounts = state.profile.hideAmounts) }
        LedgerCard {
            InfoRow("Closed trades", "${stats.closedTrades}")
            InfoRow("Win rate", Format.percent(stats.winRate * 100.0))
            InfoRow("Profit factor", Format.ratio(stats.profitFactor))
            InfoRow("Avg win / avg loss", if (state.profile.hideAmounts) "••••" else if (stats.closedTrades == 0) "—" else "${Format.money(stats.avgWin, state.currency)} / ${Format.money(stats.avgLoss, state.currency)}")
            InfoRow("Avg win / loss ratio", if (stats.avgLoss > 0) Format.ratio(stats.avgWin / stats.avgLoss) else "—")
            InfoRow("Average R", Format.r(stats.avgR))
            InfoRow("Followed plan", Format.percent(stats.disciplineRate * 100.0))
            InfoRow("Current streak", stats.streakLabel)
        }
        LedgerCard {
            InfoRow("Expectancy", if (state.profile.hideAmounts) "••••" else Format.moneySigned(stats.expectancy, state.currency), valueColor = pnlColor(stats.expectancy))
            InfoRow("Max drawdown", if (state.profile.hideAmounts) "••••" else "${Format.money(stats.maxDrawdown, state.currency, 0)} · ${Format.percent(stats.maxDrawdownPercent)}", valueColor = Loss)
        }
        Text("Strategy insights", style = MaterialTheme.typography.titleLarge)
        Text("Closed trades grouped by their strategy label. Small samples can be misleading.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        if (!state.loading && stats.byStrategy.isEmpty()) {
            LedgerCard { Text("No strategy results yet", style = MaterialTheme.typography.titleMedium); Text("Add a strategy to a closed trade to see its performance here.", color = TextSecondary) }
        }
        stats.byStrategy.forEach { bucket ->
            val animatedRate by animateFloatAsState(bucket.winRate.coerceIn(0f, 1f), tween(700), label = "strategy win rate")
            LedgerCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(bucket.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(if (state.profile.hideAmounts) "••••" else Format.moneySigned(bucket.pnl, state.currency), color = pnlColor(bucket.pnl), style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                Text("${bucket.trades} closed · ${bucket.wins} wins / ${bucket.losses} losses", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                Text("Win rate ${Format.percent(bucket.winRate * 100.0)}", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(progress = animatedRate, modifier = Modifier.fillMaxWidth().height(6.dp), color = Signal, trackColor = SurfaceHighest)
                Spacer(Modifier.height(8.dp))
                Text("Average trade ${if (state.profile.hideAmounts) "••••" else Format.moneySigned(bucket.avgPnl, state.currency)} · Average R ${Format.r(bucket.avgR)}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
        }
        if (stats.byMistake.isNotEmpty()) {
            Text("Net results on tagged trades", style = MaterialTheme.typography.titleLarge)
            Text("Net results by tag; trades may have multiple tags. Tags do not establish causation.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            LedgerCard {
                stats.byMistake.forEach { bucket ->
                    InfoRow(
                        label = "${bucket.label} · ${bucket.trades} trades",
                        value = if (state.profile.hideAmounts) "••••" else Format.moneySigned(bucket.pnl, state.currency),
                        valueColor = pnlColor(bucket.pnl),
                    )
                }
            }
        }
        if (state.hours.isNotEmpty()) {
            Text("Entry hour", style = MaterialTheme.typography.titleLarge)
            Text("Closed-trade net P&L by entry hour · device time zone", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            val largest = state.hours.maxOf { kotlin.math.abs(it.pnl) }.coerceAtLeast(0.01)
            state.hours.forEach { hour ->
                val progress by animateFloatAsState((kotlin.math.abs(hour.pnl) / largest).toFloat().coerceIn(0f, 1f), tween(700), label = "hour performance")
                LedgerCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${hour.hour.toString().padStart(2, '0')}:00 · ${hour.count} trades", style = MaterialTheme.typography.bodyMedium)
                        Text(if (state.profile.hideAmounts) "••••" else Format.moneySigned(hour.pnl, state.currency), color = pnlColor(hour.pnl))
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth().height(6.dp), color = pnlColor(hour.pnl), trackColor = SurfaceHighest)
                }
            }
        }
        if (stats.byWeekday.isNotEmpty()) {
            Text("Day of week", style = MaterialTheme.typography.titleLarge)
            stats.byWeekday.forEach { bucket -> LedgerCard { InfoRow(bucket.label, if (state.profile.hideAmounts) "••••" else Format.moneySigned(bucket.pnl, state.currency)); Text("${bucket.trades} closed trades", color = TextSecondary, style = MaterialTheme.typography.bodySmall) } }
        }
        if (state.mistakeLosses.isNotEmpty()) {
            Text("Losses on tagged trades", style = MaterialTheme.typography.titleLarge)
            Text("Losses only; tags can overlap. This does not prove a mistake caused the loss.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            state.mistakeLosses.forEach { loss -> LedgerCard {
                InfoRow(loss.mistake.label, if (state.profile.hideAmounts) "••••" else Format.money(loss.loss, state.currency))
                Text("${loss.count} losing trades", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            } }
        }
        TextButton(onClick = onOpenJournal) { Text("Open journal →") }
        Spacer(Modifier.height(30.dp))
    }
}
