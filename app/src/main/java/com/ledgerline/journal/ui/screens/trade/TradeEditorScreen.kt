package com.ledgerline.journal.ui.screens.trade

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.data.model.*
import com.ledgerline.journal.ui.components.*
import com.ledgerline.journal.ui.theme.*
import com.ledgerline.journal.util.Format

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TradeEditorScreen(viewModel: TradeEditorViewModel, onBack: () -> Unit, onSaved: () -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val f = state.form
    val context = LocalContext.current
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState()
    val focus = remember { listOf("symbol", "quantity", "entryPrice", "stopLoss", "takeProfit", "fees", "entryTime", "exitPrice", "exitTime", "focusLevel", "sleepHours", "save").associateWith { FocusRequester() } }
    val bring = remember { focus.keys.associateWith { BringIntoViewRequester() } }
    fun fieldModifier(key: String): Modifier = Modifier.bringIntoViewRequester(bring.getValue(key)).focusRequester(focus.getValue(key))
    fun goBack() {
        if (state.saving) return
        if (state.step != EditorStep.POSITION) viewModel.setStep(EditorStep.entries[state.step.ordinal - 1])
        else if (state.hasChanges) confirmDiscard = true else onBack()
    }
    BackHandler(enabled = state.saving || state.step != EditorStep.POSITION || state.hasChanges) { goBack() }
    if (confirmDiscard) ConfirmDialog("Discard changes?", "Your unsaved trade changes will be lost.", "Discard", { confirmDiscard = false; onBack() }, { confirmDiscard = false }, destructive = true)
    LaunchedEffect(viewModel) { viewModel.events.collect { when (it) {
        EditorEvent.Saved, EditorEvent.Deleted -> onSaved()
        is EditorEvent.Error -> Toast.makeText(context, it.message, Toast.LENGTH_LONG).show()
    } } }
    LaunchedEffect(state.step) { scroll.scrollTo(0) }
    LaunchedEffect(state.focusRequest) {
        val field = state.focusField ?: return@LaunchedEffect
        withFrameNanos { }
        runCatching { bring[field]?.bringIntoView(); focus[field]?.requestFocus() }
    }
    val screenshotPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val saved = runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.contentResolver.openInputStream(uri)?.use { } ?: error("Could not open image")
            }
            saved.onSuccess { viewModel.update { form -> form.copy(screenshotUri = uri.toString()) } }
                .onFailure { Toast.makeText(context, "Could not attach this image. Please choose another.", Toast.LENGTH_LONG).show() }
        }
    }
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding().verticalScroll(scroll).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LedgerTopBar(if (state.isNew) "New trade" else "Edit trade", onBack = ::goBack)
        if (state.loading) { CircularProgressIndicator(); return@Column }
        Text("Step ${state.step.ordinal + 1} of ${EditorStep.entries.size}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        SegmentedControl(EditorStep.entries, state.step, { it.label }, { if (!state.saving) viewModel.setStep(it) }, height = 56.dp)
        when (state.step) {
            EditorStep.POSITION -> {
                Eyebrow("01 / THE POSITION", color = SignalSoft)
                if (state.existing?.brokerNetPnl != null) {
                    Text("Broker-imported execution details are read-only.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    InfoRow("Symbol", f.symbol); InfoRow("Side", f.side.label)
                    OptionPicker("Asset class", AssetClass.entries, f.assetClass, { it.label }, { v -> v?.let { viewModel.update { form -> form.copy(assetClass = it) } } }, allowClear = false)
                    InfoRow("Quantity", f.quantity.ifBlank { "—" }); InfoRow("Entry price", f.entryPrice.ifBlank { "—" })
                    NumberField(f.stopLoss, { v -> viewModel.update { it.copy(stopLoss = v) } }, "Stop loss (optional)", modifier = fieldModifier("stopLoss"), isError = state.errors.containsKey("stopLoss"), supportingText = state.errors["stopLoss"])
                    NumberField(f.takeProfit, { v -> viewModel.update { it.copy(takeProfit = v) } }, "Target (optional)", modifier = fieldModifier("takeProfit"), isError = state.errors.containsKey("takeProfit"), supportingText = state.errors["takeProfit"])
                    InfoRow("Fees", f.fees.ifBlank { "0" })
                    InfoRow("Entry time", com.ledgerline.journal.util.TimeUtils.formatDateTime(f.entryTime))
                    InfoRow("Status", if (f.isClosed) "Closed" else "Open")
                    if (f.isClosed) { InfoRow("Exit price", f.exitPrice.ifBlank { "—" }); InfoRow("Exit time", f.exitTime?.let(com.ledgerline.journal.util.TimeUtils::formatDateTime) ?: "—") }
                    state.errors.filterKeys { it !in setOf("save", "focusLevel", "sleepHours", "stopLoss", "takeProfit") }.forEach { (key, message) ->
                        Text(message, modifier = fieldModifier(key).focusable(), color = Loss)
                    }
                } else {
                    LedgerTextField(f.symbol, { v -> viewModel.update { it.copy(symbol = v) } }, "Symbol", modifier = fieldModifier("symbol"), placeholder = "e.g. BTCUSD", isError = state.errors.containsKey("symbol"), supportingText = state.errors["symbol"])
                    OptionPicker("Asset class", AssetClass.entries, f.assetClass, { it.label }, { v -> v?.let { viewModel.update { form -> form.copy(assetClass = it) } } }, allowClear = false)
                    SegmentedControl(Side.entries, f.side, { it.label }, viewModel::setSide)
                    NumberField(f.quantity, { v -> viewModel.update { it.copy(quantity = v) } }, "Quantity", modifier = fieldModifier("quantity"), isError = state.errors.containsKey("quantity"), supportingText = state.errors["quantity"])
                    NumberField(f.entryPrice, { v -> viewModel.update { it.copy(entryPrice = v) } }, "Entry price", modifier = fieldModifier("entryPrice"), isError = state.errors.containsKey("entryPrice"), supportingText = state.errors["entryPrice"])
                    NumberField(f.stopLoss, { v -> viewModel.update { it.copy(stopLoss = v) } }, "Stop loss (optional)", modifier = fieldModifier("stopLoss"), isError = state.errors.containsKey("stopLoss"), supportingText = state.errors["stopLoss"])
                    NumberField(f.takeProfit, { v -> viewModel.update { it.copy(takeProfit = v) } }, "Target (optional)", modifier = fieldModifier("takeProfit"), isError = state.errors.containsKey("takeProfit"), supportingText = state.errors["takeProfit"])
                    NumberField(f.fees, { v -> viewModel.update { it.copy(fees = v) } }, "Fees", modifier = fieldModifier("fees"), isError = state.errors.containsKey("fees"), supportingText = state.errors["fees"])
                    DateTimeField("Entry time", f.entryTime, { it?.let(viewModel::setEntryTime) }, modifier = fieldModifier("entryTime").focusable(), isError = state.errors.containsKey("entryTime"))
                    state.errors["entryTime"]?.let { Text(it, color = Loss) }
                    SwitchRow("Trade closed", f.isClosed, viewModel::setClosed, subtitle = "Add your exit to calculate performance")
                    if (f.isClosed) {
                        NumberField(f.exitPrice, { v -> viewModel.update { it.copy(exitPrice = v) } }, "Exit price", modifier = fieldModifier("exitPrice"), isError = state.errors.containsKey("exitPrice"), supportingText = state.errors["exitPrice"])
                        DateTimeField("Exit time", f.exitTime, { it?.let(viewModel::setExitTime) }, modifier = fieldModifier("exitTime").focusable(), isError = state.errors.containsKey("exitTime"))
                        state.errors["exitTime"]?.let { Text(it, color = Loss) }
                    }
                }
                if (f.isClosed) {
                    val shownPnl = state.existing?.brokerNetPnl ?: f.riskPlan(state.profile).pnl
                    Text("Net P&L  ${Format.moneySigned(shownPnl, state.currency)}", color = pnlColor(shownPnl))
                } else Text("Net P&L  — (trade is open)", color = TextSecondary)
            }
            EditorStep.PROCESS -> {
                Eyebrow("02 / THE PROCESS", color = SignalSoft)
                LedgerTextField(f.timeframe, { v -> viewModel.update { it.copy(timeframe = v) } }, "Timeframe", placeholder = "e.g. 1H")
                LedgerTextField(f.strategy, { v -> viewModel.update { it.copy(strategy = v) } }, "Strategy")
                if (state.profile.strategies.isNotEmpty()) OptionPicker("Choose strategy", state.profile.strategies, f.strategy.takeIf { it in state.profile.strategies }, { it }, { v -> v?.let { selected -> viewModel.update { it.copy(strategy = selected) } } }, allowClear = false)
                if (state.profile.playbook.isNotEmpty()) {
                    OptionPicker("Playbook model", state.profile.playbook.keys.sorted(), state.selectedModel, { it }, viewModel::selectModel, allowClear = true)
                    SecondaryButton("Apply model to trade", {
                        val name = state.selectedModel ?: return@SecondaryButton
                        val rules = state.profile.playbook[name].orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                        viewModel.update { it.copy(strategy = name, checklistStrategy = name, checklistRules = rules, checklistCompleted = emptyList()) }
                    }, enabled = state.selectedModel != null)
                    Text("Applying a model replaces this trade’s checklist.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                }
                if (f.checklistRules.isNotEmpty()) {
                    Text("Checklist · ${f.checklistStrategy}", style = MaterialTheme.typography.titleMedium)
                    f.checklistRules.forEach { rule -> SwitchRow(rule, rule in f.checklistCompleted, { checked -> viewModel.update { form -> form.copy(checklistCompleted = if (checked) (form.checklistCompleted + rule).distinct() else form.checklistCompleted - rule) } }) }
                }
                LedgerTextField(f.setup, { v -> viewModel.update { it.copy(setup = v) } }, "Setup")
                if (state.profile.setups.isNotEmpty()) OptionPicker("Choose setup", state.profile.setups, f.setup.takeIf { it in state.profile.setups }, { it }, { v -> v?.let { selected -> viewModel.update { it.copy(setup = selected) } } }, allowClear = false)
                OptionPicker("Session", TradeSession.entries, f.session, { it.label }, { v -> v?.let { viewModel.update { form -> form.copy(session = it) } } }, allowClear = false)
                OptionPicker("Market condition", MarketCondition.entries, f.marketCondition, { it.label }, { v -> viewModel.update { it.copy(marketCondition = v) } })
                OptionPicker("Emotion before", Emotion.entries, f.emotion, { "${it.emoji} ${it.label}" }, { v -> viewModel.update { it.copy(emotion = v) } })
                OptionPicker("Emotion after", Emotion.entries, f.emotionAfter, { "${it.emoji} ${it.label}" }, { v -> viewModel.update { it.copy(emotionAfter = v) } })
                NumberField(f.focusLevel, { v -> viewModel.update { it.copy(focusLevel = v) } }, "Focus (1–10, optional)", modifier = fieldModifier("focusLevel"), isError = state.errors.containsKey("focusLevel"), supportingText = state.errors["focusLevel"])
                NumberField(f.sleepHours, { v -> viewModel.update { it.copy(sleepHours = v) } }, "Sleep hours (optional)", modifier = fieldModifier("sleepHours"), isError = state.errors.containsKey("sleepHours"), supportingText = state.errors["sleepHours"])
                SwitchRow("Followed my plan", f.followedPlan, { v -> viewModel.update { it.copy(followedPlan = v) } })
                Text("Execution rating", style = MaterialTheme.typography.titleSmall)
                StarRating(f.rating, { v -> viewModel.update { it.copy(rating = v) } })
                Text("Mistakes", style = MaterialTheme.typography.titleSmall)
                Mistake.entries.chunked(2).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { mistake -> LedgerFilterChip(mistake in f.mistakes, mistake.short, { viewModel.toggleMistake(mistake) }) } } }
            }
            EditorStep.REVIEW -> {
                Eyebrow("03 / THE REVIEW", color = SignalSoft)
                LedgerTextField(f.wentWell, { v -> viewModel.update { it.copy(wentWell = v.take(4000)) } }, "What went well?", singleLine = false, minLines = 2)
                LedgerTextField(f.wentWrong, { v -> viewModel.update { it.copy(wentWrong = v.take(4000)) } }, "What went wrong?", singleLine = false, minLines = 2)
                Text("Tags", style = MaterialTheme.typography.titleSmall)
                f.tags.chunked(2).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { tag -> InputChip(selected = true, onClick = { viewModel.removeTag(tag) }, label = { Text("#$tag") }, trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Remove $tag", modifier = Modifier.size(18.dp)) }) } } }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LedgerTextField(state.tagDraft, viewModel::setTagDraft, "Add a tag", modifier = Modifier.weight(1f))
                    TextButton(onClick = viewModel::addDraftTag, enabled = state.tagDraft.isNotBlank()) { Text("Add") }
                }
                LedgerTextField(f.notes, { v -> viewModel.update { it.copy(notes = v) } }, "Notes", singleLine = false, minLines = 4, placeholder = "What did you learn?")
                SecondaryButton(if (f.screenshotUri.isNullOrBlank()) "Add screenshot" else "Change screenshot", { screenshotPicker.launch(arrayOf("image/*")) })
                if (!f.screenshotUri.isNullOrBlank()) {
                    Text("Screenshot attached", style = MaterialTheme.typography.bodySmall, color = Profit)
                    ScreenshotPreview(f.screenshotUri)
                    Text("Image access is stored on this device only; it is not included in backups.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    SecondaryButton("Remove screenshot", { viewModel.update { form -> form.copy(screenshotUri = null) } })
                }
            }
        }
        state.errors["save"]?.let { Text(it, modifier = fieldModifier("save").focusable(), color = Loss) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            if (state.step != EditorStep.POSITION) TextButton(enabled = !state.saving, onClick = { viewModel.setStep(EditorStep.entries[state.step.ordinal - 1]) }) { Text("Previous") }
            if (state.step != EditorStep.REVIEW) TextButton(enabled = !state.saving, onClick = { viewModel.setStep(EditorStep.entries[state.step.ordinal + 1]) }) { Text("Next") }
        }
        PrimaryButton("Save trade", viewModel::save, loading = state.saving)
        Spacer(Modifier.height(24.dp))
    }
}
