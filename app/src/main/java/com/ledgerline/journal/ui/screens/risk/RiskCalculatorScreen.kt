package com.ledgerline.journal.ui.screens.risk

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ledgerline.journal.ui.components.*
import com.ledgerline.journal.ui.theme.*
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
fun RiskCalculatorScreen(onBack: () -> Unit, warningPercent: Double?) {
    var balance by remember { mutableStateOf("") }
    var percent by remember { mutableStateOf("1") }
    var stop by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }
    var step by remember { mutableStateOf("0.01") }
    var target by remember { mutableStateOf("") }
    val values = listOf(balance, percent, stop, value, step).map { it.toBigDecimalOrNull() }
    val ready = values.all { it != null } && (target.isBlank() || target.toBigDecimalOrNull() != null)
    val result = if (ready) runCatching { calculateRisk(values[0]!!, values[1]!!, values[2]!!, values[3]!!, values[4]!!, target.takeIf { it.isNotBlank() }?.toBigDecimalOrNull()) } else null
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("← Today") }
        Eyebrow("POSITION SIZING", color = SignalSoft)
        Text("Risk calculator", style = MaterialTheme.typography.headlineMedium)
        Text("Estimate a position from your account risk and MT5 symbol specifications.", color = TextSecondary)
        NumberField(balance, { balance = it }, "Account balance")
        NumberField(percent, { percent = it }, "Risk per trade (%)")
        val selectedRisk = percent.toDoubleOrNull()
        val aboveLimit = warningPercent != null && warningPercent.isFinite() && warningPercent > 0 && selectedRisk != null && selectedRisk.isFinite() && selectedRisk > warningPercent && selectedRisk <= 100
        AnimatedVisibility(visible = aboveLimit, enter = fadeIn(), exit = fadeOut()) {
            LedgerCard {
                Text("Above your risk threshold", style = MaterialTheme.typography.titleMedium, color = Amber)
                Text("Your planned risk exceeds the ${warningPercent}% threshold in Settings. This warning does not prevent trading.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
        NumberField(stop, { stop = it }, "Stop distance (ticks)")
        NumberField(value, { value = it }, "Tick value per lot", supportingText = "In your account currency, for one tick and one lot")
        NumberField(step, { step = it }, "Lot step", supportingText = "Use your broker’s volume step")
        NumberField(target, { target = it }, "Target distance (ticks, optional)")
        if (result != null && result.isSuccess) {
            val r = result.getOrThrow()
            LedgerCard(dominant = true) {
                Eyebrow("ESTIMATED POSITION")
                Spacer(Modifier.height(8.dp))
                Text("${r.lots.stripTrailingZeros().toPlainString()} lots", style = MaterialTheme.typography.headlineMedium, color = SignalSoft)
                Text("Risk budget: ${r.budget.money()} · Estimated risk: ${r.actualRisk.money()}", color = TextSecondary)
                r.reward?.let { Text("Estimated target profit: ${it.money()}", color = Profit) }
                if (r.lots.compareTo(BigDecimal.ZERO) == 0) Text("Below one lot step; no position fits this risk budget.", color = Loss)
            }
        } else if (result?.isFailure == true) {
            Text(result.exceptionOrNull()?.message ?: "Check the inputs.", color = Loss)
        } else {
            Text("Enter all required values to calculate.", color = TextSecondary)
        }
        Text("Estimates only. In MT5, check the symbol specification for tick size, tick value and volume limits. Enter tick value in your account currency; conversions may change. Include spread in the stop distance when appropriate. Commission, slippage, swaps and broker minimum/maximum volume are not included. Confirm the order with your broker before trading.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(Modifier.height(24.dp))
    }
}

private fun BigDecimal.money(): String = setScale(2, RoundingMode.HALF_UP).toPlainString()
