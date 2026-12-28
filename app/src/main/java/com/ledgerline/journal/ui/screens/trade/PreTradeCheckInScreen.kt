package com.ledgerline.journal.ui.screens.trade

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import com.ledgerline.journal.data.model.Emotion
import com.ledgerline.journal.domain.CheckInWarning
import com.ledgerline.journal.domain.preTradeWarnings
import com.ledgerline.journal.domain.breakMinutesRemaining
import com.ledgerline.journal.ui.components.ConfirmDialog
import com.ledgerline.journal.ui.components.LedgerCard
import com.ledgerline.journal.ui.components.LedgerTopBar
import com.ledgerline.journal.ui.components.LedgerTextField
import com.ledgerline.journal.ui.components.NumberField
import com.ledgerline.journal.ui.components.OptionPicker
import com.ledgerline.journal.ui.components.PrimaryButton
import com.ledgerline.journal.ui.components.SecondaryButton
import com.ledgerline.journal.ui.theme.Amber
import com.ledgerline.journal.ui.theme.TextSecondary

@Composable
fun PreTradeCheckInScreen(viewModel: TradeEditorViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val step by viewModel.checkInStep.collectAsStateWithLifecycle()
    // Keep trade snapshots and device preference changes live while this screen is visible.
    val journal by viewModel.trades.collectAsStateWithLifecycle()
    val breakRevision by viewModel.breakChanges.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var clockTick by androidx.compose.runtime.remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    androidx.compose.runtime.LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) { clockTick++; delay(30_000) }
        }
    }
    val lossBreak = androidx.compose.runtime.remember(journal, breakRevision, step, clockTick) { viewModel.currentLossBreak() }
    val form = state.form
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    fun goBack() { if (state.hasChanges) confirmDiscard = true else onBack() }
    BackHandler(enabled = state.hasChanges) { goBack() }
    if (confirmDiscard) ConfirmDialog("Discard changes?", "Your unsaved trade changes will be lost.", "Discard", { confirmDiscard = false; onBack() }, { confirmDiscard = false }, destructive = true)
    val warnings = preTradeWarnings(form.emotion, form.focusLevel.toIntOrNull(), form.sleepHours.toDoubleOrNull(), form.checklistRules, form.checklistCompleted)

    Column(
        modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LedgerTopBar("Trade check-in", onBack = ::goBack)
        Text("A moment to reflect", style = MaterialTheme.typography.headlineMedium)
        Text("Before a trade or while logging one, note anything useful. Every answer is optional.", color = TextSecondary)
        if (state.loading) {
            CircularProgressIndicator()
        } else {
            OptionPicker("Emotion", Emotion.entries, form.emotion, { "${it.emoji} ${it.label}" }, { selected -> viewModel.update { it.copy(emotion = selected) } })
            OptionPicker("Focus (1–10)", (1..10).toList(), form.focusLevel.toIntOrNull(), { it.toString() }, { selected -> viewModel.update { it.copy(focusLevel = selected?.toString().orEmpty()) } })
            NumberField(form.sleepHours, { value -> viewModel.update { it.copy(sleepHours = value) } }, "Hours slept (optional)")
            fun chooseStrategy(name: String) {
                viewModel.update { current ->
                    if (name == current.strategy) current else {
                        val rules = state.profile.playbook[name].orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                        current.copy(strategy = name, checklistStrategy = if (rules.isEmpty()) "" else name, checklistRules = rules, checklistCompleted = emptyList())
                    }
                }
            }
            LedgerTextField(form.strategy, ::chooseStrategy, "Strategy (optional)")
            val strategies = (state.profile.strategies + state.profile.playbook.keys.sorted()).distinct()
            if (strategies.isNotEmpty()) {
                OptionPicker("Choose strategy", strategies, form.strategy.takeIf { it in strategies }, { it }, { selected -> chooseStrategy(selected.orEmpty()) })
            }
            if (form.checklistRules.isNotEmpty()) {
                Text("Playbook · ${form.checklistStrategy}", style = MaterialTheme.typography.titleMedium)
                form.checklistRules.forEach { rule ->
                    val checked = rule in form.checklistCompleted
                    Row(
                        Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Checkbox, onValueChange = { selected ->
                            viewModel.update { current -> current.copy(checklistCompleted = if (selected) (current.checklistCompleted + rule).distinct() else current.checklistCompleted - rule) }
                        }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null)
                        Text(rule, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (step == CheckInStep.WARNING && (warnings.isNotEmpty() || lossBreak != null)) {
                LedgerCard(dominant = true) {
                    Text("Consider pausing", color = Amber, style = MaterialTheme.typography.titleMedium)
                    Text("If you're about to trade, you may want to wait. If you're logging a past trade, you can note this context and continue.", color = TextSecondary)
                    lossBreak?.let { pause -> Text("• You may want to take a short break. About ${breakMinutesRemaining(pause)} min remaining.", color = TextSecondary) }
                    warnings.forEach { warning ->
                        val reason = when (warning) {
                            CheckInWarning.EMOTION -> "The selected emotion may affect your decisions."
                            CheckInWarning.SLEEP -> "Sleep was under 6 hours."
                            CheckInWarning.FOCUS -> "Focus was under 5 out of 10."
                            CheckInWarning.UNCHECKED_RULES -> "Some playbook rules are unchecked."
                        }
                        Text("• $reason", color = TextSecondary)
                    }
                }
                PrimaryButton("Log anyway", { viewModel.setCheckInStep(CheckInStep.EDITOR) })
                SecondaryButton("Wait", { viewModel.setCheckInStep(CheckInStep.CHECK_IN) })
            } else {
                PrimaryButton("Continue", { viewModel.setCheckInStep(if (warnings.isEmpty() && viewModel.currentLossBreak() == null) CheckInStep.EDITOR else CheckInStep.WARNING) })
            }
        }
        TextButton(enabled = !state.loading, onClick = {
            viewModel.setCheckInStep(if (viewModel.currentLossBreak() == null) CheckInStep.EDITOR else CheckInStep.WARNING)
        }) { Text("Skip") }
        Spacer(Modifier.height(24.dp))
    }
}
