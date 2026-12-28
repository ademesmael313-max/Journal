package com.ledgerline.journal.breaks

import android.content.Context
import com.ledgerline.journal.domain.DEFAULT_BREAK_LOSSES
import com.ledgerline.journal.domain.DEFAULT_BREAK_MINUTES
import com.ledgerline.journal.domain.LossBreakSettings
import com.ledgerline.journal.domain.MAX_BREAK_LOSSES
import com.ledgerline.journal.domain.MAX_BREAK_MINUTES
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Device-local only. Settings are device-wide; dismissal is isolated by journal owner and date. */
class LossBreakPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("ledgerline_loss_break", Context.MODE_PRIVATE)
    private val _changes = MutableStateFlow(0L)
    val changes = _changes.asStateFlow()

    fun settings(): LossBreakSettings = LossBreakSettings(
        enabled = prefs.getBoolean("enabled", false),
        lossCount = prefs.getInt("losses", DEFAULT_BREAK_LOSSES).coerceIn(1, MAX_BREAK_LOSSES),
        minutes = prefs.getInt("minutes", DEFAULT_BREAK_MINUTES).coerceIn(1, MAX_BREAK_MINUTES),
    )

    fun save(settings: LossBreakSettings): Boolean {
        if (settings.lossCount !in 1..MAX_BREAK_LOSSES || settings.minutes !in 1..MAX_BREAK_MINUTES) return false
        val saved = prefs.edit().putBoolean("enabled", settings.enabled).putInt("losses", settings.lossCount).putInt("minutes", settings.minutes).commit()
        if (saved) _changes.update { it + 1 }
        return saved
    }

    fun dismissedIds(owner: String, date: LocalDate): Set<String> {
        val prefix = "dismissed:$owner:"
        return if (prefs.getString(prefix + "date", null) == date.toString()) prefs.getStringSet(prefix + "ids", emptySet())?.toSet().orEmpty() else emptySet()
    }

    fun dismiss(owner: String, date: LocalDate, closedIds: Set<String>): Boolean {
        val prefix = "dismissed:$owner:"
        val saved = prefs.edit().putString(prefix + "date", date.toString()).putStringSet(prefix + "ids", closedIds.toSet()).commit()
        if (saved) _changes.update { it + 1 }
        return saved
    }
}
