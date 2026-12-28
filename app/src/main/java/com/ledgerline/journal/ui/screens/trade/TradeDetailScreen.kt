package com.ledgerline.journal.ui.screens.trade

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.domain.*
import com.ledgerline.journal.ui.components.*
import com.ledgerline.journal.ui.theme.*
import com.ledgerline.journal.util.*

private enum class DetailTab(val label: String) { NUMBERS("Numbers"), PROCESS("Process"), NOTES("Notes") }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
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
    var confirm by rememberSaveable { mutableStateOf(false) }
    var showCloseSheet by rememberSaveable { mutableStateOf(false) }
    var showImage by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableStateOf(DetailTab.NUMBERS) }
    val listState = rememberLazyListState()
    val closing by viewModel.closing.collectAsStateWithLifecycle()
    val closeError by viewModel.closeError.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.events.collect { when (it) {
        is DetailEvent.Deleted -> { onDeleted(it.trade); onBack() }
        is DetailEvent.Duplicated -> { Toast.makeText(context, "Trade duplicated", Toast.LENGTH_SHORT).show(); onBack() }
        is DetailEvent.Closed -> { showCloseSheet = false; onClosed(it.receipt) }
        is DetailEvent.Error -> Toast.makeText(context, it.message, Toast.LENGTH_LONG).show()
    } } }
    LaunchedEffect(state.hideAmounts) { if (state.hideAmounts) showImage = false }
    if (showCloseSheet) state.trade?.let { trade ->
        CloseTradeSheet(trade, state.currency, state.hideAmounts, closing, closeError,
            onDismiss = { showCloseSheet = false; viewModel.clearCloseError() }, onSave = viewModel::closeTrade)
    }
    if (confirm) ConfirmDialog("Delete trade?", "You can undo this for a moment.", "Delete", { confirm = false; viewModel.delete() }, { confirm = false }, destructive = true)
    if (showImage && !state.hideAmounts) state.trade?.screenshotUri?.let { reference ->
        Dialog(onDismissRequest = { showImage = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                ScreenshotPreview(reference, Modifier.fillMaxSize().padding(top = 56.dp))
                IconButton(onClick = { showImage = false }, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(48.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close screenshot", tint = Color.White)
                }
            }
        }
    }
    // The shared-transition modifier always stays on this root, including while loading.
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text("Trade details") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") } },
                actions = {
                    IconButton(onClick = { state.trade?.let { onEdit(it.id) } }, enabled = state.trade != null) { Icon(Icons.Rounded.Edit, contentDescription = "Edit trade") }
                    Box {
                        IconButton(onClick = { menu = true }, enabled = state.trade != null) { Icon(Icons.Rounded.MoreVert, contentDescription = "More trade actions") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("Duplicate as open") }, onClick = { menu = false; viewModel.duplicate() })
                            DropdownMenuItem(text = { Text("Delete trade") }, onClick = { menu = false; confirm = true })
                        }
                    }
                },
            )
        },
        bottomBar = {
            state.trade?.takeIf { it.isOpen }?.let { trade ->
                Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(horizontal = 16.dp, vertical = 12.dp)) {
                    PrimaryButton("Close trade", { viewModel.clearCloseError(); showCloseSheet = true }, enabled = trade.brokerNetPnl == null && !closing)
                    if (trade.brokerNetPnl != null) Text("Broker-reported execution details cannot be changed.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), state = listState, contentPadding = PaddingValues(bottom = 24.dp)) {
            if (state.loading) item(key = "loading") { Box(Modifier.fillMaxWidth().padding(16.dp)) { CircularProgressIndicator() } }
            if (state.notFound) item(key = "not-found") { Text("Trade not found.", modifier = Modifier.padding(16.dp)) }
            state.trade?.let { trade ->
                item(key = "header") {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Eyebrow("${trade.assetClass.label} / ${trade.side.label}", color = SignalSoft)
                        Text(trade.displaySymbol, style = MaterialTheme.typography.headlineLarge)
                        Text(if (trade.isOpen) "Open position" else "Closed · ${trade.result.label}", color = TextSecondary)
                        Text(if (trade.isOpen) "Open" else if (state.hideAmounts) "••••" else Format.moneySigned(trade.pnl, state.currency),
                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                            color = if (trade.isOpen) SignalSoft else if (state.hideAmounts) TextSecondary else pnlColor(trade.pnl))
                        Text("R multiple · ${if (trade.isOpen) "—" else Format.r(trade.r)}", color = TextSecondary)
                    }
                }
                trade.screenshotUri?.let { reference ->
                    item(key = "screenshot") {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Screenshot", style = MaterialTheme.typography.titleLarge)
                            if (state.hideAmounts) Text("Screenshot hidden while amounts are hidden.", color = TextSecondary)
                            else {
                                Box(Modifier.fillMaxWidth().clickable(onClickLabel = "View screenshot full screen") { showImage = true }) { ScreenshotPreview(reference) }
                                Text("Tap to view full screen · available only on the device where attached.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
                stickyHeader(key = "tabs") {
                    TabRow(selectedTabIndex = selectedTab.ordinal, containerColor = MaterialTheme.colorScheme.background) {
                        DetailTab.entries.forEach { tab -> Tab(selected = selectedTab == tab, onClick = { selectedTab = tab }, text = { Text(tab.label) }) }
                    }
                }
                item(key = "tab-content") {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        when (selectedTab) {
                            DetailTab.NUMBERS -> NumbersTab(trade, state.currency, state.hideAmounts)
                            DetailTab.PROCESS -> ProcessTab(trade)
                            DetailTab.NOTES -> NotesTab(trade)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumbersTab(trade: Trade, currency: String, hide: Boolean) {
    fun price(value: Double?): String = if (value == null || value <= 0.0) "—" else if (hide) "••••" else Format.price(value)
    InfoRow("Entry", price(trade.entryPrice))
    InfoRow("Exit", price(trade.exitPrice))
    InfoRow("Stop", price(trade.stopLoss))
    InfoRow("Target", price(trade.takeProfit))
    InfoRow("Size", if (trade.quantity <= 0.0) "—" else if (hide) "••••" else Format.quantity(trade.quantity))
    InfoRow("Fees", if (hide) "••••" else Format.money(trade.fees, currency))
    InfoRow("Entered", if (trade.entryTime > 0) TimeUtils.formatDateTime(trade.entryTime) else "—")
    InfoRow("Exited", trade.exitTime?.takeIf { it > 0 }?.let(TimeUtils::formatDateTime) ?: "—")
    InfoRow("Duration", if (trade.entryTime > 0 && trade.exitTime != null && trade.exitTime >= trade.entryTime) Format.duration(trade.exitTime - trade.entryTime) else "—")
}

@Composable
private fun ProcessTab(trade: Trade) {
    if (trade.strategy.isBlank() && trade.setup.isBlank() && trade.checklistRules.isEmpty() && trade.emotion == null && trade.emotionAfter == null && trade.marketCondition == null && trade.focusLevel == null && trade.sleepHours == null && trade.mistakes.isEmpty()) {
        Text("No additional process details recorded.", color = TextSecondary)
    }
    InfoRow("Strategy", trade.strategy.ifBlank { "—" })
    InfoRow("Setup", trade.setup.ifBlank { "—" })
    InfoRow("Session", trade.session.label)
    InfoRow("Market condition", trade.marketCondition?.label ?: "—")
    InfoRow("Emotion before", trade.emotion?.label ?: "—")
    InfoRow("Emotion after", trade.emotionAfter?.label ?: "—")
    InfoRow("Focus", trade.focusLevel?.let { "$it / 10" } ?: "—")
    InfoRow("Sleep", trade.sleepHours?.let { "$it hours" } ?: "—")
    InfoRow("Followed plan", if (trade.followedPlan) "Yes" else "No")
    InfoRow("Execution", "${trade.rating}/5")
    InfoRow("Mistakes", trade.mistakes.joinToString { it.short }.ifBlank { "—" })
    InfoRow("Checklist", if (trade.checklistRules.isEmpty()) "—" else trade.checklistStrategy.ifBlank { "—" })
    trade.checklistRules.forEach { rule -> Text("${if (rule in trade.checklistCompleted) "✓" else "○"}  $rule", color = if (rule in trade.checklistCompleted) Profit else TextSecondary) }
}

@Composable
private fun NotesTab(trade: Trade) {
    if (trade.wentWell.isBlank() && trade.wentWrong.isBlank() && trade.notes.isBlank() && trade.tags.isEmpty()) Text("No notes or tags recorded.", color = TextSecondary)
    Text("What went well", style = MaterialTheme.typography.titleSmall, color = TextMuted)
    Text(trade.wentWell.ifBlank { "—" })
    Text("What went wrong", style = MaterialTheme.typography.titleSmall, color = TextMuted)
    Text(trade.wentWrong.ifBlank { "—" })
    Text("Notes", style = MaterialTheme.typography.titleSmall, color = TextMuted)
    Text(trade.notes.ifBlank { "—" })
    Text("Tags", style = MaterialTheme.typography.titleSmall, color = TextMuted)
    Text(trade.tags.joinToString().ifBlank { "—" })
}
