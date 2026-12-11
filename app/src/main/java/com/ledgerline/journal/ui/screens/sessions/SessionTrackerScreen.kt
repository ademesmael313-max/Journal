package com.ledgerline.journal.ui.screens.sessions

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ledgerline.journal.ui.components.Eyebrow
import com.ledgerline.journal.ui.components.LedgerCard
import com.ledgerline.journal.ui.theme.*
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SessionTrackerScreen(onBack: () -> Unit) {
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) { while (true) { now = Instant.now(); delay(1000) } }
    val zone = ZoneId.systemDefault()
    val timeFormat = remember { DateTimeFormatter.ofPattern("EEE, d MMM · HH:mm:ss", Locale.getDefault()) }
    val windowFormat = remember { DateTimeFormatter.ofPattern("EEE HH:mm", Locale.getDefault()) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("← Dashboard") }
        Eyebrow("MARKET HOURS", color = Signal)
        Text("Session tracker", style = MaterialTheme.typography.headlineMedium)
        Text(now.atZone(zone).format(timeFormat), style = MaterialTheme.typography.titleLarge)
        Text("Device time zone: ${zone.id}", color = TextSecondary)
        sessionStatuses(now).forEach { status ->
            val boundary = if (status.active) status.window.end else status.window.start
            val seconds = Duration.between(now, boundary).seconds.coerceAtLeast(0)
            LedgerCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(status.name, style = MaterialTheme.typography.titleMedium)
                    Text(if (status.active) "OPEN" else "CLOSED", color = if (status.active) Profit else TextMuted, style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(8.dp))
                Text("${status.window.start.atZone(zone).format(windowFormat)} – ${status.window.end.atZone(zone).format(windowFormat)}", color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                Text("${if (status.active) "Closes" else "Opens"} in ${formatCountdown(seconds)}", style = MaterialTheme.typography.titleMedium, color = if (status.active) SignalSoft else TextPrimary)
            }
        }
        Text("Indicative forex session hours, Monday–Friday in each market's local time. Daylight saving is applied; holidays and broker-specific hours are not included.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(Modifier.height(24.dp))
    }
}

internal fun formatCountdown(seconds: Long): String {
    val days = seconds / 86400
    val hours = (seconds % 86400) / 3600
    val minutes = (seconds % 3600) / 60
    val remaining = seconds % 60
    return (if (days > 0) "${days}d " else "") + String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, remaining)
}
