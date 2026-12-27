package com.ledgerline.journal.ui.screens.settings

import android.content.Intent
import android.widget.Toast
import android.net.Uri
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.ledgerline.journal.data.repo.AuthRepository
import com.ledgerline.journal.reminder.ReviewReminder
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
    var mt5Account by remember { mutableStateOf("") }
    var mt5Zone by remember { mutableStateOf("") }
    val mt5Picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.previewMt5(context.applicationContext, it, mt5Account, mt5Zone) }
    }
    var driveOperation by remember { mutableStateOf<String?>(null) }
    var driveConfirmation by remember { mutableStateOf<Pair<String, String>?>(null) }
    val driveChooser = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val action = driveOperation
        driveOperation = null
        val selection = runCatching { GoogleSignIn.getSignedInAccountFromIntent(result.data).getResult(com.google.android.gms.common.api.ApiException::class.java) }
        val account = selection.getOrNull()
        if (action != null && account?.email != null && GoogleSignIn.hasPermissions(account, AuthRepository.DRIVE_APP_DATA_SCOPE)) {
            driveConfirmation = action to account.email!!
        } else {
            Toast.makeText(context, "Google Drive authorization was cancelled or unavailable. Try again.", Toast.LENGTH_LONG).show()
        }
    }
    fun requestDrive(action: String) {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail().requestScopes(AuthRepository.DRIVE_APP_DATA_SCOPE).build()
        driveOperation = action
        try { driveChooser.launch(GoogleSignIn.getClient(context, options).signInIntent) }
        catch (_: android.content.ActivityNotFoundException) {
            driveOperation = null
            Toast.makeText(context, "Google sign-in is not available on this device.", Toast.LENGTH_LONG).show()
        }
    }
    driveConfirmation?.let { (action, email) ->
        val restoring = action == "restore"
        ConfirmDialog(if (restoring) "Restore from Google Drive?" else "Back up to Google Drive?",
            if (restoring) "Use the newest backup in $email? Matching trade IDs and your preferences will be overwritten; other trades remain. Existing screenshot references are kept where possible. This cannot be undone."
            else "Save this journal to $email? Screenshots are not included. A new hidden app-data backup is created each time.",
            if (restoring) "Restore" else "Back up", {
                driveConfirmation = null
                if (restoring) viewModel.restoreFromGoogleDrive(email) else viewModel.backupToGoogleDrive(email)
            }, { driveConfirmation = null })
    }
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
    var dailyLimit by remember(state.profile.dailyLossLimit) { mutableStateOf(state.profile.dailyLossLimit.toString()) }
    var propCurrent by remember(state.profile.propCurrentBalance) { mutableStateOf(state.profile.propCurrentBalance.toString()) }
    var propLoss by remember(state.profile.propMaxLoss) { mutableStateOf(state.profile.propMaxLoss.toString()) }
    var propTarget by remember(state.profile.propProfitTarget) { mutableStateOf(state.profile.propProfitTarget.toString()) }
    state.message?.let { msg -> LaunchedEffect(msg) { Toast.makeText(context, msg, Toast.LENGTH_LONG).show(); viewModel.dismissMessage() } }
    if (confirmDelete) ConfirmDialog("Delete all trades?", "All ${state.tradeCount} trades will be permanently removed from your account.", "Delete all", { confirmDelete = false; viewModel.deleteAllTrades() }, { confirmDelete = false }, destructive = true)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Eyebrow("YOUR SPACE", color = Signal)
        Text("Your journal, your rules.", style = MaterialTheme.typography.headlineMedium)
        LedgerCard { Text(if (guest) "Local guest journal" else state.displayName.ifBlank { "Google account" }, style = MaterialTheme.typography.titleMedium); Text(if (guest) "Stored only on this device; not synced to Google." else state.email, color = TextSecondary) }
        Text("Account preferences", style = MaterialTheme.typography.titleLarge)
        NumberField(balance, { v -> balance = v; v.toDoubleOrNull()?.takeIf { it > 0 }?.let { n -> viewModel.updateProfile { it.copy(startingBalance = n) } } }, "Starting balance")
        NumberField(risk, { v -> risk = v; v.toDoubleOrNull()?.takeIf { it > 0 && it <= 100 }?.let { n -> viewModel.updateProfile { it.copy(riskPercent = n) } } }, "Risk per trade (%)")
        NumberField(dailyLimit, { v -> dailyLimit = v; v.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }?.let { n -> viewModel.updateProfile { it.copy(dailyLossLimit = n) } } }, "Daily net loss warning", supportingText = "Account currency · enter 0 to turn off")
        Text("Risk per trade is also your calculator warning threshold. These are personal alerts, not broker limits.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        OptionPicker("Currency", UserProfile.CURRENCIES, state.draft.currency, { it }, { v -> v?.let { viewModel.updateProfile { p -> p.copy(currency = it) } } }, allowClear = false)
        SwitchRow("Hide amounts", state.draft.hideAmounts, { v -> viewModel.updateProfile { it.copy(hideAmounts = v) } })
        ReviewReminderSettings(guest)
        PrimaryButton("Save preferences", viewModel::saveProfile, enabled = state.dirty && balance.toDoubleOrNull()?.let { it > 0 } == true && risk.toDoubleOrNull()?.let { it > 0 && it <= 100 } == true && dailyLimit.toDoubleOrNull()?.let { it.isFinite() && it >= 0 } == true, loading = state.saving)
        Text("Prop-firm tracker", style = MaterialTheme.typography.titleLarge)
        Text("A manual, fixed-balance estimate using Starting balance above. Update the current balance yourself. It does not connect to your firm or include floating P&L, daily or trailing drawdown rules.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        SwitchRow("Show prop tracker on dashboard", state.draft.propTrackerEnabled, { enabled -> viewModel.updateProfile { it.copy(propTrackerEnabled = enabled) } })
        NumberField(propCurrent, { v -> propCurrent = v; v.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }?.let { n -> viewModel.updateProfile { it.copy(propCurrentBalance = n) } } }, "Current balance (manual)")
        NumberField(propLoss, { v -> propLoss = v; v.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }?.let { n -> viewModel.updateProfile { it.copy(propMaxLoss = n) } } }, "Fixed maximum loss amount")
        NumberField(propTarget, { v -> propTarget = v; v.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }?.let { n -> viewModel.updateProfile { it.copy(propProfitTarget = n) } } }, "Profit target amount")
        PrimaryButton("Save tracker settings", viewModel::saveProfile, enabled = state.dirty && listOf(propCurrent, propLoss, propTarget).all { it.toDoubleOrNull()?.let { n -> n.isFinite() && n >= 0 } == true }, loading = state.saving)
        Text("Trading playbook", style = MaterialTheme.typography.titleLarge)
        Text("Create a model and list its rules, one per line. Apply it from the trade editor. Press Save preferences to keep changes.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        var modelName by remember { mutableStateOf("") }
        var modelRules by remember { mutableStateOf("") }
        LedgerTextField(modelName, { modelName = it.take(80) }, "Model name")
        LedgerTextField(modelRules, { modelRules = it.take(4000) }, "Rules, one per line", singleLine = false, minLines = 3)
        val validRules = modelRules.lines().map { it.trim() }.filter { it.isNotBlank() }.distinct()
        SecondaryButton("Add or update model", {
            val name = modelName.trim()
            viewModel.updateProfile { p -> p.copy(playbook = p.playbook + (name to validRules.joinToString("\n"))) }
            modelName = ""; modelRules = ""
        }, enabled = modelName.isNotBlank() && validRules.isNotEmpty() && validRules.size <= 30)
        state.draft.playbook.toSortedMap().forEach { (name, rules) ->
            LedgerCard {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text("${rules.lines().count { it.isNotBlank() }} rules", color = TextSecondary)
                Row {
                    TextButton(onClick = { modelName = name; modelRules = rules }) { Text("Edit") }
                    TextButton(onClick = { viewModel.updateProfile { p -> p.copy(playbook = p.playbook - name) } }) { Text("Remove") }
                }
            }
        }
        PrimaryButton("Save playbook changes", viewModel::saveProfile, enabled = state.dirty, loading = state.saving)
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
        Text("MT5 closed-position import", style = MaterialTheme.typography.titleMedium)
        Text("Requires a normalized UTF-8 CSV, not the original MT5 HTML report. Use position,symbol,type,volume,open_time,open_price,close_time,close_price,commission,swap,profit as headers. Dates: yyyy.MM.dd HH:mm:ss. Amounts must be in ${state.profile.currency}; commission and swap must be signed. See MT5_IMPORT.md for details.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        LedgerTextField(mt5Account, { mt5Account = it }, "MT5 account identifier", supportingText = "Use the same identifier each time to avoid duplicates")
        LedgerTextField(mt5Zone, { mt5Zone = it }, "Report time zone", supportingText = "IANA zone, e.g. UTC or Europe/Helsinki; confirm broker server time")
        SecondaryButton("Choose MT5 CSV", { mt5Picker.launch(arrayOf("text/*", "application/csv", "application/octet-stream")) }, enabled = state.busyLabel == null && mt5Account.isNotBlank() && mt5Zone.isNotBlank())
        state.mt5Preview?.let { rows ->
            LedgerCard {
                Text("Import preview", style = MaterialTheme.typography.titleMedium)
                Text("${rows.size} new positions · ${state.mt5DuplicateCount} already present", color = TextSecondary)
                Text("Net P&L: ${if (state.profile.hideAmounts) "••••" else com.ledgerline.journal.util.Format.moneySigned(rows.sumOf { it.brokerNetPnl ?: 0.0 }, state.profile.currency)}", color = TextSecondary)
                rows.take(5).forEach { trade ->
                    Text("${trade.symbol} · ${trade.side.label} · ${com.ledgerline.journal.util.TimeUtils.formatDateTime(trade.exitTime ?: 0)} · ${if (state.profile.hideAmounts) "••••" else com.ledgerline.journal.util.Format.moneySigned(trade.brokerNetPnl ?: 0.0, state.profile.currency)}", style = MaterialTheme.typography.bodySmall)
                }
                if (rows.size > 5) Text("Showing first 5 positions", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text("Confirm the time zone, account currency and values against MT5 before importing. All symbols are classified as Forex and can be changed after import.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                SecondaryButton("Import ${rows.size} positions", viewModel::importMt5, enabled = rows.isNotEmpty() && state.busyLabel == null)
                TextButton(onClick = viewModel::cancelMt5Preview) { Text("Cancel") }
            }
        }
        Text("File backup", style = MaterialTheme.typography.titleMedium)
        Text("Save a JSON backup to a location you choose, including a Drive folder if available. Screenshots are not included.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        SecondaryButton("Export backup file", { exportBackup.launch("ledgerline-backup.json") }, enabled = state.busyLabel == null)
        SecondaryButton("Restore backup file", { importBackup.launch(arrayOf("application/json", "text/plain")) }, enabled = state.busyLabel == null)
        Text("Direct Drive backup uses the Google account you select. Each backup creates a new hidden app-data file; restore uses the newest one. Screenshots are not included.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        SecondaryButton("Back up to Google Drive", { requestDrive("backup") }, enabled = state.busyLabel == null)
        SecondaryButton("Restore from Google Drive", { requestDrive("restore") }, enabled = state.busyLabel == null)
        var notionToken by remember(state.notionToken) { mutableStateOf(state.notionToken) }
        var notionDbId by remember(state.notionDatabaseId) { mutableStateOf(state.notionDatabaseId) }
        LedgerTextField(notionToken, { notionToken = it }, "Notion Integration Token")
        LedgerTextField(notionDbId, { notionDbId = it }, "Notion Database ID")
        SecondaryButton("Save Notion settings", { viewModel.updateNotionConfig(notionToken, notionDbId) }, enabled = state.busyLabel == null)
        SecondaryButton("Sync trades to Notion", { viewModel.syncToNotion() }, enabled = state.busyLabel == null)
        SecondaryButton("Add demo trades", viewModel::addDemoTrades, enabled = state.busyLabel == null)
        SecondaryButton(if (guest) "Leave guest mode" else "Sign out", { ReviewReminder.disable(context); viewModel.signOut(); onSignedOut() })
        DangerButton("Delete all trades", { confirmDelete = true }, enabled = state.busyLabel == null && state.tradeCount > 0)
        state.busyLabel?.let { Text(it, color = TextSecondary) }
        Spacer(Modifier.height(32.dp))
    }
}
