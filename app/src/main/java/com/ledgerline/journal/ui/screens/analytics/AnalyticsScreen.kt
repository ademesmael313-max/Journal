package com.ledgerline.journal.ui.screens.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.domain.Bucket
import com.ledgerline.journal.domain.pnl
import com.ledgerline.journal.ui.components.ChartFrame
import com.ledgerline.journal.ui.components.ComparisonBar
import com.ledgerline.journal.ui.components.EmptyState
import com.ledgerline.journal.ui.components.EquityCurve
import com.ledgerline.journal.ui.components.InfoRow
import com.ledgerline.journal.ui.components.LedgerCard
import com.ledgerline.journal.ui.components.LedgerDivider
import com.ledgerline.journal.ui.components.LedgerFilterChip
import com.ledgerline.journal.ui.components.MetricTile
import com.ledgerline.journal.ui.components.PnlBars
import com.ledgerline.journal.ui.components.PrimaryButton
import com.ledgerline.journal.ui.components.ScreenHeader
import com.ledgerline.journal.ui.components.SegmentedControl
import com.ledgerline.journal.ui.components.ShimmerBlock
import com.ledgerline.journal.ui.components.WinRateRing
import com.ledgerline.journal.ui.theme.Loss
import com.ledgerline.journal.ui.theme.Profit
import com.ledgerline.journal.ui.theme.Signal
import com.ledgerline.journal.ui.theme.SignalSoft
import com.ledgerline.journal.ui.theme.TextMuted
import com.ledgerline.journal.ui.theme.TextSecondary
import com.ledgerline.journal.ui.theme.White
import com.ledgerline.journal.ui.theme.pnlColor
import com.ledgerline.journal.ui.theme.staggerIn
import com.ledgerline.journal.util.Format
import kotlin.math.abs

@Composable
fun AnalyticsScreen(viewModel: AnalyticsViewModel, onOpenJournal: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AnalyticsContent(state, onOpenJournal)
}

/** Stateless insights body, split out so it can be rendered in @Preview without a ViewModel. */
@Composable
fun AnalyticsContent(state: AnalyticsUiState, onOpenJournal: () -> Unit) {
    val stats = state.stats
    var chartMode by remember { mutableStateOf("Equity") }

    if (state.loading) {
        InsightsSurface {
            InsightsHeader()
            LedgerCard(
                modifier = Modifier.staggerIn(0),
                corner = 24.dp,
                contentPadding = PaddingValues(16.dp),
            ) {
                ShimmerBlock(Modifier.fillMaxWidth(0.45f).height(13.dp))
                Spacer(Modifier.height(18.dp))
                ShimmerBlock(Modifier.fillMaxWidth().height(140.dp), corner = 14.dp)
                Spacer(Modifier.height(14.dp))
                ShimmerBlock(Modifier.fillMaxWidth(0.3f).height(20.dp))
            }
            Row(
                modifier = Modifier.staggerIn(1),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                repeat(2) {
                    LedgerCard(
                        modifier = Modifier.weight(1f),
                        corner = 22.dp,
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        ShimmerBlock(Modifier.size(92.dp), corner = 46.dp, base = Signal.copy(alpha = 0.10f))
                        Spacer(Modifier.height(10.dp))
                        ShimmerBlock(Modifier.fillMaxWidth(0.5f).height(9.dp))
                    }
                }
            }
        }
        return
    }

    if (stats.isEmpty) {
        InsightsSurface {
            InsightsHeader()
            EmptyState(
                icon = Icons.AutoMirrored.Rounded.ShowChart,
                title = "No insights yet",
                subtitle = "Close your first trade and your patterns will start showing up here.",
                actionLabel = "Open the journal",
                onAction = onOpenJournal,
            )
            Spacer(Modifier.height(96.dp))
        }
        return
    }

    InsightsSurface {
        InsightsHeader()

        LedgerCard(
            modifier = Modifier.staggerIn(0),
            corner = 24.dp,
            contentPadding = PaddingValues(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Performance", style = MaterialTheme.typography.titleSmall, color = White)
                    Text(
                        if (chartMode == "Equity") "Closed trades, cumulative" else "Last 14 days",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(Modifier.width(164.dp)) {
                    SegmentedControl(
                        options = listOf("Equity", "Daily"),
                        selected = chartMode,
                        label = { it },
                        onSelect = { chartMode = it },
                        height = 38.dp,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            if (chartMode == "Equity") {
                EquityCurve(
                    points = stats.equityCurve,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    lineColor = if (stats.netPnl >= 0) Profit else Loss,
                )
            } else {
                PnlBars(
                    items = stats.daily.map { it.day.dayOfMonth.toString() to it.pnl },
                    barHeight = 124.dp,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (state.profile.hideAmounts) "••••" else Format.moneySigned(stats.netPnl, state.currency),
                    style = MaterialTheme.typography.headlineSmall,
                    color = pnlColor(stats.netPnl),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    Format.percent(stats.returnPercent),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "${stats.closedTrades} closed",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        }

        Row(
            modifier = Modifier.staggerIn(1),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LedgerCard(
                modifier = Modifier.weight(1f),
                corner = 22.dp,
                contentPadding = PaddingValues(vertical = 16.dp, horizontal = 12.dp),
            ) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    WinRateRing(
                        percent = stats.winRate,
                        size = 92.dp,
                        ringColor = Profit,
                        caption = "win rate",
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "${stats.wins}W · ${stats.losses}L",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
            }
            LedgerCard(
                modifier = Modifier.weight(1f),
                corner = 22.dp,
                contentPadding = PaddingValues(vertical = 16.dp, horizontal = 12.dp),
            ) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    WinRateRing(
                        percent = stats.disciplineRate,
                        size = 92.dp,
                        ringColor = SignalSoft,
                        caption = "on plan",
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        stats.streakLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(
                label = "Profit factor",
                value = Format.ratio(stats.profitFactor),
                caption = "gross vs losses",
                icon = Icons.AutoMirrored.Rounded.ShowChart,
                tint = SignalSoft,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "Total R",
                value = Format.r(stats.totalR),
                caption = "across all trades",
                icon = Icons.Rounded.EmojiEvents,
                tint = Profit,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(
                label = "Avg win",
                value = if (state.profile.hideAmounts) "••••" else Format.money(stats.avgWin, state.currency, 0),
                caption = "best ${state.hiddenAmountOr(stats.bestTrade?.let { Format.compact(it.pnl, state.currency) } ?: "—")}",
                icon = Icons.Rounded.LocalFireDepartment,
                tint = Profit,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "Avg loss",
                value = if (state.profile.hideAmounts) "••••" else Format.money(stats.avgLoss, state.currency, 0),
                caption = "worst ${state.hiddenAmountOr(stats.worstTrade?.let { Format.compact(it.pnl, state.currency) } ?: "—")}",
                icon = Icons.Rounded.Timer,
                tint = Loss,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(
                label = "Expectancy",
                value = if (state.profile.hideAmounts) "••••" else Format.moneySigned(stats.expectancy, state.currency),
                caption = "average per trade",
                icon = Icons.Rounded.Calculate,
                tint = SignalSoft,
                valueColor = pnlColor(stats.expectancy),
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "Max drawdown",
                value = if (state.profile.hideAmounts) "••••" else Format.money(stats.maxDrawdown, state.currency, 0),
                caption = "${Format.percent(stats.maxDrawdownPercent)} of peak",
                icon = Icons.AutoMirrored.Rounded.TrendingDown,
                tint = Loss,
                valueColor = Loss,
                modifier = Modifier.weight(1f),
            )
        }

        if (stats.byStrategy.isNotEmpty()) {
            ChartFrame(
                title = "By strategy",
                subtitle = "Profit and hit rate per playbook",
                modifier = Modifier.staggerIn(4),
            ) {
                val maxAbs = stats.byStrategy.maxOf { abs(it.pnl) }.coerceAtLeast(1.0)
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    stats.byStrategy.take(6).forEach { bucket ->
                        BucketBar(bucket, maxAbs, state.currency, state.profile.hideAmounts)
                    }
                }
            }
        }

        if (stats.bySession.isNotEmpty()) {
            ChartFrame(
                title = "By session",
                subtitle = "Where your edge actually lives",
                modifier = Modifier.staggerIn(5),
            ) {
                val maxAbs = stats.bySession.maxOf { abs(it.pnl) }.coerceAtLeast(1.0)
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    stats.bySession.take(4).forEach { bucket ->
                        BucketBar(bucket, maxAbs, state.currency, state.profile.hideAmounts)
                    }
                }
            }
        }

        val dimensions = listOf(
            BehaviourDimension("Emotion", stats.byEmotion),
            BehaviourDimension("Weekday", stats.byWeekday),
            BehaviourDimension("Setup", stats.bySetup),
            BehaviourDimension("Timeframe", stats.byTimeframe),
            BehaviourDimension("Focus", stats.byFocus),
            BehaviourDimension("Sleep", stats.bySleep),
        ).filter { it.buckets.isNotEmpty() }
        if (dimensions.isNotEmpty()) {
            var chosen by remember { mutableStateOf<String?>(null) }
            val dimension = dimensions.firstOrNull { it.label == chosen } ?: dimensions.first()
            ChartFrame(
                title = "Behavioral edge",
                subtitle = "P&L and hit rate by how you traded",
                modifier = Modifier.staggerIn(6),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        dimensions.forEach { item ->
                            LedgerFilterChip(
                                selected = item.label == dimension.label,
                                label = item.label,
                                onClick = { chosen = item.label },
                            )
                        }
                    }
                    val maxAbs = dimension.buckets.maxOf { abs(it.pnl) }.coerceAtLeast(1.0)
                    dimension.buckets.take(5).forEach { bucket ->
                        BucketBar(bucket, maxAbs, state.currency, state.profile.hideAmounts)
                    }
                }
            }
        }

        if (stats.byMistake.isNotEmpty()) {
            ChartFrame(
                title = "Cost of mistakes",
                subtitle = "What each tagged habit took from you",
                modifier = Modifier.staggerIn(7),
            ) {
                val worst = stats.byMistake.firstOrNull()
                if (worst != null && worst.pnl < 0) {
                    Text(
                        "${worst.label} trades cost you ${Format.money(abs(worst.pnl), state.currency, 0)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
                }
                val maxAbs = stats.byMistake.maxOf { abs(it.pnl) }.coerceAtLeast(1.0)
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    stats.byMistake.take(5).forEach { bucket ->
                        ComparisonBar(
                            label = bucket.label,
                            valueText = if (state.profile.hideAmounts) "••••" else Format.moneySigned(bucket.pnl, state.currency),
                            fraction = (abs(bucket.pnl) / maxAbs).toFloat(),
                            value = bucket.pnl,
                            caption = "${bucket.trades} trades",
                        )
                    }
                }
            }
        }

        if (stats.closedTrades > 0) {
            LedgerCard(
                modifier = Modifier.staggerIn(7),
                corner = 22.dp,
                contentPadding = PaddingValues(16.dp),
            ) {
                Text("Habits", style = MaterialTheme.typography.titleSmall, color = White)
                Spacer(Modifier.height(6.dp))
                InfoRow("Average hold", Format.duration(stats.avgHoldMillis))
                LedgerDivider()
                InfoRow("Total fees", state.hiddenAmountOr(Format.money(stats.totalFees, state.currency)))
                LedgerDivider()
                InfoRow("Best win streak", "${stats.maxWinStreak}")
                LedgerDivider()
                InfoRow("Worst losing streak", "${stats.maxLossStreak}")
            }
        }

        PrimaryButton(
            text = "Open the journal",
            onClick = onOpenJournal,
            icon = Icons.Rounded.ChevronRight,
            modifier = Modifier.staggerIn(8),
        )

        Spacer(Modifier.height(96.dp))
    }
}

/** One switchable grouping inside the behavioural panel. */
private data class BehaviourDimension(val label: String, val buckets: List<Bucket>)

/** Scroll container shared by the loading and loaded states. */
@Composable
private fun InsightsSurface(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

@Composable
private fun InsightsHeader() {
    Spacer(Modifier.height(8.dp))
    ScreenHeader(
        eyebrow = "The big picture",
        title = "Insights",
        subtitle = "Patterns worth paying attention to.",
    )
}

/** Masks an amount when the profile hides balances. */
private fun AnalyticsUiState.hiddenAmountOr(value: String): String = if (profile.hideAmounts) "••••" else value

@Composable
private fun BucketBar(bucket: Bucket, maxAbs: Double, currency: String, hideAmounts: Boolean) {
    ComparisonBar(
        label = bucket.label,
        valueText = if (hideAmounts) "••••" else Format.moneySigned(bucket.pnl, currency),
        fraction = (abs(bucket.pnl) / maxAbs).toFloat(),
        value = bucket.pnl,
        caption = "${bucket.trades} trades · ${Format.percent(bucket.winRate * 100.0, 0)} wins",
    )
}
