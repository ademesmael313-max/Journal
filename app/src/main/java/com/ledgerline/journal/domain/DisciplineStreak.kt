package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Trade
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class DisciplineDay(
    val date: LocalDate,
    val tradeCount: Int,
    val missingChecklistCount: Int,
    val incompleteChecklistCount: Int,
) {
    val disciplined: Boolean get() = missingChecklistCount == 0 && incompleteChecklistCount == 0
}

data class DisciplineStreak(
    val current: Int = 0,
    val best: Int = 0,
    val hasChecklistHistory: Boolean = false,
    /** Most recent trading days first; limited to 14. */
    val recentDays: List<DisciplineDay> = emptyList(),
)

/**
 * Count consecutive trading days through [today]. Days without trades are ignored; future
 * entry dates are excluded. Both open and closed trades count, independently of their P&L.
 * A checklist is evaluated using the same rule membership as the plan comparison.
 */
fun calculateDisciplineStreak(trades: List<Trade>, today: LocalDate, zone: ZoneId): DisciplineStreak {
    val byDate = trades.groupBy { Instant.ofEpochMilli(it.entryTime).atZone(zone).toLocalDate() }
    val days = byDate.asSequence().filter { (date, _) -> !date.isAfter(today) }
        .map { (date, rows) ->
            val statuses = rows.map(::checklistStatus)
            DisciplineDay(date, rows.size, statuses.count { it == ChecklistStatus.NO_CHECKLIST }, statuses.count { it == ChecklistStatus.BROKE })
        }.sortedBy { it.date }.toList()
    var current = 0
    var best = 0
    for (day in days) {
        current = if (day.disciplined) current + 1 else 0
        best = maxOf(best, current)
    }
    return DisciplineStreak(
        current = current,
        best = best,
        hasChecklistHistory = days.any { it.missingChecklistCount < it.tradeCount },
        recentDays = days.takeLast(14).asReversed(),
    )
}
