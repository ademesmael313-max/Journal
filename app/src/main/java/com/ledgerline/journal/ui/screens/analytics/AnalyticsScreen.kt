package com.ledgerline.journal.ui.screens.analytics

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
        if (stats.byStrategy.isNotEmpty()) {
            Text("By strategy", style = MaterialTheme.typography.titleLarge)
            stats.byStrategy.take(8).forEach { bucket -> LedgerCard { InfoRow(bucket.label, if (state.profile.hideAmounts) "••••" else Format.moneySigned(bucket.pnl, state.currency)); Text("${bucket.trades} trades · ${Format.percent(bucket.winRate * 100.0)} wins", color = TextSecondary) } }
        }
        TextButton(onClick = onOpenJournal) { Text("Open journal →") }
        Spacer(Modifier.height(30.dp))
    }
}
