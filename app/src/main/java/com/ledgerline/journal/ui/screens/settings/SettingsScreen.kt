package com.ledgerline.journal.ui.screens.settings

import android.content.Intent
import android.widget.Toast
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.ui.components.*
import com.ledgerline.journal.ui.theme.*

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, guest: Boolean = false, onSignedOut: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    var pendingBackup by remember { mutableStateOf<Uri?>(null) }
    val exportBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { viewModel.exportBackup(context.applicationContext, it) }
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pendingBackup = uri }
    pendingBackup?.let { uri ->
        ConfirmDialog("Restore backup?", "Matching trade IDs and your preferences will be overwritten. Other trades remain. This cannot be undone. Screenshots are not included.", "Restore", { pendingBackup = null; viewModel.importBackup(context.applicationContext, uri) }, { pendingBackup = null })
    }
    var balance by remember(state.profile.startingBalance) { mutableStateOf(state.profile.startingBalance.toString()) }
    var risk by remember(state.profile.riskPercent) { mutableStateOf(state.profile.riskPercent.toString()) }
    state.message?.let { msg -> LaunchedEffect(msg) { Toast.makeText(context, msg, Toast.LENGTH_LONG).show(); viewModel.dismissMessage() } }
    if (confirmDelete) ConfirmDialog("Delete all trades?", "All ${state.tradeCount} trades will be permanently removed from your account.", "Delete all", { confirmDelete = false; viewModel.deleteAllTrades() }, { confirmDelete = false }, destructive = true)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Eyebrow("YOUR SPACE", color = Signal)
        Text("Your journal, your rules.", style = MaterialTheme.typography.headlineMedium)
        LedgerCard { Text(if (guest) "Local guest journal" else state.displayName.ifBlank { "Google account" }, style = MaterialTheme.typography.titleMedium); Text(if (guest) "Stored only on this device; not synced to Google." else state.email, color = TextSecondary) }
        Text("Account preferences", style = MaterialTheme.typography.titleLarge)
        NumberField(balance, { v -> balance = v; v.toDoubleOrNull()?.takeIf { it > 0 }?.let { n -> viewModel.updateProfile { it.copy(startingBalance = n) } } }, "Starting balance")
        NumberField(risk, { v -> risk = v; v.toDoubleOrNull()?.takeIf { it > 0 && it <= 100 }?.let { n -> viewModel.updateProfile { it.copy(riskPercent = n) } } }, "Risk per trade (%)")
        OptionPicker("Currency", UserProfile.CURRENCIES, state.draft.currency, { it }, { v -> v?.let { viewModel.updateProfile { p -> p.copy(currency = it) } } }, allowClear = false)
        SwitchRow("Hide amounts", state.draft.hideAmounts, { v -> viewModel.updateProfile { it.copy(hideAmounts = v) } })
        PrimaryButton("Save preferences", viewModel::saveProfile, enabled = state.dirty && balance.toDoubleOrNull()?.let { it > 0 } == true && risk.toDoubleOrNull()?.let { it > 0 && it <= 100 } == true, loading = state.saving)
        Text("Journal tools", style = MaterialTheme.typography.titleLarge)
        Text("Economic calendar", style = MaterialTheme.typography.titleMedium)
        Text("Check upcoming events on Forex Factory. Opens an external website.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        SecondaryButton("Open economic calendar", {
            val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.forexfactory.com/calendar"))
            try {
                context.startActivity(intent)
            } catch (_: android.content.ActivityNotFoundException) {
                Toast.makeText(context, "No browser is available", Toast.LENGTH_LONG).show()
            }
        })
        SecondaryButton("Share journal as CSV", { val send = Intent(Intent.ACTION_SEND).setType("text/csv").putExtra(Intent.EXTRA_SUBJECT, "Ledgerline journal").putExtra(Intent.EXTRA_TEXT, viewModel.buildCsv()); context.startActivity(Intent.createChooser(send, "Share journal")) })
        Text("File backup", style = MaterialTheme.typography.titleMedium)
        Text("Save a JSON backup to a location you choose, including a Drive folder if available. Screenshots are not included.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        SecondaryButton("Export backup file", { exportBackup.launch("ledgerline-backup.json") }, enabled = state.busyLabel == null)
        SecondaryButton("Restore backup file", { importBackup.launch(arrayOf("application/json", "text/plain")) }, enabled = state.busyLabel == null)
        SecondaryButton("Back up to Google Drive", { viewModel.backupToGoogleDrive() }, enabled = state.busyLabel == null)
        SecondaryButton("Restore from Google Drive", { viewModel.restoreFromGoogleDrive() }, enabled = state.busyLabel == null)
        var notionToken by remember(state.notionToken) { mutableStateOf(state.notionToken) }
        var notionDbId by remember(state.notionDatabaseId) { mutableStateOf(state.notionDatabaseId) }
        LedgerTextField(notionToken, { notionToken = it }, "Notion Integration Token")
        LedgerTextField(notionDbId, { notionDbId = it }, "Notion Database ID")
        SecondaryButton("Save Notion settings", { viewModel.updateNotionConfig(notionToken, notionDbId) }, enabled = state.busyLabel == null)
        SecondaryButton("Sync trades to Notion", { viewModel.syncToNotion() }, enabled = state.busyLabel == null)
        SecondaryButton("Add demo trades", viewModel::addDemoTrades, enabled = state.busyLabel == null)
        SecondaryButton(if (guest) "Leave guest mode" else "Sign out", { viewModel.signOut(); onSignedOut() })
        DangerButton("Delete all trades", { confirmDelete = true }, enabled = state.busyLabel == null && state.tradeCount > 0)
        state.busyLabel?.let { Text(it, color = TextSecondary) }
        Spacer(Modifier.height(32.dp))
    }
}
