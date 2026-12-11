package com.ledgerline.journal.ui.screens.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.domain.JournalStats
import com.ledgerline.journal.ui.components.DeltaChip
import com.ledgerline.journal.ui.components.EquityCurve
import com.ledgerline.journal.ui.components.Eyebrow
import com.ledgerline.journal.ui.components.IconTile
import com.ledgerline.journal.ui.components.LedgerCard
import com.ledgerline.journal.ui.components.MetricTile
import com.ledgerline.journal.ui.components.PrimaryButton
import com.ledgerline.journal.ui.components.SectionHeader
import com.ledgerline.journal.ui.components.SkeletonTradeList
import com.ledgerline.journal.ui.components.TradeCard
import com.ledgerline.journal.ui.theme.GlassEdgeSoft
import com.ledgerline.journal.ui.theme.Loss
import com.ledgerline.journal.ui.theme.Motion
import com.ledgerline.journal.ui.theme.Profit
import com.ledgerline.journal.ui.theme.Signal
import com.ledgerline.journal.ui.theme.SignalSoft
import com.ledgerline.journal.ui.theme.SurfaceHigh
import com.ledgerline.journal.ui.theme.TextMuted
import com.ledgerline.journal.ui.theme.TextSecondary
import com.ledgerline.journal.ui.theme.White
import com.ledgerline.journal.ui.theme.pnlColor
import com.ledgerline.journal.ui.theme.staggerIn
import com.ledgerline.journal.util.Format

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenTrade: (String) -> Unit,
    onNewTrade: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenReview: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(state, onOpenTrade, onNewTrade, onOpenJournal, onOpenAnalytics, onOpenReview)
}

/** Stateless dashboard body, split out so it can be rendered in @Preview without a ViewModel. */
@Composable
fun HomeContent(
    state: HomeUiState,
    onOpenTrade: (String) -> Unit,
    onNewTrade: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenReview: () -> Unit = {},
) {
    val stats = state.stats

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(8.dp))

        HomeHeader(displayName = state.profile.displayName, modifier = Modifier.staggerIn(0))

        NetPerformanceCard(
            stats = stats,
            currency = state.currency,
            hideAmounts = state.hideAmounts,
            modifier = Modifier.staggerIn(1),
        )

        Row(
            modifier = Modifier.staggerIn(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetricTile(
                label = "Win rate",
                value = Format.percent(stats.winRate * 100.0, 0),
                caption = "${stats.wins}W · ${stats.losses}L",
                icon = Icons.Rounded.Percent,
                tint = Profit,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "Avg R",
                value = Format.r(stats.avgR),
                caption = "per trade",
                icon = Icons.Rounded.Speed,
                tint = SignalSoft,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.staggerIn(3),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetricTile(
                label = "Profit factor",
                value = Format.ratio(stats.profitFactor),
                caption = "gross vs losses",
                icon = Icons.Rounded.Shield,
                tint = SignalSoft,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "Journal",
                value = "${stats.allTrades}",
                caption = "${stats.openTrades} still open",
                icon = Icons.Rounded.MenuBook,
                tint = Profit,
                modifier = Modifier.weight(1f),
            )
        }

        SectionHeader(
            title = "Recent activity",
            subtitle = if (state.recent.isEmpty()) null else "Your last ${state.recent.size} entries",
            actionLabel = if (state.recent.isEmpty()) null else "See all",
            onAction = onOpenJournal,
            modifier = Modifier.staggerIn(4),
        )

        Crossfade(
            targetState = state.loading,
            animationSpec = tween(300, easing = Motion.Standard),
            label = "homeRecent",
        ) { loading ->
            when {
                loading -> SkeletonTradeList(count = 3)

                state.recent.isEmpty() -> LedgerCard(
                    corner = 24.dp,
                    contentPadding = PaddingValues(18.dp),
                ) {
                    IconTile(Icons.Rounded.Bolt, SignalSoft, size = 42.dp, iconSize = 20.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Your first entry starts here.",
                        style = MaterialTheme.typography.titleMedium,
                        color = White,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Log the trade and the thinking behind it — the numbers follow.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(
                        text = "Add your first trade",
                        onClick = onNewTrade,
                    )
                }

                else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.recent.forEachIndexed { index, trade ->
                        TradeCard(
                            trade = trade,
                            currency = state.currency,
                            hideAmounts = state.hideAmounts,
                            modifier = Modifier.staggerIn(index),
                            onClick = { onOpenTrade(trade.id) },
                        )
                    }
                }
            }
        }

        ReviewCta(onClick = onOpenReview, modifier = Modifier.staggerIn(5))

        InsightsCta(onClick = onOpenAnalytics, modifier = Modifier.staggerIn(6))

        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun HomeHeader(displayName: String, modifier: Modifier = Modifier) {
    val initials = displayName
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Eyebrow("Ledgerline", color = SignalSoft)
            Spacer(Modifier.height(5.dp))
            Text(
                if (displayName.isBlank()) "Welcome back" else "Welcome back, ${displayName.substringBefore(' ')}",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "Trade with intention.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Signal.copy(alpha = 0.35f), SurfaceHigh),
                    ),
                )
                .border(1.dp, Signal.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (initials.isBlank()) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = SignalSoft, modifier = Modifier.size(20.dp))
            } else {
                Text(initials, style = MaterialTheme.typography.titleSmall, color = White)
            }
        }
    }
}

@Composable
private fun NetPerformanceCard(
    stats: JournalStats,
    currency: String,
    hideAmounts: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(28.dp)
    val positive = stats.netPnl >= 0.0
    val trendTint = if (positive) Profit else Loss

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF251C63), Color(0xFF15142B), Color(0xFF0D1018)),
                ),
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Signal.copy(alpha = 0.55f), GlassEdgeSoft, Signal.copy(alpha = 0.12f)),
                ),
                shape,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Signal.copy(alpha = 0.32f), Color.Transparent),
                    ),
                ),
        )
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Eyebrow("Net performance", color = SignalSoft)
                Spacer(Modifier.weight(1f))
                DeltaChip(
                    text = Format.percent(stats.returnPercent),
                    color = if (positive) Profit else Loss,
                    icon = if (positive) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (hideAmounts) "••••••" else Format.moneySigned(stats.netPnl, currency),
                style = MaterialTheme.typography.displayMedium,
                color = if (stats.closedTrades == 0) White else pnlColor(stats.netPnl),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${stats.closedTrades} closed · ${stats.openTrades} open",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )

            Spacer(Modifier.height(14.dp))
            EquityCurve(
                points = stats.equityCurve,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(102.dp),
                lineColor = if (stats.closedTrades == 0) SignalSoft else trendTint,
                showEndDot = stats.closedTrades > 1,
            )
            Spacer(Modifier.height(14.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                HeroMiniStat(
                    label = "Equity",
                    value = if (hideAmounts) "••••" else Format.money(stats.currentEquity, currency, 0),
                    modifier = Modifier.weight(1f),
                )
                HeroDivider()
                HeroMiniStat(
                    label = "Today",
                    value = if (hideAmounts) "••••" else Format.moneySigned(stats.todayPnl, currency, 0),
                    valueColor = if (hideAmounts) White else pnlColor(stats.todayPnl),
                    modifier = Modifier.weight(1f),
                )
                HeroDivider()
                HeroMiniStat(
                    label = "Streak",
                    value = when {
                        stats.currentStreak > 0 -> "${stats.currentStreak}W"
                        stats.currentStreak < 0 -> "${-stats.currentStreak}L"
                        else -> "—"
                    },
                    valueColor = when {
                        stats.currentStreak > 0 -> Profit
                        stats.currentStreak < 0 -> Loss
                        else -> White
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun HeroMiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = White,
) {
    Column(modifier = modifier) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HeroDivider() {
    Box(
        Modifier
            .padding(horizontal = 10.dp)
            .width(1.dp)
            .height(28.dp)
            .background(White.copy(alpha = 0.10f)),
    )
}

@Composable
private fun ReviewCta(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF17203A), Color(0xFF111522)),
                ),
            )
            .border(1.dp, Profit.copy(alpha = 0.22f), shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(Icons.Rounded.RateReview, Profit, size = 40.dp, iconSize = 19.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Daily review", style = MaterialTheme.typography.titleMedium, color = White)
            Spacer(Modifier.height(2.dp))
            Text(
                "Grade the day and set tomorrow's focus.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun InsightsCta(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF1B1740), Color(0xFF12141F)),
                ),
            )
            .border(1.dp, Signal.copy(alpha = 0.25f), shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(Icons.Rounded.AutoAwesome, SignalSoft, size = 40.dp, iconSize = 19.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Go deeper", style = MaterialTheme.typography.titleMedium, color = White)
            Spacer(Modifier.height(2.dp))
            Text(
                "Compare sessions, strategies and emotions.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(20.dp))
    }
}
