package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.Outcome
import com.ledgerline.journal.data.model.Trade
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

const val DEFAULT_BREAK_LOSSES = 2
const val DEFAULT_BREAK_MINUTES = 15
const val MAX_BREAK_LOSSES = 10
const val MAX_BREAK_MINUTES = 240

data class LossBreakSettings(
    val enabled: Boolean = false,
    val lossCount: Int = DEFAULT_BREAK_LOSSES,
    val minutes: Int = DEFAULT_BREAK_MINUTES,
)

data class LossBreak(val lastTradeId: String, val endsAt: Instant, val remaining: Duration)

/**
 * A dismissal records IDs already closed that local day. This keeps edits/deletions from
 * resurrecting a dismissed break; a newly closed trade can trigger a new one.
 * Equal exit times are ordered by trade ID for deterministic results.
 */
fun calculateLossBreak(
    trades: List<Trade>,
    settings: LossBreakSettings,
    dismissedClosedIds: Set<String>,
    now: Instant,
    zone: ZoneId,
): LossBreak? {
    if (!settings.enabled || settings.lossCount !in 1..MAX_BREAK_LOSSES || settings.minutes !in 1..MAX_BREAK_MINUTES) return null
    val today = now.atZone(zone).toLocalDate()
    val recent = trades.asSequence()
        .filter { !it.isOpen && it.exitTime != null }
        .filter { trade ->
            val exit = Instant.ofEpochMilli(requireNotNull(trade.exitTime))
            !exit.isAfter(now) && exit.atZone(zone).toLocalDate() == today
        }
        .sortedWith(compareBy<Trade> { it.exitTime }.thenBy { it.id })
        .toList()
        .takeLast(settings.lossCount)
    if (recent.size < settings.lossCount || recent.any { it.result != Outcome.LOSS }) return null
    val latest = recent.last()
    if (latest.id in dismissedClosedIds) return null
    val endsAt = Instant.ofEpochMilli(requireNotNull(latest.exitTime)).plusSeconds(settings.minutes * 60L)
    if (!now.isBefore(endsAt)) return null
    return LossBreak(latest.id, endsAt, Duration.between(now, endsAt))
}

/** IDs to remember when a user dismisses; closed trades only, for this local day. */
fun closedTradeIdsOnDate(trades: List<Trade>, now: Instant, zone: ZoneId): Set<String> {
    val today = now.atZone(zone).toLocalDate()
    return trades.asSequence().filter { !it.isOpen && it.exitTime != null }
        .filter { Instant.ofEpochMilli(requireNotNull(it.exitTime)).atZone(zone).toLocalDate() == today }
        .map { it.id }.toSet()
}

fun breakMinutesRemaining(breakState: LossBreak): Long =
    (breakState.remaining.toMillis() + 59_999L) / 60_000L
