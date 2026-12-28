package com.ledgerline.journal.ui.screens.analytics

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.domain.Bucket
import com.ledgerline.journal.domain.PlanComparison
import com.ledgerline.journal.domain.PlanGroup
import com.ledgerline.journal.domain.PLAN_COMPARISON_MIN_TRADES
import com.ledgerline.journal.ui.components.*
import com.ledgerline.journal.ui.theme.*
import com.ledgerline.journal.util.Format
import kotlinx.coroutines.launch

private enum class InsightsTab(val label: String) { PERFORMANCE("Performance"), BEHAVIOR("Behavior"), STRATEGIES("Strategies") }

@Composable
fun AnalyticsScreen(viewModel: AnalyticsViewModel, onOpenJournal: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ai by viewModel.aiReview.collectAsStateWithLifecycle()
    val stats = state.stats
    var tabName by rememberSaveable { mutableStateOf(InsightsTab.PERFORMANCE.name) }
    val tab = InsightsTab.entries.firstOrNull { it.name == tabName } ?: InsightsTab.PERFORMANCE
    val hidden = state.profile.hideAmounts
    val groups = when (tab) {
        InsightsTab.PERFORMANCE -> listOf("Day of week" to stats.byWeekday, "Symbol" to stats.bySymbol, "Session" to stats.bySession, "Timeframe" to stats.byTimeframe)
        InsightsTab.BEHAVIOR -> listOf("Emotion before" to stats.byEmotion, "Mistake tag" to stats.byMistake)
        InsightsTab.STRATEGIES -> listOf("Strategy" to stats.byStrategy, "Setup" to stats.bySetup)
    }
    val finding = selectFinding(groups)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Eyebrow("THE BIG PICTURE", color = SignalSoft)
                Text("Insights", style = MaterialTheme.typography.headlineMedium)
                Text("Patterns worth paying attention to.", color = TextSecondary)
                if (state.loading) CircularProgressIndicator()
                LedgerCard(dominant = true) {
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
                        Text(if (state.profile.hideAmounts) "AI review hidden while amounts are hidden." else text, color = TextSecondary)
                        Text("AI can be wrong. Check the data and do not treat this as financial advice.", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item {
            ScrollableTabRow(selectedTabIndex = tab.ordinal, edgePadding = 0.dp) {
                InsightsTab.entries.forEach { option ->
                    Tab(selected = tab == option, onClick = {
                        if (tab != option) {
                            tabName = option.name
                            scope.launch { listState.scrollToItem(1) }
                        }
                    }, text = { Text(option.label, maxLines = 2) })
                }
            }
        }
        item {
            LedgerCard {
                Text("Key finding", style = MaterialTheme.typography.titleMedium)
                if (state.loading) {
                    Text("Loading results…", color = TextSecondary)
                } else if (finding == null) {
                    Text("Not enough data yet. A group needs at least $MIN_FINDING_TRADES closed trades.", color = TextSecondary)
                } else {
                    val bucket = finding.bucket
                    val amount = if (hidden) "••••" else Format.moneySigned(bucket.avgPnl, state.currency)
                    Text("${finding.group}: ${bucket.label} had the highest average result among eligible groups in this category: $amount per trade across ${bucket.trades} closed trades.", color = TextSecondary)
                }
            }
        }
        when (tab) {
            InsightsTab.PERFORMANCE -> {
                item {
                    ChartFrame("Equity curve", subtitle = "Based on closed trades") {
                        if (hidden) Text("Amounts hidden", color = TextSecondary)
                        else EquityCurve(stats.equityCurve, Modifier.fillMaxWidth().height(150.dp), currency = state.currency)
                    }
                }
                item {
                    LedgerCard {
                        InfoRow("Closed trades", "${stats.closedTrades}")
                        InfoRow("Win rate", Format.percent(stats.winRate * 100.0))
                        InfoRow("Profit factor", Format.ratio(stats.profitFactor))
                        InfoRow("Avg win / avg loss", if (hidden) "••••" else if (stats.closedTrades == 0) "—" else "${Format.money(stats.avgWin, state.currency)} / ${Format.money(stats.avgLoss, state.currency)}")
                        InfoRow("Avg win / loss ratio", if (stats.avgLoss > 0) Format.ratio(stats.avgWin / stats.avgLoss) else "—")
                        InfoRow("Average R", Format.r(stats.avgR))
                        InfoRow("Followed plan", Format.percent(stats.disciplineRate * 100.0))
                        InfoRow("Current streak", stats.streakLabel)
                    }
                }
                item {
                    LedgerCard {
                        InfoRow("Expectancy", if (hidden) "••••" else Format.moneySigned(stats.expectancy, state.currency), valueColor = if (hidden) TextSecondary else pnlColor(stats.expectancy))
                        InfoRow("Max drawdown", if (hidden) "••••" else "${Format.money(stats.maxDrawdown, state.currency, 0)} · ${Format.percent(stats.maxDrawdownPercent)}", valueColor = if (hidden) TextSecondary else Loss)
                    }
                }
                bucketSection("Day of week", stats.byWeekday, state.currency, hidden, "Closed-trade net results by exit day · device time zone")
                if (state.hours.isNotEmpty()) {
                    item { SectionTitle("Entry hour", "Closed-trade net P&L by entry hour · device time zone") }
                    val largest = state.hours.maxOf { kotlin.math.abs(it.pnl) }.coerceAtLeast(0.01)
                    items(state.hours, key = { "hour-${it.hour}" }) { hour ->
                        val progress by animateFloatAsState((kotlin.math.abs(hour.pnl) / largest).toFloat().coerceIn(0f, 1f), tween(700), label = "hour performance")
                        LedgerCard {
                            InfoRow("${hour.hour.toString().padStart(2, '0')}:00 · ${hour.count} trades", if (hidden) "••••" else Format.moneySigned(hour.pnl, state.currency), valueColor = if (hidden) TextSecondary else pnlColor(hour.pnl))
                            if (!hidden) {
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth().height(6.dp), color = pnlColor(hour.pnl), trackColor = SurfaceHighest)
                            }
                        }
                    }
                }
                bucketSection("Symbol", stats.bySymbol, state.currency, hidden)
                bucketSection("Session", stats.bySession, state.currency, hidden)
                bucketSection("Timeframe", stats.byTimeframe, state.currency, hidden)
            }
            InsightsTab.BEHAVIOR -> {
                item { PlanComparisonCard(state.planComparison, state.loading, state.currency, hidden) }
                if (stats.byMistake.isNotEmpty()) {
                    item { SectionTitle("Net results on tagged trades", "Net results by tag; trades may have multiple tags. Tags do not establish causation.") }
                    items(stats.byMistake, key = { "tag-${it.key}" }) { bucket -> BucketRow(bucket, state.currency, hidden) }
                }
                if (state.mistakeLosses.isNotEmpty()) {
                    item { SectionTitle("Losses on tagged trades", "Losses only; tags can overlap. This does not prove a mistake caused the loss.") }
                    items(state.mistakeLosses, key = { "loss-${it.mistake.name}" }) { loss ->
                        LedgerCard { InfoRow("${loss.mistake.label} · ${loss.count} losing trades", if (hidden) "••••" else Format.money(loss.loss, state.currency)) }
                    }
                }
                bucketSection("Results by emotion", stats.byEmotion, state.currency, hidden)
            }
            InsightsTab.STRATEGIES -> {
                item { SectionTitle("Strategy insights", "Closed trades grouped by their strategy label. Small samples can be misleading.") }
                if (!state.loading && stats.byStrategy.isEmpty()) {
                    item { LedgerCard { Text("No strategy results yet", style = MaterialTheme.typography.titleMedium); Text("Add a strategy to a closed trade to see its performance here.", color = TextSecondary) } }
                }
                items(stats.byStrategy, key = { "strategy-${it.key}" }) { bucket ->
                    val animatedRate by animateFloatAsState(bucket.winRate.coerceIn(0f, 1f), tween(700), label = "strategy win rate")
                    LedgerCard {
                        InfoRow(bucket.label, if (hidden) "••••" else Format.moneySigned(bucket.pnl, state.currency), valueColor = if (hidden) TextSecondary else pnlColor(bucket.pnl), bold = true)
                        Text("${bucket.trades} closed · ${bucket.wins} wins / ${bucket.losses} losses", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        Text("Win rate ${Format.percent(bucket.winRate * 100.0)}", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(progress = animatedRate, modifier = Modifier.fillMaxWidth().height(6.dp), color = Signal, trackColor = SurfaceHighest)
                        Spacer(Modifier.height(8.dp))
                        Text("Average trade ${if (hidden) "••••" else Format.moneySigned(bucket.avgPnl, state.currency)} · Average R ${Format.r(bucket.avgR)}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                }
                bucketSection("Setup", stats.bySetup, state.currency, hidden)
            }
        }
        item { TextButton(onClick = onOpenJournal) { Text("Open journal →") } }
        item { Spacer(Modifier.height(32.dp)) }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.bucketSection(title: String, buckets: List<Bucket>, currency: String, hidden: Boolean, subtitle: String = "Closed-trade net results") {
    if (buckets.isEmpty()) return
    item { SectionTitle(title, subtitle) }
    items(buckets, key = { "$title-${it.key}" }) { bucket -> BucketRow(bucket, currency, hidden) }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}

@Composable
private fun BucketRow(bucket: Bucket, currency: String, hidden: Boolean) {
    LedgerCard {
        InfoRow("${bucket.label} · ${bucket.trades} closed trades", if (hidden) "••••" else Format.moneySigned(bucket.pnl, currency), valueColor = if (hidden) TextSecondary else pnlColor(bucket.pnl))
    }
}

@Composable
private fun PlanComparisonCard(comparison: PlanComparison, loading: Boolean, currency: String, hidden: Boolean) {
    LedgerCard {
        Text("Checklist and results", style = MaterialTheme.typography.titleLarge)
        Text("Closed trades only · a plan is followed when every checklist rule is checked.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        if (loading) {
            Text("Loading results…", color = TextSecondary)
            return@LedgerCard
        }
        Spacer(Modifier.height(8.dp))
        InfoRow("Followed checklist", "${comparison.followed.tradeCount} trades")
        InfoRow("Broke checklist", "${comparison.broke.tradeCount} trades")
        InfoRow("No checklist · excluded", "${comparison.noChecklist} trades")
        if (!comparison.hasEnoughData) {
            Text("Not enough data to compare yet. Each group needs at least $PLAN_COMPARISON_MIN_TRADES closed trades.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        } else {
            PlanGroupResults("Followed checklist", comparison.followed, currency, hidden)
            PlanGroupResults("Broke checklist", comparison.broke, currency, hidden)
        }
        Spacer(Modifier.height(8.dp))
        Text("Differences are observations, not proof that following the plan caused the results.", color = TextMuted, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        Text("Most often left unchecked", style = MaterialTheme.typography.titleMedium)
        Text("Same rule text is combined across models; each rule counts once per trade.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        if (comparison.uncheckedRules.isEmpty()) {
            Text("No unchecked rules on closed trades yet.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        } else {
            comparison.uncheckedRules.forEach { rule -> InfoRow(rule.rule, "${rule.count} trades") }
        }
    }
}

@Composable
private fun PlanGroupResults(label: String, group: PlanGroup, currency: String, hidden: Boolean) {
    Spacer(Modifier.height(8.dp))
    Text(label, style = MaterialTheme.typography.titleMedium)
    InfoRow("Win rate", Format.percent(group.winRate * 100.0))
    InfoRow("Average R · ${group.rCount} trades", Format.r(group.avgR))
    InfoRow("Average P&L", if (hidden) "••••" else group.avgPnl?.let { Format.moneySigned(it, currency) } ?: "—")
    InfoRow("Net P&L", if (hidden) "••••" else Format.moneySigned(group.netPnl, currency))
}
