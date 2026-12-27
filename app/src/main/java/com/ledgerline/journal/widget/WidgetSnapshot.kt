package com.ledgerline.journal.widget

import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.domain.DailyRiskLevel
import com.ledgerline.journal.domain.calculateDailyRisk
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** A rendering model only; it must not be displayed without checking the current owner and date. */
internal data class WidgetSnapshot(
    val owner: String,
    val date: LocalDate,
    val zone: String,
    val updatedAt: Instant,
    val level: DailyRiskLevel,
    val realized: Double?,
    val remaining: Double?,
    val currency: String?,
)

internal fun makeWidgetSnapshot(
    owner: String,
    trades: List<Trade>,
    limit: Double,
    currency: String,
    hideAmounts: Boolean,
    appLockEnabled: Boolean,
    now: Instant,
    zone: ZoneId,
): WidgetSnapshot {
    require(owner.isNotBlank())
    val date = now.atZone(zone).toLocalDate()
    val risk = calculateDailyRisk(trades, limit, date, zone)
    val hidden = hideAmounts || appLockEnabled
    return WidgetSnapshot(
        owner = owner,
        date = date,
        zone = zone.id,
        updatedAt = now,
        level = risk.level,
        realized = risk.realizedNet.takeUnless { hidden },
        remaining = if (!hidden && risk.level != DailyRiskLevel.DISABLED) (risk.limit - risk.loss).coerceAtLeast(0.0) else null,
        currency = currency.takeUnless { hidden },
    )
}

/** Never display a previous day's or another account's figures as current. */
internal fun currentWidgetSnapshot(snapshot: WidgetSnapshot?, currentOwner: String?, now: Instant, zone: ZoneId): WidgetSnapshot? =
    snapshot?.takeIf {
        currentOwner != null && it.owner == currentOwner && it.zone == zone.id &&
            it.date == now.atZone(zone).toLocalDate() && !it.updatedAt.isAfter(now)
    }
