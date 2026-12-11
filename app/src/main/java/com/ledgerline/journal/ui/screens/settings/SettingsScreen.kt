package com.ledgerline.journal.ui.screens.settings

import android.content.Intent
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.ui.components.ConfirmDialog
import com.ledgerline.journal.ui.components.DangerButton
import com.ledgerline.journal.ui.components.IconTile
import com.ledgerline.journal.ui.components.LedgerCard
import com.ledgerline.journal.ui.components.LedgerDivider
import com.ledgerline.journal.ui.components.LocalToast
import com.ledgerline.journal.ui.components.NumberField
import com.ledgerline.journal.ui.components.OptionPicker
import com.ledgerline.journal.ui.components.Pill
import com.ledgerline.journal.ui.components.PrimaryButton
import com.ledgerline.journal.ui.components.ScreenHeader
import com.ledgerline.journal.ui.components.SectionHeader
import com.ledgerline.journal.ui.components.SwitchRow
import com.ledgerline.journal.ui.theme.Cyan
import com.ledgerline.journal.ui.theme.Loss
import com.ledgerline.journal.ui.theme.Profit
import com.ledgerline.journal.ui.theme.Signal
import com.ledgerline.journal.ui.theme.SignalSoft
import com.ledgerline.journal.ui.theme.TextMuted
import com.ledgerline.journal.ui.theme.TextSecondary
import com.ledgerline.journal.ui.theme.White
import com.ledgerline.journal.ui.theme.pressFeedback
import com.ledgerline.journal.ui.theme.staggerIn

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, guest: Boolean = false, onSignedOut: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toast = LocalToast.current

    state.message?.let { msg ->
        LaunchedEffect(msg) {
            toast?.show(msg)
            viewModel.dismissMessage()
        }
    }

    SettingsContent(
        state = state,
        guest = guest,
        onUpdateProfile = { transform -> viewModel.updateProfile(transform) },
        onSave = viewModel::saveProfile,
        onShareCsv = {
            val send = Intent(Intent.ACTION_SEND)
                .setType("text/csv")
                .putExtra(Intent.EXTRA_SUBJECT, "Ledgerline journal")
                .putExtra(Intent.EXTRA_TEXT, viewModel.buildCsv())
            context.startActivity(Intent.createChooser(send, "Share journal"))
        },
        onBackup = viewModel::backupToGoogleDrive,
        onRestore = viewModel::restoreFromGoogleDrive,
        onDemo = viewModel::addDemoTrades,
        onSignOut = { viewModel.signOut(); onSignedOut() },
        onDeleteAll = viewModel::deleteAllTrades,
    )
}

/** Stateless settings body, split out so it can be rendered in @Preview without a ViewModel. */
@Composable
fun SettingsContent(
    state: SettingsUiState,
    guest: Boolean = false,
    onUpdateProfile: ((UserProfile) -> UserProfile) -> Unit = {},
    onSave: () -> Unit = {},
    onShareCsv: () -> Unit = {},
    onBackup: () -> Unit = {},
    onRestore: () -> Unit = {},
    onDemo: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onDeleteAll: () -> Unit = {},
) {
    var confirmDelete by remember { mutableStateOf(false) }
    var balance by remember(state.profile.startingBalance) { mutableStateOf(state.profile.startingBalance.toString()) }
    var risk by remember(state.profile.riskPercent) { mutableStateOf(state.profile.riskPercent.toString()) }

    if (confirmDelete) {
        ConfirmDialog(
            "Delete all trades?",
            "All ${state.tradeCount} trades will be permanently removed from your account.",
            "Delete all",
            { confirmDelete = false; onDeleteAll() },
            { confirmDelete = false },
            destructive = true,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(8.dp))

        ScreenHeader(
            eyebrow = "Your space",
            title = "You",
            subtitle = "Your journal, your rules.",
        )

        ProfileCard(
            name = if (guest) "Local guest journal" else state.displayName.ifBlank { "Google account" },
            detail = if (guest) "Stored only on this device; not synced to Google." else state.email,
            guest = guest,
            modifier = Modifier.staggerIn(0),
        )

        SectionHeader(
            title = "Preferences",
            subtitle = "Applies to every new trade",
            modifier = Modifier.staggerIn(1),
        )
        LedgerCard(
            modifier = Modifier.staggerIn(1),
            corner = 22.dp,
            contentPadding = PaddingValues(16.dp),
        ) {
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                NumberField(
                    value = balance,
                    onValueChange = { v ->
                        balance = v
                        v.toDoubleOrNull()?.takeIf { it > 0 }?.let { n ->
                            onUpdateProfile { it.copy(startingBalance = n) }
                        }
                    },
                    label = "Starting balance",
                )
                NumberField(
                    value = risk,
                    onValueChange = { v ->
                        risk = v
                        v.toDoubleOrNull()?.takeIf { it > 0 && it <= 100 }?.let { n ->
                            onUpdateProfile { it.copy(riskPercent = n) }
                        }
                    },
                    label = "Risk per trade (%)",
                )
                OptionPicker(
                    label = "Currency",
                    options = UserProfile.CURRENCIES,
                    selected = state.draft.currency,
                    display = { it },
                    onSelect = { v -> v?.let { value -> onUpdateProfile { p -> p.copy(currency = value) } } },
                    allowClear = false,
                )
                SwitchRow(
                    title = "Hide amounts",
                    subtitle = "Blur P&L for screen sharing",
                    checked = state.draft.hideAmounts,
                    onChange = { v -> onUpdateProfile { it.copy(hideAmounts = v) } },
                )
            }
        }

        PrimaryButton(
            text = "Save preferences",
            onClick = onSave,
            enabled = state.dirty &&
                balance.toDoubleOrNull()?.let { it > 0 } == true &&
                risk.toDoubleOrNull()?.let { it > 0 && it <= 100 } == true,
            loading = state.saving,
        )

        SectionHeader(
            title = "Journal tools",
            subtitle = "Export, back up and restore",
            modifier = Modifier.staggerIn(3),
        )
        LedgerCard(
            modifier = Modifier.staggerIn(3),
            corner = 22.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
        ) {
            ToolRow(
                icon = Icons.Rounded.TableChart,
                tint = Cyan,
                title = "Share journal as CSV",
                subtitle = "Send a spreadsheet anywhere",
                onClick = onShareCsv,
            )
            LedgerDivider()
            ToolRow(
                icon = Icons.Rounded.CloudUpload,
                tint = SignalSoft,
                title = "Back up to Google Drive",
                subtitle = "Encrypted in your own Drive app folder",
                enabled = state.busyLabel == null,
                onClick = onBackup,
            )
            LedgerDivider()
            ToolRow(
                icon = Icons.Rounded.CloudDownload,
                tint = SignalSoft,
                title = "Restore from Google Drive",
                subtitle = "Bring back your latest backup",
                enabled = state.busyLabel == null,
                onClick = onRestore,
            )
            LedgerDivider()
            ToolRow(
                icon = Icons.Rounded.AutoAwesome,
                tint = Profit,
                title = "Add demo trades",
                subtitle = "See the app with sample data",
                enabled = state.busyLabel == null,
                onClick = onDemo,
            )
        }

        state.busyLabel?.let { label ->
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }

        SectionHeader(title = "Account", modifier = Modifier.staggerIn(5))
        LedgerCard(
            modifier = Modifier.staggerIn(5),
            corner = 22.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
        ) {
            ToolRow(
                icon = Icons.Rounded.Logout,
                tint = TextSecondary,
                title = if (guest) "Leave guest mode" else "Sign out",
                subtitle = if (guest) "Return to the sign-in screen" else "Your journal stays in the cloud",
                onClick = onSignOut,
            )
        }

        DangerButton(
            text = "Delete all trades",
            onClick = { confirmDelete = true },
            modifier = Modifier.staggerIn(6),
            enabled = state.busyLabel == null && state.tradeCount > 0,
            icon = Icons.Rounded.DeleteOutline,
        )

        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun ProfileCard(name: String, detail: String, guest: Boolean, modifier: Modifier = Modifier) {
    val initials = name
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "LL" }

    LedgerCard(modifier = modifier, corner = 24.dp, contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Signal.copy(alpha = 0.55f), Color(0xFF3B2BA8)),
                        ),
                    )
                    .border(1.dp, SignalSoft.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(initials.take(2), style = MaterialTheme.typography.titleMedium, color = White)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        style = MaterialTheme.typography.titleMedium,
                        color = White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(8.dp))
                    Pill(
                        text = if (guest) "Guest" else "Synced",
                        color = (if (guest) TextMuted else Profit).copy(alpha = 0.16f),
                        textColor = if (guest) TextSecondary else Profit,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
private fun ToolRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val contentAlpha = if (enabled) 1f else 0.45f
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .hoverable(interaction)
            .pressFeedback(interaction, enabled = enabled, pressScale = 0.985f)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
            ) { onClick() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, tint.copy(alpha = contentAlpha), size = 36.dp, iconSize = 17.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (tint == Loss) Loss else MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted.copy(alpha = contentAlpha),
                    maxLines = 1,
                )
            }
        }
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = TextMuted.copy(alpha = contentAlpha),
            modifier = Modifier.size(18.dp),
        )
    }
}
