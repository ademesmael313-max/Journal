package com.ledgerline.journal.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Date/time helpers. All user-facing formatting happens in the device time zone. */
object TimeUtils {

    fun zone(): ZoneId = ZoneId.systemDefault()

    fun now(): Long = System.currentTimeMillis()

    fun localDateTime(millis: Long): LocalDateTime =
        Instant.ofEpochMilli(millis).atZone(zone()).toLocalDateTime()

    fun localDate(millis: Long): LocalDate = localDateTime(millis).toLocalDate()

    fun localTime(millis: Long): LocalTime = localDateTime(millis).toLocalTime()

    fun millisOf(date: LocalDate, time: LocalTime): Long =
        date.atTime(time).atZone(zone()).toInstant().toEpochMilli()

    /* ---------------- Material3 DatePicker bridges (UTC-midnight millis) ---------------- */

    fun pickerMillisToLocalDate(pickerMillis: Long): LocalDate =
        Instant.ofEpochMilli(pickerMillis).atZone(ZoneOffset.UTC).toLocalDate()

    fun localDateToPickerMillis(date: LocalDate): Long =
        date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    /* ------------------------------ formatting ------------------------------ */

    private val dateTime: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM · HH:mm", Locale.getDefault())
    private val dateOnly: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
    private val shortDate: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
    private val dayAndDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())
    private val timeOnly: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    private val monthShort: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM yy", Locale.getDefault())

    fun formatDateTime(millis: Long): String = dateTime.format(localDateTime(millis))
    fun formatDate(millis: Long): String = dateOnly.format(localDateTime(millis))
    fun formatShortDate(millis: Long): String = shortDate.format(localDateTime(millis))
    fun formatDayAndDate(millis: Long): String = dayAndDate.format(localDateTime(millis))
    fun formatTime(millis: Long): String = timeOnly.format(localDateTime(millis))
    fun formatMonth(year: Int, month: Int): String = monthShort.format(LocalDate.of(year, month, 1))

    /** "Today", "Yesterday" or a short date — used for list section headers. */
    fun dayHeader(millis: Long): String {
        val day = localDate(millis)
        val today = LocalDate.now(zone())
        return when (day) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> dayAndDate.format(localDateTime(millis))
        }
    }

    /** Human readable holding period. */
    fun formatDuration(millis: Long?): String {
        if (millis == null || millis <= 0L) return "—"
        val totalMinutes = millis / 60_000L
        val days = totalMinutes / 1440
        val hours = totalMinutes % 1440 / 60
        val minutes = totalMinutes % 60
        return when {
            days > 0 -> if (hours > 0) "${days}d ${hours}h" else "${days}d"
            hours > 0 -> "${hours}h ${minutes}m"
            else -> "${minutes}m"
        }
    }
}
