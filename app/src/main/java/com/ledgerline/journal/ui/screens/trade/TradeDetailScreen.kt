package com.ledgerline.journal.ui.screens.trade

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.domain.*
import com.ledgerline.journal.ui.components.*
import com.ledgerline.journal.ui.theme.*
import com.ledgerline.journal.util.*

@Composable
fun TradeDetailScreen(
    viewModel: TradeDetailViewModel,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onDeleted: (Trade) -> Unit = {},
    onClosed: (CloseTradeReceipt) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirm by remember { mutableStateOf(false) }
    var showCloseSheet by rememberSaveable { mutableStateOf(false) }
    val closing by viewModel.closing.collectAsStateWithLifecycle()
    val closeError by viewModel.closeError.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.events.collect { when (it) {
        is DetailEvent.Deleted -> { onDeleted(it.trade); onBack() }
        is DetailEvent.Duplicated -> { Toast.makeText(context, "Trade duplicated", Toast.LENGTH_SHORT).show(); onBack() }
        is DetailEvent.Closed -> { showCloseSheet = false; onClosed(it.receipt) }
        is DetailEvent.Error -> Toast.makeText(context, it.message, Toast.LENGTH_LONG).show()
    } } }
    if (showCloseSheet) state.trade?.let { trade ->
        CloseTradeSheet(trade, state.currency, state.hideAmounts, closing, closeError,
            onDismiss = { showCloseSheet = false; viewModel.clearCloseError() }, onSave = viewModel::closeTrade)
    }
    if (confirm) ConfirmDialog("Delete trade?", "You can undo this for a moment.", "Delete", { confirm = false; viewModel.delete() }, { confirm = false }, destructive = true)
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        LedgerTopBar("Trade details", onBack = onBack)
        if (state.loading) CircularProgressIndicator()
        if (state.notFound) Text("Trade not found.")
        state.trade?.let { t ->
            Eyebrow("${t.assetClass.label} / ${t.side.label}", color = Signal)
            Text(t.displaySymbol, style = MaterialTheme.typography.headlineLarge)
            LedgerCard {
                Eyebrow(if (t.isOpen) "OPEN POSITION" else "REALIZED P&L")
                Text(if (t.isOpen) "Open" else if (state.hideAmounts) "••••" else Format.moneySigned(t.pnl, state.currency), style = MaterialTheme.typography.headlineMedium, color = if (t.isOpen) Signal else pnlColor(t.pnl))
                if (!t.isOpen) Text("${Format.r(t.r)} · ${t.result.label}", color = TextSecondary)
            }
            LedgerCard {
                InfoRow("Entry", Format.price(t.entryPrice)); InfoRow("Exit", t.exitPrice?.let(Format::price) ?: "—")
                InfoRow("Quantity", Format.quantity(t.quantity)); InfoRow("Stop", t.stopLoss?.let(Format::price) ?: "—")
                InfoRow("Target", t.takeProfit?.let(Format::price) ?: "—"); InfoRow("Fees", Format.money(t.fees, state.currency))
                InfoRow("Entered", TimeUtils.formatDateTime(t.entryTime)); InfoRow("Exited", t.exitTime?.let(TimeUtils::formatDateTime) ?: "—")
            }
            Text("The process", style = MaterialTheme.typography.titleLarge)
            LedgerCard {
                InfoRow("Strategy", t.strategy.ifBlank { "—" }); InfoRow("Setup", t.setup.ifBlank { "—" }); InfoRow("Session", t.session.label)
                InfoRow("Market condition", t.marketCondition?.label ?: "—")
                InfoRow("Emotion before", t.emotion?.label ?: "—"); InfoRow("Emotion after", t.emotionAfter?.label ?: "—")
                InfoRow("Focus", t.focusLevel?.let { "$it / 10" } ?: "—"); InfoRow("Sleep", t.sleepHours?.let { "$it hours" } ?: "—")
                InfoRow("Followed plan", if (t.followedPlan) "Yes" else "No")
                InfoRow("Execution", "${t.rating}/5"); InfoRow("Mistakes", t.mistakes.joinToString { it.short }.ifBlank { "—" })
                InfoRow("Tags", t.tags.joinToString().ifBlank { "—" })
                if (t.wentWell.isNotBlank()) { Spacer(Modifier.height(12.dp)); Text("WHAT WENT WELL", color = TextMuted); Text(t.wentWell) }
                if (t.wentWrong.isNotBlank()) { Spacer(Modifier.height(12.dp)); Text("WHAT WENT WRONG", color = TextMuted); Text(t.wentWrong) }
                if (t.notes.isNotBlank()) { Spacer(Modifier.height(12.dp)); Text("NOTES", color = TextMuted); Text(t.notes) }
            }
            if (t.checklistRules.isNotEmpty()) {
                Text("Checklist · ${t.checklistStrategy}", style = MaterialTheme.typography.titleLarge)
                LedgerCard {
                    t.checklistRules.forEach { rule ->
                        Text("${if (rule in t.checklistCompleted) "✓" else "○"}  $rule", color = if (rule in t.checklistCompleted) Profit else TextSecondary)
                    }
                }
            }
            t.screenshotUri?.let { uri ->
                Text("Screenshot", style = MaterialTheme.typography.titleLarge)
                ScreenshotPreview(uri)
                Text("Available only on the device where it was attached.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            if (t.isOpen) {
                PrimaryButton("Close trade", { viewModel.clearCloseError(); showCloseSheet = true }, enabled = t.brokerNetPnl == null && !closing)
                if (t.brokerNetPnl != null) Text("Broker-reported execution details cannot be changed.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            }
            PrimaryButton("Edit trade", { onEdit(t.id) })
            SecondaryButton("Duplicate as open", viewModel::duplicate)
            DangerButton("Delete trade", { confirm = true })
        }
        Spacer(Modifier.height(24.dp))
    }
}
