package com.ledgerline.journal.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.data.repo.AuthRepository
import com.ledgerline.journal.data.repo.SettingsProfilePage
import com.ledgerline.journal.reminder.ReviewReminder
import com.ledgerline.journal.ui.components.*
import com.ledgerline.journal.ui.navigation.Routes
import com.ledgerline.journal.ui.theme.*
import com.ledgerline.journal.util.Format
import com.ledgerline.journal.util.TimeUtils

enum class SettingsPage(val title: String, val route: String) {
    ACCOUNT("Account", Routes.SETTINGS_ACCOUNT), RISK("Risk", Routes.SETTINGS_RISK),
    DATA("Data and backup", Routes.SETTINGS_DATA), INTEGRATIONS("Integrations", Routes.SETTINGS_INTEGRATIONS)
}

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, guest: Boolean, onBack: () -> Unit, onOpen: (SettingsPage) -> Unit, onSignedOut: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmExit by rememberSaveable { mutableStateOf(false) }
    val operationInProgress = state.busyLabel != null || state.saving
    BackHandler(enabled = operationInProgress) { }
    if (confirmExit) ConfirmDialog(if (guest) "Leave guest mode?" else "Sign out?",
        if (guest) "Your guest journal stays on this device. The review reminder will be turned off." else "The review reminder will be turned off.",
        if (guest) "Leave" else "Sign out", {
            confirmExit = false
            ReviewReminder.disable(context)
            viewModel.signOut(onSignedOut)
        }, { confirmExit = false })
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        LedgerTopBar("Settings", onBack = { if (!operationInProgress) onBack() })
        Eyebrow("YOUR SPACE", color = SignalSoft)
        Text("Your journal, your rules.", style = MaterialTheme.typography.headlineMedium)
        LedgerCard(dominant = true) {
            Text(if (guest) "Local guest journal" else state.displayName.ifBlank { "Google account" }, style = MaterialTheme.typography.titleMedium)
            Text(if (guest) "Stored only on this device; not synced to Google." else state.email, color = TextSecondary)
        }
        SettingsPage.entries.forEach { page ->
            LedgerCard {
                val status = when (page) {
                    SettingsPage.ACCOUNT -> "${state.profile.currency} · ${if (state.profile.hideAmounts) "Amounts hidden" else "Amounts visible"} · reminder"
                    SettingsPage.RISK -> "Risk per trade ${state.profile.riskPercent}% · ${if (state.profile.propTrackerEnabled) "tracker on" else "tracker off"}"
                    SettingsPage.DATA -> "${state.tradeCount} trades · import and backups"
                    SettingsPage.INTEGRATIONS -> "Notion ${if (state.notionToken.isNotBlank() && state.notionDatabaseId.isNotBlank()) "configured" else "not configured"} · economic calendar"
                }
                Text(status, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                SecondaryButton(page.title, { onOpen(page) })
            }
        }
        if (state.busyLabel != null) Text("${state.busyLabel} Return to ${SettingsPage.entries.firstOrNull { it.name == state.busyPage }?.title ?: "Settings"} for the result.", color = TextSecondary)
        SecondaryButton(if (guest) "Leave guest mode" else "Sign out", { confirmExit = true }, enabled = state.busyLabel == null && !state.saving)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun SettingsPageScreen(page: SettingsPage, viewModel: SettingsViewModel, guest: Boolean, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    if (state.loading) {
        Column(Modifier.fillMaxSize().padding(16.dp)) { LedgerTopBar(page.title, onBack = onBack); CircularProgressIndicator() }
        return
    }
    when (page) {
        SettingsPage.ACCOUNT -> AccountPage(state, viewModel, guest, onBack)
        SettingsPage.RISK -> RiskPage(state, viewModel, onBack)
        SettingsPage.DATA -> DataPage(state, viewModel, guest, onBack)
        SettingsPage.INTEGRATIONS -> IntegrationsPage(state, viewModel, guest, onBack)
    }
}

@Composable
private fun PageShell(page: SettingsPage, state: SettingsUiState, viewModel: SettingsViewModel, dirty: Boolean, onDiscard: () -> Unit, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    fun leave() {
        if (state.saving) return
        if (dirty) confirmDiscard = true else onBack()
    }
    BackHandler(enabled = dirty || state.saving) { leave() }
    if (confirmDiscard) ConfirmDialog("Discard changes?", "Your unsaved changes on this page will be lost.", "Discard", {
        confirmDiscard = false; onDiscard(); onBack()
    }, { confirmDiscard = false }, destructive = true)
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        LedgerTopBar(page.title, onBack = ::leave)
        state.messages[page.name]?.let { message ->
            LedgerCard { Text(message, color = TextSecondary); TextButton(onClick = { viewModel.dismissMessage(page.name) }) { Text("Dismiss") } }
        }
        if (state.busyPage == page.name && state.busyLabel != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { CircularProgressIndicator(Modifier.size(24.dp)); Text(state.busyLabel, color = TextSecondary) }
        }
        content()
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun AccountPage(state: SettingsUiState, vm: SettingsViewModel, guest: Boolean, onBack: () -> Unit) {
    PageShell(SettingsPage.ACCOUNT, state, vm, state.dirty, vm::discardChanges, onBack) {
        LedgerCard(dominant = true) {
            Text(if (guest) "Local guest journal" else state.displayName.ifBlank { "Google account" }, style = MaterialTheme.typography.titleMedium)
            Text(if (guest) "Your profile is stored on this device, not synced to a Google account." else state.email, color = TextSecondary)
        }
        OptionPicker("Currency", UserProfile.CURRENCIES, state.draft.currency, { it }, { v -> v?.let { vm.updateProfile { p -> p.copy(currency = it) } } }, allowClear = false)
        SwitchRow("Hide amounts", state.draft.hideAmounts, { v -> vm.updateProfile { it.copy(hideAmounts = v) } })
        ReviewReminderSettings(guest)
        PrimaryButton("Save preferences", { vm.saveProfile(SettingsProfilePage.ACCOUNT) }, enabled = state.dirty && state.busyLabel == null, loading = state.saving)
    }
}

@Composable
private fun RiskPage(state: SettingsUiState, vm: SettingsViewModel, onBack: () -> Unit) {
    var balance by rememberSaveable { mutableStateOf(state.draft.startingBalance.toString()) }
    var risk by rememberSaveable { mutableStateOf(state.draft.riskPercent.toString()) }
    var daily by rememberSaveable { mutableStateOf(state.draft.dailyLossLimit.toString()) }
    var current by rememberSaveable { mutableStateOf(state.draft.propCurrentBalance.toString()) }
    var loss by rememberSaveable { mutableStateOf(state.draft.propMaxLoss.toString()) }
    var target by rememberSaveable { mutableStateOf(state.draft.propProfitTarget.toString()) }
    val rawDirty = listOf(balance, risk, daily, current, loss, target).map { it.toDoubleOrNull() } != listOf(state.profile.startingBalance, state.profile.riskPercent, state.profile.dailyLossLimit, state.profile.propCurrentBalance, state.profile.propMaxLoss, state.profile.propProfitTarget)
    fun validPositive(s: String) = s.toDoubleOrNull()?.let { it.isFinite() && it > 0 } == true
    fun validNonnegative(s: String) = s.toDoubleOrNull()?.let { it.isFinite() && it >= 0 } == true
    val valid = validPositive(balance) && validPositive(risk) && (risk.toDoubleOrNull() ?: 101.0) <= 100 && listOf(daily, current, loss, target).all(::validNonnegative)
    PageShell(SettingsPage.RISK, state, vm, state.dirty || rawDirty, vm::discardChanges, onBack) {
        NumberField(balance, { v -> balance = v; v.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }?.let { n -> vm.updateProfile { it.copy(startingBalance = n) } } }, "Starting balance")
        NumberField(risk, { v -> risk = v; v.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 && it <= 100 }?.let { n -> vm.updateProfile { it.copy(riskPercent = n) } } }, "Risk per trade (%)")
        NumberField(daily, { v -> daily = v; v.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }?.let { n -> vm.updateProfile { it.copy(dailyLossLimit = n) } } }, "Daily net loss warning", supportingText = "Account currency · enter 0 to turn off")
        Text("Risk per trade is also your calculator warning threshold. These are personal alerts, not broker limits.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        LossBreakSettings()
        Text("Prop-firm tracker", style = MaterialTheme.typography.titleLarge)
        Text("A manual, fixed-balance estimate using starting balance. Update the current balance yourself. It does not connect to your firm or include floating P&L, daily or trailing drawdown rules.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        SwitchRow("Show prop tracker on dashboard", state.draft.propTrackerEnabled, { enabled -> vm.updateProfile { it.copy(propTrackerEnabled = enabled) } })
        NumberField(current, { v -> current = v; v.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }?.let { n -> vm.updateProfile { it.copy(propCurrentBalance = n) } } }, "Current balance (manual)")
        NumberField(loss, { v -> loss = v; v.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }?.let { n -> vm.updateProfile { it.copy(propMaxLoss = n) } } }, "Fixed maximum loss amount")
        NumberField(target, { v -> target = v; v.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }?.let { n -> vm.updateProfile { it.copy(propProfitTarget = n) } } }, "Profit target amount")
        PrimaryButton("Save risk settings", { vm.saveProfile(SettingsProfilePage.RISK) }, enabled = state.dirty && valid && state.busyLabel == null, loading = state.saving)
        if (!valid) Text("Enter a valid balance and risk percentage, and non-negative finite amounts for the remaining fields.", color = Loss, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun DataPage(state: SettingsUiState, vm: SettingsViewModel, guest: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    var account by rememberSaveable { mutableStateOf("") }
    var zone by rememberSaveable { mutableStateOf("") }
    var driveOperation by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDriveAction by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDriveEmail by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingBackup by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.previewMt5(context.applicationContext, it, account, zone) }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { vm.exportBackup(context.applicationContext, it) }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pendingBackup = uri?.toString() }
    val drive = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val action = driveOperation
        driveOperation = null
        val selected = runCatching { GoogleSignIn.getSignedInAccountFromIntent(result.data).getResult(com.google.android.gms.common.api.ApiException::class.java) }.getOrNull()
        if (action != null && selected?.email != null && GoogleSignIn.hasPermissions(selected, AuthRepository.DRIVE_APP_DATA_SCOPE)) {
            confirmDriveAction = action
            confirmDriveEmail = selected.email
        } else Toast.makeText(context, "Google Drive authorization was cancelled or unavailable. Try again.", Toast.LENGTH_LONG).show()
    }
    fun requestDrive(action: String) {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).requestEmail().requestScopes(AuthRepository.DRIVE_APP_DATA_SCOPE).build()
        driveOperation = action
        try { drive.launch(GoogleSignIn.getClient(context, options).signInIntent) }
        catch (_: android.content.ActivityNotFoundException) {
            driveOperation = null
            Toast.makeText(context, "Google sign-in is not available on this device.", Toast.LENGTH_LONG).show()
        }
    }
    pendingBackup?.let { raw ->
        ConfirmDialog("Restore backup?", "Matching trade IDs and your preferences will be overwritten. Other trades remain. This cannot be undone. Screenshots are not included.", "Restore", { pendingBackup = null; vm.importBackup(context.applicationContext, Uri.parse(raw)) }, { pendingBackup = null }, destructive = true)
    }
    val action = confirmDriveAction
    val email = confirmDriveEmail
    if (action != null && email != null) {
        val restoring = action == "restore"
        ConfirmDialog(if (restoring) "Restore from Google Drive?" else "Back up to Google Drive?",
            if (restoring) "Use the newest backup in $email? Matching trade IDs and your preferences will be overwritten; other trades remain. Existing screenshot references are kept where possible. This cannot be undone."
            else "Save this journal to $email? Screenshots are not included. A new hidden app-data backup is created each time.",
            if (restoring) "Restore" else "Back up", {
                confirmDriveAction = null; confirmDriveEmail = null
                if (restoring) vm.restoreFromGoogleDrive(email) else vm.backupToGoogleDrive(email)
            }, { confirmDriveAction = null; confirmDriveEmail = null }, destructive = restoring)
    }
    if (confirmDelete) ConfirmDialog("Delete all trades?", "All ${state.tradeCount} trades will be permanently removed from ${if (guest) "this device" else "your account"}.", "Delete all", { confirmDelete = false; vm.deleteAllTrades() }, { confirmDelete = false }, destructive = true)
    val available = state.busyLabel == null && !state.saving && driveOperation == null
    val dirty = account.isNotBlank() || zone.isNotBlank() || state.mt5Preview != null
    PageShell(SettingsPage.DATA, state, vm, dirty, { vm.cancelMt5Preview() }, onBack) {
        if (guest) Text("This is a local journal. File and Drive backups use the data on this device; Drive requires a separately authorized Google account.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        SecondaryButton("Share journal as CSV", {
            val send = Intent(Intent.ACTION_SEND).setType("text/csv").putExtra(Intent.EXTRA_SUBJECT, "Ledgerline journal").putExtra(Intent.EXTRA_TEXT, vm.buildCsv())
            context.startActivity(Intent.createChooser(send, "Share journal"))
        }, enabled = available)
        Text("MT5 closed-position import", style = MaterialTheme.typography.titleMedium)
        Text("Requires a normalized UTF-8 CSV, not the original MT5 HTML report. Use position,symbol,type,volume,open_time,open_price,close_time,close_price,commission,swap,profit as headers. Dates: yyyy.MM.dd HH:mm:ss. Amounts must be in ${state.profile.currency}; commission and swap must be signed. See MT5_IMPORT.md for details.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        LedgerTextField(account, { account = it }, "MT5 account identifier", supportingText = "Use the same identifier each time to avoid duplicates")
        LedgerTextField(zone, { zone = it }, "Report time zone", supportingText = "IANA zone, e.g. UTC or Europe/Helsinki; confirm broker server time")
        SecondaryButton("Choose MT5 CSV", { picker.launch(arrayOf("text/*", "application/csv", "application/octet-stream")) }, enabled = available && account.isNotBlank() && zone.isNotBlank())
        state.mt5Preview?.let { rows ->
            LedgerCard {
                Text("Import preview", style = MaterialTheme.typography.titleMedium)
                Text("${rows.size} new positions · ${state.mt5DuplicateCount} already present", color = TextSecondary)
                Text("Net P&L: ${if (state.profile.hideAmounts) "••••" else Format.moneySigned(rows.sumOf { it.brokerNetPnl ?: 0.0 }, state.profile.currency)}", color = TextSecondary)
                rows.take(5).forEach { trade -> Text("${trade.symbol} · ${trade.side.label} · ${TimeUtils.formatDateTime(trade.exitTime ?: 0)} · ${if (state.profile.hideAmounts) "••••" else Format.moneySigned(trade.brokerNetPnl ?: 0.0, state.profile.currency)}", style = MaterialTheme.typography.bodySmall) }
                if (rows.size > 5) Text("Showing first 5 positions", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text("Confirm the time zone, account currency and values against MT5 before importing. All symbols are classified as Forex and can be changed after import.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                SecondaryButton("Import ${rows.size} positions", vm::importMt5, enabled = rows.isNotEmpty() && available)
                TextButton(onClick = vm::cancelMt5Preview) { Text("Cancel") }
            }
        }
        Text("File backup", style = MaterialTheme.typography.titleMedium)
        Text("Save a JSON backup to a location you choose, including a Drive folder if available. Screenshots are not included.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        SecondaryButton("Export backup file", { export.launch("ledgerline-backup.json") }, enabled = available)
        SecondaryButton("Restore backup file", { restore.launch(arrayOf("application/json", "text/plain")) }, enabled = available)
        Text("Direct Drive backup uses the Google account you select. Each backup creates a new hidden app-data file; restore uses the newest one. Screenshots are not included.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        SecondaryButton("Back up to Google Drive", { requestDrive("backup") }, enabled = available)
        SecondaryButton("Restore from Google Drive", { requestDrive("restore") }, enabled = available)
        SecondaryButton("Add demo trades", vm::addDemoTrades, enabled = available)
        DangerButton("Delete all trades", { confirmDelete = true }, enabled = available && state.tradeCount > 0)
    }
}

@Composable
private fun IntegrationsPage(state: SettingsUiState, vm: SettingsViewModel, guest: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val token = state.notionDraftToken
    val databaseId = state.notionDraftDatabaseId
    val dirty = token != state.notionToken || databaseId != state.notionDatabaseId
    val available = state.busyLabel == null && !state.saving
    PageShell(SettingsPage.INTEGRATIONS, state, vm, dirty, vm::discardNotionChanges, onBack) {
        if (guest) Text("Notion sync uses this device's local guest journal. Google-account sync is unavailable without signing in.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        Text("Notion", style = MaterialTheme.typography.titleMedium)
        LedgerTextField(token, vm::editNotionToken, "Notion Integration Token")
        LedgerTextField(databaseId, vm::editNotionDatabaseId, "Notion Database ID")
        SecondaryButton("Save Notion settings", { vm.updateNotionConfig(token, databaseId) }, enabled = available)
        SecondaryButton("Sync trades to Notion", vm::syncToNotion, enabled = available && !dirty)
        if (dirty) Text("Save your Notion settings before syncing.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        Text("Economic calendar", style = MaterialTheme.typography.titleMedium)
        Text("Check upcoming events on Forex Factory. Opens an external website.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        SecondaryButton("Open economic calendar", {
            try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.forexfactory.com/calendar"))) }
            catch (_: android.content.ActivityNotFoundException) { Toast.makeText(context, "No browser is available", Toast.LENGTH_LONG).show() }
        })
    }
}
