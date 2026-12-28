package com.ledgerline.journal.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.domain.pnl
import com.ledgerline.journal.ui.components.LedgerCard
import com.ledgerline.journal.ui.components.LedgerTextField
import com.ledgerline.journal.ui.components.PrimaryButton
import com.ledgerline.journal.ui.screens.home.TradeRow
import com.ledgerline.journal.ui.theme.*
import com.ledgerline.journal.util.Format
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Closed trades are grouped by exit date; open trades do not contribute to P&L. */
internal fun closedTradesByDay(trades: List<Trade>, zone: ZoneId): Map<LocalDate, List<Trade>> =
    trades.filter { !it.isOpen && it.exitTime != null }.groupBy {
        Instant.ofEpochMilli(requireNotNull(it.exitTime)).atZone(zone).toLocalDate()
    }

@Composable
fun JournalCalendar(
    trades: List<Trade>, currency: String, hideAmounts: Boolean, onOpenTrade: (String) -> Unit,
    wentWell: Map<String, String>, improve: Map<String, String>, profileReady: Boolean, reviewSaving: Boolean,
    onSaveReview: (LocalDate, String, String) -> Unit,
) {
    var monthKey by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var selectedKey by rememberSaveable { mutableStateOf<String?>(null) }
    val month = YearMonth.parse(monthKey)
    val selected = selectedKey?.let { LocalDate.parse(it) }
    val days = remember(trades) { closedTradesByDay(trades, ZoneId.systemDefault()) }
    val start = month.atDay(1)
    val firstOffset = start.dayOfWeek.value - 1
    val weeks = (firstOffset + month.lengthOfMonth() + 6) / 7
    val monthTrades = days.filterKeys { YearMonth.from(it) == month }.values.flatten()
    val monthPnl = monthTrades.sumOf { it.pnl }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { monthKey = month.minusMonths(1).toString(); selectedKey = null }) { Text("‹") }
            Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { monthKey = month.plusMonths(1).toString(); selectedKey = null }) { Text("›") }
        }
        Text("${if (hideAmounts) "••••" else Format.moneySigned(monthPnl, currency)} · ${monthTrades.size} closed trades", color = TextSecondary)
        Text("P&L by exit date · tap a day to review", color = TextMuted, style = MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth()) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { Text(it, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = TextSecondary) }
        }
        repeat(weeks) { week ->
            val weekDates = (0..6).mapNotNull { day ->
                val number = week * 7 + day - firstOffset + 1
                if (number in 1..month.lengthOfMonth()) month.atDay(number) else null
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(7) { day ->
                    val number = week * 7 + day - firstOffset + 1
                    val date = if (number in 1..month.lengthOfMonth()) month.atDay(number) else null
                    val dayTrades = date?.let { days[it] }.orEmpty()
                    val pnl = dayTrades.sumOf { it.pnl }
                    val color = when { date == selected -> Signal.copy(alpha = .35f); dayTrades.isEmpty() -> SurfaceLow; pnl > 0 -> Profit.copy(alpha = .18f); pnl < 0 -> Loss.copy(alpha = .18f); else -> SurfaceHigh }
                    Column(Modifier.weight(1f).heightIn(min = 64.dp).background(color, RoundedCornerShape(7.dp)).then(if (date != null) Modifier.clickable { selectedKey = date.toString() } else Modifier).padding(4.dp)) {
                        if (date != null) {
                            Text("$number", style = MaterialTheme.typography.labelSmall)
                            if (dayTrades.isNotEmpty()) {
                                Text(if (hideAmounts) "•••" else Format.compact(pnl, currency), style = MaterialTheme.typography.labelSmall, color = if (date == selected) TextPrimary else pnlColor(pnl), maxLines = 1)
                                Text("${dayTrades.size} tr", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }
            val weekTrades = weekDates.flatMap { days[it].orEmpty() }
            Text("Week ${week + 1} · ${weekTrades.size} trades · ${if (hideAmounts) "••••" else Format.moneySigned(weekTrades.sumOf { it.pnl }, currency)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        selected?.let { date ->
            Text(date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())), style = MaterialTheme.typography.titleMedium)
            val selectedTrades = days[date].orEmpty()
            val planCount = selectedTrades.count { it.followedPlan }
            val checklistTrades = selectedTrades.filter { it.checklistRules.isNotEmpty() }
            val rulesTotal = checklistTrades.sumOf { it.checklistRules.size }
            val rulesChecked = checklistTrades.sumOf { t -> t.checklistRules.count { it in t.checklistCompleted } }
            LedgerCard(dominant = true) {
                Text("Daily review · filtered trades", style = MaterialTheme.typography.titleMedium)
                Text("${selectedTrades.size} closed · ${if (hideAmounts) "••••" else Format.moneySigned(selectedTrades.sumOf { it.pnl }, currency)}", color = TextSecondary)
                Text(if (selectedTrades.isEmpty()) "Plan adherence: —" else "Plan followed: $planCount / ${selectedTrades.size}", color = TextSecondary)
                Text(if (rulesTotal == 0) "Checklist: no rules recorded" else "Checklist: $rulesChecked / $rulesTotal rules checked across ${checklistTrades.size} trades", color = TextSecondary)
            }
            if (profileReady) {
                var positive by rememberSaveable(date.toString()) { mutableStateOf(wentWell[date.toString()].orEmpty()) }
                var lesson by rememberSaveable(date.toString()) { mutableStateOf(improve[date.toString()].orEmpty()) }
                LedgerTextField(positive, { positive = it.take(1000) }, "What went well?", singleLine = false, minLines = 2)
                LedgerTextField(lesson, { lesson = it.take(1000) }, "What will you improve?", singleLine = false, minLines = 2)
                PrimaryButton("Save daily review", { onSaveReview(date, positive, lesson) }, enabled = !reviewSaving, loading = reviewSaving)
            } else Text("Loading your review…", color = TextSecondary)
            if (selectedTrades.isEmpty()) LedgerCard { Text("No closed trades on this day.", color = TextSecondary) }
            selectedTrades.forEach { trade -> TradeRow(trade, currency, hideAmounts) { onOpenTrade(trade.id) } }
        }
    }
}
