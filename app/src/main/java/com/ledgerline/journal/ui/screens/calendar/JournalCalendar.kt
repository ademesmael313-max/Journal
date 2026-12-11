package com.ledgerline.journal.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.domain.pnl
import com.ledgerline.journal.ui.components.LedgerCard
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
fun JournalCalendar(trades: List<Trade>, currency: String, hideAmounts: Boolean, onOpenTrade: (String) -> Unit) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf<LocalDate?>(null) }
    val days = remember(trades) { closedTradesByDay(trades, ZoneId.systemDefault()) }
    val start = month.atDay(1)
    val firstOffset = start.dayOfWeek.value - 1
    val weeks = (firstOffset + month.lengthOfMonth() + 6) / 7
    val monthTrades = days.filterKeys { YearMonth.from(it) == month }.values.flatten()
    val monthPnl = monthTrades.sumOf { it.pnl }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { month = month.minusMonths(1); selected = null }) { Text("‹") }
            Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { month = month.plusMonths(1); selected = null }) { Text("›") }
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
                    Column(Modifier.weight(1f).height(65.dp).background(color, RoundedCornerShape(7.dp)).then(if (date != null) Modifier.clickable { selected = date } else Modifier).padding(4.dp)) {
                        if (date != null) {
                            Text("$number", style = MaterialTheme.typography.labelSmall)
                            if (dayTrades.isNotEmpty()) {
                                Text(if (hideAmounts) "•••" else Format.compact(pnl, currency), style = MaterialTheme.typography.labelSmall, color = pnlColor(pnl), maxLines = 1)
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
            if (selectedTrades.isEmpty()) LedgerCard { Text("No closed trades on this day.", color = TextSecondary) }
            selectedTrades.forEach { trade -> TradeRow(trade, currency, hideAmounts) { onOpenTrade(trade.id) } }
        }
    }
}
