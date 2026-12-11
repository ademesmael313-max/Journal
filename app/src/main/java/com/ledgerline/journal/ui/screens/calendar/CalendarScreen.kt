package com.ledgerline.journal.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.domain.DayResult
import com.ledgerline.journal.domain.MonthResult
import com.ledgerline.journal.ui.components.EmptyState
import com.ledgerline.journal.ui.components.Eyebrow
import com.ledgerline.journal.ui.components.LedgerCard
import com.ledgerline.journal.ui.components.LedgerDivider
import com.ledgerline.journal.ui.components.ScreenHeader
import com.ledgerline.journal.ui.components.ShimmerBlock
import com.ledgerline.journal.ui.components.TradeCard
import com.ledgerline.journal.ui.theme.Loss
import com.ledgerline.journal.ui.theme.Profit
import com.ledgerline.journal.ui.theme.Signal
import com.ledgerline.journal.ui.theme.TextMuted
import com.ledgerline.journal.ui.theme.TextSecondary
import com.ledgerline.journal.ui.theme.White
import com.ledgerline.journal.ui.theme.pnlColor
import com.ledgerline.journal.ui.theme.staggerIn
import com.ledgerline.journal.util.Format
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen(viewModel: CalendarViewModel, onOpenTrade: (String) -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CalendarContent(
        state = state,
        onOpenTrade = onOpenTrade,
        onPrevious = viewModel::previousMonth,
        onNext = viewModel::nextMonth,
    )
}

/** Stateless calendar body, split out so it can be rendered in @Preview without a ViewModel. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarContent(
    state: CalendarUiState,
    onOpenTrade: (String) -> Unit = {},
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
) {
    var selected by remember { mutableStateOf<LocalDate?>(null) }
    val month = state.month.month

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        ScreenHeader(
            eyebrow = "The month",
            title = "Calendar",
            subtitle = "Every trading day, side by side.",
        )

        MonthSummary(
            state = state,
            onPrevious = onPrevious,
            onNext = onNext,
            modifier = Modifier.staggerIn(0),
        )

        if (state.loading) {
            LedgerCard(modifier = Modifier.staggerIn(1), corner = 22.dp, contentPadding = PaddingValues(12.dp)) {
                repeat(6) {
                    ShimmerBlock(Modifier.fillMaxWidth().height(38.dp), corner = 10.dp)
                    Spacer(Modifier.height(6.dp))
                }
            }
            return@Column
        }

        if (state.month.isEmpty) {
            EmptyState(
                icon = Icons.Rounded.CalendarMonth,
                title = "No trades this month",
                subtitle = "Pick another month, or close a trade to fill the grid.",
            )
        } else {
            MonthGrid(
                month = month,
                days = state.month.days,
                currency = state.currency,
                hideAmounts = state.hideAmounts,
                onPick = { date ->
                    if (state.days[date]?.isNotEmpty() == true) selected = date
                },
                modifier = Modifier.staggerIn(1),
            )
        }

        Spacer(Modifier.height(96.dp))
    }

    val picked = selected
    val pickedTrades = picked?.let { state.days[it] }.orEmpty()
    if (picked != null && pickedTrades.isNotEmpty()) {
        val day = state.month.days.firstOrNull { it.date == picked }
        ModalBottomSheet(
            onDismissRequest = { selected = null },
            sheetState = rememberModalBottomSheetState(),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Eyebrow(dayName(picked))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            Format.count(pickedTrades.size),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary,
                        )
                    }
                    Text(
                        if (state.hideAmounts) "••••" else Format.moneySigned(day?.pnl ?: 0.0, state.currency),
                        style = MaterialTheme.typography.titleLarge,
                        color = pnlColor(day?.pnl ?: 0.0),
                    )
                }
                LedgerDivider()
                pickedTrades.forEach { trade ->
                    TradeCard(
                        trade = trade,
                        currency = state.currency,
                        hideAmounts = state.hideAmounts,
                        onClick = {
                            selected = null
                            onOpenTrade(trade.id)
                        },
                    )
                }
            }
        }
    }
}

/** Month name with the arrows and the totals for the month on show. */
@Composable
private fun MonthSummary(
    state: CalendarUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val month = state.month
    LedgerCard(modifier = modifier, corner = 22.dp, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Previous month",
                    tint = TextSecondary,
                )
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    month.month.month.getDisplayName(TextStyle.FULL, Locale.getDefault()),
                    style = MaterialTheme.typography.titleMedium,
                    color = White,
                )
                Text("${month.month.year}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
            IconButton(onClick = onNext) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Next month",
                    tint = TextSecondary,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            MonthStat("Net", if (state.hideAmounts) "••••" else Format.moneySigned(month.pnl, state.currency), pnlColor(month.pnl))
            MonthStat("Win rate", if (month.trades == 0) "—" else Format.percent(month.winRate * 100.0, 0), White)
            MonthStat("Days", "${month.tradingDays}", White)
        }
    }
}

@Composable
private fun MonthStat(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = TextMuted, letterSpacing = 0.8.sp)
        Spacer(Modifier.height(3.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, color = color)
    }
}

/** Monday-first grid of the month; days without trades stay quiet. */
@Composable
private fun MonthGrid(
    month: YearMonth,
    days: List<DayResult>,
    currency: String,
    hideAmounts: Boolean,
    onPick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val byDate = remember(days) { days.associateBy { it.date } }
    val first = month.atDay(1)
    val leading = (first.dayOfWeek.value - 1) % 7
    val cells = remember(month) {
        val list = MutableList<LocalDate?>(leading) { null }
        (1..month.lengthOfMonth()).forEach { day -> list += month.atDay(day) }
        while (list.size % 7 != 0) list += null
        list.toList()
    }
    val weekdayLabels = remember {
        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    }

    LedgerCard(modifier = modifier, corner = 22.dp, contentPadding = PaddingValues(10.dp)) {
        Row(Modifier.fillMaxWidth()) {
            weekdayLabels.forEach { label ->
                Text(
                    label.take(1),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    Box(Modifier.weight(1f).padding(2.dp)) {
                        if (date == null) {
                            Spacer(Modifier.fillMaxWidth().aspectRatio(0.86f))
                        } else {
                            DayCell(
                                date = date,
                                day = byDate[date],
                                currency = currency,
                                hideAmounts = hideAmounts,
                                onPick = onPick,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    day: DayResult?,
    currency: String,
    hideAmounts: Boolean,
    onPick: (LocalDate) -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    val pnl = day?.pnl ?: 0.0
    val hasTrades = day != null && day.trades > 0
    val tint = when {
        !hasTrades -> MaterialTheme.colorScheme.surfaceContainerLow
        pnl > 0.005 -> Profit.copy(alpha = 0.18f)
        pnl < -0.005 -> Loss.copy(alpha = 0.18f)
        else -> Signal.copy(alpha = 0.12f)
    }
    val edge = when {
        !hasTrades -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        pnl > 0.005 -> Profit.copy(alpha = 0.45f)
        pnl < -0.005 -> Loss.copy(alpha = 0.45f)
        else -> Signal.copy(alpha = 0.4f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.86f)
            .clip(shape)
            .background(tint)
            .border(1.dp, edge, shape)
            .clickable(enabled = hasTrades) { onPick(date) }
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            "${date.dayOfMonth}",
            style = MaterialTheme.typography.labelSmall,
            color = if (hasTrades) White else TextMuted,
        )
        if (hasTrades && pnl != 0.0) {
            Spacer(Modifier.height(1.dp))
            Text(
                if (hideAmounts) "••" else Format.shortSigned(pnl),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = pnlColor(pnl),
                maxLines = 1,
            )
        }
    }
}

private fun dayName(date: LocalDate): String =
    date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()) + ", " +
        date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()) + " " + date.dayOfMonth
