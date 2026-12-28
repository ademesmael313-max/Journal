package com.ledgerline.journal.ui.screens.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.LedgerlineApp
import com.ledgerline.journal.domain.MAX_BREAK_LOSSES
import com.ledgerline.journal.ui.components.OptionPicker
import com.ledgerline.journal.ui.components.SwitchRow
import com.ledgerline.journal.ui.theme.Loss
import com.ledgerline.journal.ui.theme.TextSecondary

@Composable
fun LossBreakSettings() {
    val context = LocalContext.current
    val store = remember(context) { (context.applicationContext as LedgerlineApp).container.lossBreakPreferences }
    val revision by store.changes.collectAsStateWithLifecycle()
    val current = remember(revision) { store.settings() }
    var error by remember { mutableStateOf(false) }
    fun save(updated: com.ledgerline.journal.domain.LossBreakSettings) { error = !store.save(updated) }
    Text("Break suggestion", style = MaterialTheme.typography.titleLarge)
    Text("Optional and saved on this device. It never prevents you from logging a trade.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
    SwitchRow("Suggest a break after losses", current.enabled, { save(current.copy(enabled = it)) })
    OptionPicker("Consecutive losses", (1..MAX_BREAK_LOSSES).toList(), current.lossCount, { "$it ${if (it == 1) "loss" else "losses"}" }, { v -> v?.let { save(current.copy(lossCount = it)) } }, allowClear = false)
    val minutes = listOf(1, 5, 10, 15, 20, 30, 45, 60, 90, 120, 180, 240)
    OptionPicker("Break length", minutes, current.minutes, { "$it ${if (it == 1) "minute" else "minutes"}" }, { v -> v?.let { save(current.copy(minutes = it)) } }, allowClear = false)
    if (error) Text("Could not save break settings on this device.", color = Loss, style = MaterialTheme.typography.bodySmall)
}
