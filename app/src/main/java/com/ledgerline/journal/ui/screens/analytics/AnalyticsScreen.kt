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
    val stats = state.stats
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Eyebrow("THE BIG PICTURE", color = Signal)
        Text("Insights", style = MaterialTheme.typography.headlineMedium)
        Text("Patterns worth paying attention to.", color = TextSecondary)
        if (state.loading) CircularProgressIndicator()
        ChartFrame("Equity curve", subtitle = "Based on closed trades") { EquityCurve(stats.equityCurve, Modifier.fillMaxWidth().height(150.dp)) }
        LedgerCard {
            InfoRow("Closed trades", "${stats.closedTrades}")
            InfoRow("Win rate", Format.percent(stats.winRate * 100.0))
            InfoRow("Profit factor", Format.ratio(stats.profitFactor))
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
            Text("Cost of mistakes", style = MaterialTheme.typography.titleLarge)
            Text("Money made or lost on trades that carry each mistake tag, biggest cost first.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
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
        TextButton(onClick = onOpenJournal) { Text("Open journal →") }
        Spacer(Modifier.height(30.dp))
    }
}
