package com.ledgerline.journal.ui.screens.trade

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.data.model.*
import com.ledgerline.journal.ui.components.*
import com.ledgerline.journal.ui.theme.*
import com.ledgerline.journal.util.Format

@Composable
fun TradeEditorScreen(viewModel: TradeEditorViewModel, onBack: () -> Unit, onSaved: () -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val f = state.form
    val context = LocalContext.current
    LaunchedEffect(viewModel) { viewModel.events.collect { when (it) {
        EditorEvent.Saved, EditorEvent.Deleted -> onSaved()
        is EditorEvent.Error -> Toast.makeText(context, it.message, Toast.LENGTH_LONG).show()
    } } }
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LedgerTopBar(if (state.isNew) "New trade" else "Edit trade", onBack = onBack)
        if (state.loading) { CircularProgressIndicator(); return@Column }
        Eyebrow("01 / THE POSITION", color = Signal)
        LedgerTextField(f.symbol, { v -> viewModel.update { it.copy(symbol = v) } }, "Symbol", placeholder = "e.g. BTCUSD", isError = state.errors.containsKey("symbol"), supportingText = state.errors["symbol"])
        OptionPicker("Asset class", AssetClass.entries, f.assetClass, { it.label }, { v -> v?.let { viewModel.update { form -> form.copy(assetClass = it) } } }, allowClear = false)
        SegmentedControl(Side.entries, f.side, { it.label }, viewModel::setSide)
        LedgerTextField(f.timeframe, { v -> viewModel.update { it.copy(timeframe = v) } }, "Timeframe", placeholder = "e.g. 1H")
        NumberField(f.quantity, { v -> viewModel.update { it.copy(quantity = v) } }, "Quantity", isError = state.errors.containsKey("quantity"), supportingText = state.errors["quantity"])
        NumberField(f.entryPrice, { v -> viewModel.update { it.copy(entryPrice = v) } }, "Entry price", isError = state.errors.containsKey("entryPrice"), supportingText = state.errors["entryPrice"])
        NumberField(f.stopLoss, { v -> viewModel.update { it.copy(stopLoss = v) } }, "Stop loss (optional)", isError = state.errors.containsKey("stopLoss"), supportingText = state.errors["stopLoss"])
        NumberField(f.takeProfit, { v -> viewModel.update { it.copy(takeProfit = v) } }, "Target (optional)", isError = state.errors.containsKey("takeProfit"), supportingText = state.errors["takeProfit"])
        NumberField(f.fees, { v -> viewModel.update { it.copy(fees = v) } }, "Fees", isError = state.errors.containsKey("fees"), supportingText = state.errors["fees"])
        DateTimeField("Entry time", f.entryTime, { it?.let(viewModel::setEntryTime) })
        SwitchRow("Trade closed", f.isClosed, viewModel::setClosed, subtitle = "Add your exit to calculate performance")
        if (f.isClosed) {
            NumberField(f.exitPrice, { v -> viewModel.update { it.copy(exitPrice = v) } }, "Exit price", isError = state.errors.containsKey("exitPrice"), supportingText = state.errors["exitPrice"])
            DateTimeField("Exit time", f.exitTime, { it?.let(viewModel::setExitTime) }, isError = state.errors.containsKey("exitTime"))
            state.errors["exitTime"]?.let { Text(it, color = Loss) }
            val shownPnl = state.existing?.brokerNetPnl ?: f.riskPlan(state.profile).pnl
            Text("Net P&L  ${Format.moneySigned(shownPnl, state.currency)}", color = pnlColor(shownPnl))
            if (state.existing?.brokerNetPnl != null) Text("Broker-reported P&L; execution details cannot be edited.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
        Eyebrow("02 / THE PROCESS", color = Signal)
        LedgerTextField(f.strategy, { v -> viewModel.update { it.copy(strategy = v) } }, "Strategy")
        if (state.profile.strategies.isNotEmpty()) {
            OptionPicker("Choose strategy", state.profile.strategies, f.strategy.takeIf { it in state.profile.strategies }, { it }, { v -> v?.let { selected -> viewModel.update { it.copy(strategy = selected) } } }, allowClear = false)
        }
        if (state.profile.playbook.isNotEmpty()) {
            var model by remember { mutableStateOf<String?>(null) }
            OptionPicker("Playbook model", state.profile.playbook.keys.sorted(), model, { it }, { model = it }, allowClear = true)
            SecondaryButton("Apply model to trade", {
                val name = model ?: return@SecondaryButton
                val rules = state.profile.playbook[name].orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                viewModel.update { it.copy(strategy = name, checklistStrategy = name, checklistRules = rules, checklistCompleted = emptyList()) }
            }, enabled = model != null)
            Text("Applying a model replaces this trade’s checklist.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
        if (f.checklistRules.isNotEmpty()) {
            Text("Checklist · ${f.checklistStrategy}", style = MaterialTheme.typography.titleMedium)
            f.checklistRules.forEach { rule ->
                SwitchRow(rule, rule in f.checklistCompleted, { checked ->
                    viewModel.update { form -> form.copy(checklistCompleted = if (checked) (form.checklistCompleted + rule).distinct() else form.checklistCompleted - rule) }
                })
            }
        }
        LedgerTextField(f.setup, { v -> viewModel.update { it.copy(setup = v) } }, "Setup")
        if (state.profile.setups.isNotEmpty()) {
            OptionPicker("Choose setup", state.profile.setups, f.setup.takeIf { it in state.profile.setups }, { it }, { v -> v?.let { selected -> viewModel.update { it.copy(setup = selected) } } }, allowClear = false)
        }
        OptionPicker("Session", TradeSession.entries, f.session, { it.label }, { v -> v?.let { viewModel.update { form -> form.copy(session = it) } } }, allowClear = false)
        OptionPicker("Market condition", MarketCondition.entries, f.marketCondition, { it.label }, { v -> viewModel.update { it.copy(marketCondition = v) } })
        OptionPicker("Emotion before", Emotion.entries, f.emotion, { "${it.emoji} ${it.label}" }, { v -> viewModel.update { it.copy(emotion = v) } })
        OptionPicker("Emotion after", Emotion.entries, f.emotionAfter, { "${it.emoji} ${it.label}" }, { v -> viewModel.update { it.copy(emotionAfter = v) } })
        NumberField(f.focusLevel, { v -> viewModel.update { it.copy(focusLevel = v) } }, "Focus (1–10, optional)", isError = state.errors.containsKey("focusLevel"), supportingText = state.errors["focusLevel"])
        NumberField(f.sleepHours, { v -> viewModel.update { it.copy(sleepHours = v) } }, "Sleep hours (optional)", isError = state.errors.containsKey("sleepHours"), supportingText = state.errors["sleepHours"])
        LedgerTextField(f.wentWell, { v -> viewModel.update { it.copy(wentWell = v.take(4000)) } }, "What went well?", singleLine = false, minLines = 2)
        LedgerTextField(f.wentWrong, { v -> viewModel.update { it.copy(wentWrong = v.take(4000)) } }, "What went wrong?", singleLine = false, minLines = 2)
        SwitchRow("Followed my plan", f.followedPlan, { v -> viewModel.update { it.copy(followedPlan = v) } })
        Text("Execution rating", style = MaterialTheme.typography.titleSmall)
        StarRating(f.rating, { v -> viewModel.update { it.copy(rating = v) } })
        Text("Mistakes", style = MaterialTheme.typography.titleSmall)
        Mistake.entries.chunked(2).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { mistake -> LedgerFilterChip(mistake in f.mistakes, mistake.short, { viewModel.toggleMistake(mistake) }) } } }
        Text("Tags", style = MaterialTheme.typography.titleSmall)
        TagEditor(f.tags, viewModel::addTag, viewModel::removeTag)
        LedgerTextField(f.notes, { v -> viewModel.update { it.copy(notes = v) } }, "Notes", singleLine = false, minLines = 4, placeholder = "What did you learn?")
        val screenshotPicker = androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                val saved = runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    context.contentResolver.openInputStream(uri)?.use { } ?: error("Could not open image")
                }
                saved.onSuccess { viewModel.update { form -> form.copy(screenshotUri = uri.toString()) } }
                    .onFailure { Toast.makeText(context, "Could not attach this image. Please choose another.", Toast.LENGTH_LONG).show() }
            }
        }
        SecondaryButton(
            text = if (f.screenshotUri.isNullOrBlank()) "Add screenshot" else "Change screenshot",
            onClick = { screenshotPicker.launch(arrayOf("image/*")) },
        )
        if (!f.screenshotUri.isNullOrBlank()) {
            Text(
                text = "Screenshot attached",
                style = MaterialTheme.typography.bodySmall,
                color = com.ledgerline.journal.ui.theme.Profit,
            )
            ScreenshotPreview(f.screenshotUri)
            Text("Image access is stored on this device only; it is not included in backups.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            SecondaryButton(
                text = "Remove screenshot",
                onClick = { viewModel.update { form -> form.copy(screenshotUri = null) } },
            )
        }
        state.errors["save"]?.let { Text(it, color = Loss) }
        PrimaryButton("Save trade", viewModel::save, loading = state.saving)
        Spacer(Modifier.height(24.dp))
    }
}
