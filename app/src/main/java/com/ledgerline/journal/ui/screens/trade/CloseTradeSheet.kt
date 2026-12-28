package com.ledgerline.journal.ui.screens.trade

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.domain.CloseTradeInput
import com.ledgerline.journal.domain.pnl
import com.ledgerline.journal.domain.r
import com.ledgerline.journal.domain.validateCloseTrade
import com.ledgerline.journal.ui.components.DateTimeField
import com.ledgerline.journal.ui.components.LedgerTextField
import com.ledgerline.journal.ui.components.PrimaryButton
import com.ledgerline.journal.ui.theme.Loss
import com.ledgerline.journal.ui.theme.TextSecondary
import com.ledgerline.journal.util.Format

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloseTradeSheet(
    trade: Trade,
    currency: String,
    hideAmounts: Boolean,
    saving: Boolean,
    saveError: String?,
    onDismiss: () -> Unit,
    onSave: (CloseTradeInput) -> Unit,
) {
    val original = remember(trade.id) { trade }
    var exitPrice by rememberSaveable(trade.id) { mutableStateOf("") }
    var fees by rememberSaveable(trade.id) { mutableStateOf(original.fees.toString()) }
    var exitTime by rememberSaveable(trade.id) { mutableLongStateOf(System.currentTimeMillis()) }
    var attempted by rememberSaveable(trade.id) { mutableStateOf(false) }
    val input = CloseTradeInput(exitPrice, exitTime, fees)
    val validation = validateCloseTrade(original, input)
    val preview = if (validation.errors.isEmpty()) original.copy(
        exitPrice = validation.exitPrice, exitTime = input.exitTime, fees = requireNotNull(validation.fees),
    ) else null

    ModalBottomSheet(onDismissRequest = { if (!saving) onDismiss() }) {
        Column(
            Modifier.fillMaxWidth().imePadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Close trade", style = MaterialTheme.typography.headlineSmall)
            Text("Enter the exit and total fees for this trade.", color = TextSecondary)
            if (hideAmounts) Text("Amounts are hidden; entered values are masked.", color = TextSecondary)
            LedgerTextField(exitPrice, { exitPrice = it }, "Exit price", keyboardType = KeyboardType.Decimal,
                visualTransformation = if (hideAmounts) PasswordVisualTransformation() else VisualTransformation.None,
                isError = attempted && validation.errors.containsKey("exitPrice"),
                supportingText = if (attempted) validation.errors["exitPrice"] else "Use a dot or comma for decimals; no thousands separators.")
            DateTimeField("Exit time", exitTime, { it?.let { value -> exitTime = value } }, isError = attempted && validation.errors.containsKey("exitTime"))
            if (attempted) validation.errors["exitTime"]?.let { Text(it, color = Loss, style = MaterialTheme.typography.bodySmall) }
            LedgerTextField(fees, { fees = it }, "Total fees", keyboardType = KeyboardType.Decimal,
                visualTransformation = if (hideAmounts) PasswordVisualTransformation() else VisualTransformation.None,
                isError = attempted && validation.errors.containsKey("fees"), supportingText = if (attempted) validation.errors["fees"] else null)
            Text("P&L: ${if (hideAmounts) "••••" else preview?.let { Format.moneySigned(it.pnl, currency) } ?: "—"}", style = MaterialTheme.typography.titleMedium)
            Text("R: ${if (hideAmounts) "••••" else preview?.let { Format.r(it.r) } ?: "—"}", color = TextSecondary)
            if (attempted) validation.errors["trade"]?.let { Text(it, color = Loss) }
            saveError?.let { Text(it, color = Loss) }
            PrimaryButton("Close trade", onClick = { attempted = true; if (validation.errors.isEmpty()) onSave(input) }, loading = saving)
        }
    }
}
