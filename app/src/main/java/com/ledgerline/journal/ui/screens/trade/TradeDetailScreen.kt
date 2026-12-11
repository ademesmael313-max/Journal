package com.ledgerline.journal.ui.screens.trade

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.domain.displaySymbol
import com.ledgerline.journal.domain.pnl
import com.ledgerline.journal.domain.r
import com.ledgerline.journal.domain.result
import com.ledgerline.journal.ui.components.AnimatedCheckmark
import com.ledgerline.journal.ui.components.ConfirmDialog
import com.ledgerline.journal.ui.components.DangerButton
import com.ledgerline.journal.ui.components.Eyebrow
import com.ledgerline.journal.ui.components.InfoRow
import com.ledgerline.journal.ui.components.LedgerCard
import com.ledgerline.journal.ui.components.LedgerDivider
import com.ledgerline.journal.ui.components.LedgerTopBar
import com.ledgerline.journal.ui.components.LocalToast
import com.ledgerline.journal.ui.components.Pill
import com.ledgerline.journal.ui.components.PrimaryButton
import com.ledgerline.journal.ui.components.SecondaryButton
import com.ledgerline.journal.ui.components.ShimmerBlock
import com.ledgerline.journal.ui.components.SideBadge
import com.ledgerline.journal.ui.theme.Amber
import com.ledgerline.journal.ui.theme.GlassEdgeSoft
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
import com.ledgerline.journal.util.TimeUtils

@Composable
fun TradeDetailScreen(
    viewModel: TradeDetailViewModel,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onRestore: (Trade) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val toast = LocalToast.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is DetailEvent.Deleted -> onBack()
                is DetailEvent.Duplicated -> {
                    toast?.show("Trade duplicated")
                    onBack()
                }
                is DetailEvent.Error -> toast?.show(event.message)
            }
        }
    }

    TradeDetailContent(
        state = state,
        onBack = onBack,
        onEdit = onEdit,
        onDelete = { trade ->
            viewModel.delete()
            toast?.show("Trade deleted", actionLabel = "Undo") { onRestore(trade) }
        },
        onDuplicate = viewModel::duplicate,
    )
}

/** Stateless detail body, split out so it can be rendered in @Preview without a ViewModel. */
@Composable
fun TradeDetailContent(
    state: TradeDetailUiState,
    onBack: () -> Unit = {},
    onEdit: (String) -> Unit = {},
    onDelete: (Trade) -> Unit = {},
    onDuplicate: () -> Unit = {},
) {
    var confirm by remember { mutableStateOf(false) }

    if (confirm) {
        ConfirmDialog(
            "Delete trade?",
            "You can undo this for a moment.",
            "Delete",
            {
                confirm = false
                state.trade?.let(onDelete)
            },
            { confirm = false },
            destructive = true,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LedgerTopBar("Trade details", onBack = onBack)

        if (state.loading) {
            Column(Modifier.staggerIn(0), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ShimmerBlock(Modifier.size(56.dp), corner = 18.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        ShimmerBlock(Modifier.width(150.dp).height(22.dp))
                        ShimmerBlock(Modifier.width(210.dp).height(10.dp))
                    }
                }
                ShimmerBlock(Modifier.fillMaxWidth().height(150.dp), corner = 26.dp)
                ShimmerBlock(Modifier.fillMaxWidth().height(180.dp), corner = 22.dp)
            }
        }

        if (state.notFound) {
            Text("Trade not found.", color = TextSecondary)
        }

        state.trade?.let { trade ->
            TradeIdentity(trade, modifier = Modifier.staggerIn(0))
            TradeHero(trade, state.currency, state.hideAmounts, modifier = Modifier.staggerIn(1))

            LedgerCard(
                modifier = Modifier.staggerIn(2),
                corner = 22.dp,
                contentPadding = PaddingValues(16.dp),
            ) {
                Eyebrow("The numbers")
                Spacer(Modifier.height(6.dp))
                InfoRow("Entry", Format.price(trade.entryPrice))
                LedgerDivider()
                InfoRow("Exit", trade.exitPrice?.let(Format::price) ?: "—")
                LedgerDivider()
                InfoRow("Quantity", Format.quantity(trade.quantity))
                LedgerDivider()
                InfoRow("Stop", trade.stopLoss?.let(Format::price) ?: "—")
                LedgerDivider()
                InfoRow("Target", trade.takeProfit?.let(Format::price) ?: "—")
                LedgerDivider()
                InfoRow("Fees", Format.money(trade.fees, state.currency))
                LedgerDivider()
                InfoRow("Entered", TimeUtils.formatDateTime(trade.entryTime))
                LedgerDivider()
                InfoRow("Exited", trade.exitTime?.let(TimeUtils::formatDateTime) ?: "—")
            }

            LedgerCard(
                modifier = Modifier.staggerIn(3),
                corner = 22.dp,
                contentPadding = PaddingValues(16.dp),
            ) {
                Eyebrow("The process")
                Spacer(Modifier.height(6.dp))
                InfoRow("Strategy", trade.strategy.ifBlank { "—" })
                LedgerDivider()
                InfoRow("Setup", trade.setup.ifBlank { "—" })
                LedgerDivider()
                InfoRow("Session", trade.session.label)
                LedgerDivider()
                InfoRow("Market condition", trade.marketCondition?.label ?: "—")
                LedgerDivider()
                InfoRow("Emotion", trade.emotion?.let { "${it.emoji} ${it.label}" } ?: "—")
                LedgerDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        "Followed plan",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    if (trade.followedPlan) {
                        AnimatedCheckmark(size = 18.dp)
                        Text("Yes", style = MaterialTheme.typography.bodyMedium, color = Profit)
                    } else {
                        Text("No", style = MaterialTheme.typography.bodyMedium, color = Loss)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Execution", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(Modifier.weight(1f))
                    (1..5).forEach { star ->
                        Icon(
                            if (star <= trade.rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = null,
                            tint = if (star <= trade.rating) Amber else TextMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                if (trade.mistakes.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    FlowPills(trade.mistakes.map { it.short }, Loss)
                }
                if (trade.tags.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FlowPills(trade.tags.map { "#$it" }, SignalSoft)
                }
            }

            val hasReview = trade.focusLevel > 0 || trade.sleepHours > 0.0 ||
                trade.wentWell.isNotBlank() || trade.wentWrong.isNotBlank()
            if (hasReview) {
                LedgerCard(
                    modifier = Modifier.staggerIn(4),
                    corner = 22.dp,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Eyebrow("Mindset & review")
                    Spacer(Modifier.height(6.dp))
                    if (trade.focusLevel > 0) {
                        InfoRow("Focus", "${trade.focusLevel} / 10")
                        LedgerDivider()
                    }
                    if (trade.sleepHours > 0.0) {
                        InfoRow("Sleep", "${Format.quantity(trade.sleepHours)} h")
                        LedgerDivider()
                    }
                    if (trade.wentWell.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text("What went well", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        Spacer(Modifier.height(4.dp))
                        Text(trade.wentWell, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Spacer(Modifier.height(8.dp))
                    }
                    if (trade.wentWrong.isNotBlank()) {
                        if (trade.wentWell.isNotBlank()) LedgerDivider()
                        Spacer(Modifier.height(8.dp))
                        Text("What went wrong", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        Spacer(Modifier.height(4.dp))
                        Text(trade.wentWrong, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }

            if (trade.notes.isNotBlank()) {
                LedgerCard(
                    modifier = Modifier.staggerIn(4),
                    corner = 22.dp,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Eyebrow("Notes")
                    Spacer(Modifier.height(8.dp))
                    Text(trade.notes, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }

            PrimaryButton(
                "Edit trade",
                { onEdit(trade.id) },
                modifier = Modifier.staggerIn(5),
                icon = Icons.Rounded.Edit,
            )
            SecondaryButton(
                "Duplicate as open",
                onDuplicate,
                modifier = Modifier.staggerIn(6),
                icon = Icons.Rounded.ContentCopy,
            )
            DangerButton(
                "Delete trade",
                { confirm = true },
                modifier = Modifier.staggerIn(7),
                icon = Icons.Rounded.DeleteOutline,
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun TradeIdentity(trade: Trade, modifier: Modifier = Modifier) {
    val tint = Color(trade.assetClass.tintHex)
    val monogram = RoundedCornerShape(18.dp)
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(monogram)
                .background(
                    Brush.linearGradient(listOf(tint.copy(alpha = 0.28f), tint.copy(alpha = 0.08f))),
                )
                .border(1.dp, tint.copy(alpha = 0.35f), monogram),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                trade.displaySymbol.take(2).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = tint,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    trade.displaySymbol,
                    style = MaterialTheme.typography.headlineLarge,
                    color = White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(8.dp))
                SideBadge(trade.side)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                listOf(trade.assetClass.label, trade.timeframe.ifBlank { null }, TimeUtils.formatDateTime(trade.entryTime))
                    .filterNotNull()
                    .joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun TradeHero(
    trade: Trade,
    currency: String,
    hideAmounts: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(26.dp)
    val tint = if (trade.isOpen) Signal else pnlColor(trade.pnl)
    val highlight = tint.copy(alpha = 0.28f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(highlight, Color(0xFF141726), Color(0xFF0E1119)),
                ),
            )
            .border(1.dp, Brush.linearGradient(listOf(tint.copy(alpha = 0.45f), GlassEdgeSoft)), shape)
            .padding(18.dp),
    ) {
        Eyebrow(if (trade.isOpen) "Open position" else "Realized P&L", color = tint)
        Spacer(Modifier.height(8.dp))
        Text(
            text = when {
                trade.isOpen -> "Open"
                hideAmounts -> "••••••"
                else -> Format.moneySigned(trade.pnl, currency)
            },
            style = MaterialTheme.typography.displaySmall,
            color = if (trade.isOpen) White else tint,
            maxLines = 1,
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!trade.isOpen) {
                Pill(
                    text = Format.r(trade.r),
                    color = tint.copy(alpha = 0.16f),
                    textColor = tint,
                )
                Spacer(Modifier.width(8.dp))
                Pill(
                    text = trade.result.label,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    textColor = TextSecondary,
                )
            } else {
                Pill(text = "No exit yet", color = Signal.copy(alpha = 0.16f), textColor = SignalSoft)
            }
            Spacer(Modifier.weight(1f))
            Text(
                Format.quantity(trade.quantity) + " @ " + Format.price(trade.entryPrice),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun FlowPills(items: List<String>, tint: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { text ->
                    Pill(
                        text = text,
                        color = tint.copy(alpha = 0.14f),
                        textColor = tint,
                    )
                }
            }
        }
    }
}
