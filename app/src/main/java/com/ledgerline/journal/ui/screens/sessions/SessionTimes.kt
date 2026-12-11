package com.ledgerline.journal.ui.screens.sessions

import java.time.*

/** Indicative local business hours; actual broker hours and holidays may differ. */
internal data class SessionDefinition(val name: String, val zone: ZoneId, val openHour: Int, val closeHour: Int)
internal data class SessionWindow(val start: Instant, val end: Instant)
internal data class SessionStatus(val name: String, val active: Boolean, val window: SessionWindow)

internal val sessions = listOf(
    SessionDefinition("Sydney", ZoneId.of("Australia/Sydney"), 8, 17),
    SessionDefinition("Tokyo", ZoneId.of("Asia/Tokyo"), 9, 18),
    SessionDefinition("London", ZoneId.of("Europe/London"), 8, 17),
    SessionDefinition("New York", ZoneId.of("America/New_York"), 8, 17),
)

internal fun sessionWindows(def: SessionDefinition, now: Instant): List<SessionWindow> {
    val today = now.atZone(def.zone).toLocalDate()
    return (-1L..8L).map { today.plusDays(it) }
        .filter { it.dayOfWeek != DayOfWeek.SATURDAY && it.dayOfWeek != DayOfWeek.SUNDAY }
        .map { date ->
            val endDate = if (def.closeHour <= def.openHour) date.plusDays(1) else date
            SessionWindow(date.atTime(def.openHour, 0).atZone(def.zone).toInstant(), endDate.atTime(def.closeHour, 0).atZone(def.zone).toInstant())
        }
}

internal fun statusFor(name: String, windows: List<SessionWindow>, now: Instant): SessionStatus {
    val current = windows.firstOrNull { !now.isBefore(it.start) && now.isBefore(it.end) }
    val window = current ?: windows.first { it.start.isAfter(now) }
    return SessionStatus(name, current != null, window)
}

internal fun sessionStatuses(now: Instant): List<SessionStatus> {
    val windows = sessions.associate { it.name to sessionWindows(it, now) }
    val london = windows.getValue("London")
    val newYork = windows.getValue("New York")
    val overlaps = london.flatMap { l -> newYork.mapNotNull { n ->
        val start = maxOf(l.start, n.start)
        val end = minOf(l.end, n.end)
        if (start.isBefore(end)) SessionWindow(start, end) else null
    } }.sortedBy { it.start }
    return listOf(statusFor("London + New York", overlaps, now)) + sessions.map {
        statusFor(it.name, windows.getValue(it.name), now)
    }
}
