package com.ledgerline.journal.ui.screens.sessions

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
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
        val statuses = sessionStatuses(now)
        SessionDial(now, statuses.count { it.active && it.name != "London + New York" })
        statuses.forEach { status ->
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

@Composable
private fun SessionDial(now: Instant, activeCount: Int) {
    val transition = rememberInfiniteTransition(label = "session pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.45f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    val local = now.atZone(ZoneId.systemDefault())
    val progress = (local.hour * 3600 + local.minute * 60 + local.second) / 86400f
    Box(Modifier.fillMaxWidth().height(210.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(190.dp)) {
            val stroke = 11.dp.toPx()
            drawCircle(SurfaceHighest, style = Stroke(stroke))
            drawArc(Signal.copy(alpha = 0.4f + pulse * 0.6f), -90f, progress * 360f, false, style = Stroke(stroke, cap = StrokeCap.Round))
            drawCircle(SignalSoft.copy(alpha = 0.12f * pulse), radius = size.minDimension * .37f)
            val angle = Math.toRadians((progress * 360 - 90).toDouble())
            val radius = size.minDimension / 2f
            drawCircle(SignalSoft, radius = 5.dp.toPx(), center = Offset(center.x + radius * kotlin.math.cos(angle).toFloat(), center.y + radius * kotlin.math.sin(angle).toFloat()))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(local.format(DateTimeFormatter.ofPattern("HH:mm:ss")), style = MaterialTheme.typography.headlineSmall)
            Text("$activeCount sessions open", color = if (activeCount > 0) Profit else TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
    }
}

internal fun formatCountdown(seconds: Long): String {
    val days = seconds / 86400
    val hours = (seconds % 86400) / 3600
    val minutes = (seconds % 3600) / 60
    val remaining = seconds % 60
    return (if (days > 0) "${days}d " else "") + String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, remaining)
}
