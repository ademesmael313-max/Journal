package com.ledgerline.journal.ui.screens.charts

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.functions.FirebaseFunctions
import com.ledgerline.journal.ui.components.*
import com.ledgerline.journal.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ChartsScreen(onBack: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf(ChartInstrument.GBPUSD.name) }
    var selectedInterval by rememberSaveable { mutableStateOf(ChartInterval.H1.name) }
    var reload by remember { mutableIntStateOf(0) }
    val instrument = ChartInstrument.entries.firstOrNull { it.name == selected } ?: ChartInstrument.GBPUSD
    val interval = ChartInterval.entries.firstOrNull { it.name == selectedInterval } ?: ChartInterval.H1
    var series by remember { mutableStateOf<ChartSeries?>(null) }
    var loading by remember { mutableStateOf(false) }
    var chartError by remember { mutableStateOf<String?>(null) }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val resumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    LaunchedEffect(instrument, interval, reload, resumed) {
        if (!resumed) return@LaunchedEffect
        series = null; chartError = null
        if (!instrument.supported) { loading = false; chartError = "GER40 is not configured. Confirm the provider symbol and entitlement first."; return@LaunchedEffect }
        if (runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() == null) { loading = false; chartError = "Sign in to a configured account to load charts."; return@LaunchedEffect }
        while (true) {
            loading = true
            try {
                val data = FirebaseFunctions.getInstance("us-central1").getHttpsCallable("marketSeries")
                    .call(mapOf("instrument" to instrument.name, "interval" to interval.name)).await().getData() as? Map<*, *> ?: error("Invalid chart response")
                val points = (data["points"] as? List<*>)?.map { item ->
                    val row = item as? Map<*, *> ?: error("Invalid chart point")
                    val time = (row["time"] as? Number)?.toLong() ?: error("Invalid chart time")
                    val close = (row["close"] as? Number)?.toDouble() ?: error("Invalid chart price")
                    require(time > 0 && close.isFinite() && close > 0)
                    ChartPoint(time, close)
                } ?: error("No chart data")
                require(points.isNotEmpty() && points.zipWithNext().all { it.first.time < it.second.time })
                series = ChartSeries(points, data["source"] as? String ?: error("Missing source"), data["symbol"] as? String ?: error("Missing symbol"), (data["fetchedAt"] as? Number)?.toLong() ?: error("Missing fetch time"))
                chartError = null
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                series = null
                chartError = e.message ?: "Could not load chart."
                loading = false
                break
            }
            loading = false
            delay(60_000)
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(onClick = onBack) { Text("← Dashboard") }
        Eyebrow("MARKET VIEW", color = Signal)
        Text("Charts", style = MaterialTheme.typography.headlineMedium)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChartInstrument.entries.forEach { item -> LedgerFilterChip(item == instrument, item.label, { selected = item.name }) }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChartInterval.entries.forEach { item -> LedgerFilterChip(item == interval, item.label, { selectedInterval = item.name }) }
        }
        Text(instrument.source, style = MaterialTheme.typography.labelLarge, color = SignalSoft)
        Text("Closes refreshed about every 60 seconds while open. Provider data may be delayed and may differ from FundingPips; not for execution.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        if (loading && series == null) CircularProgressIndicator()
        chartError?.let { message ->
            LedgerCard {
                Text("Chart unavailable", style = MaterialTheme.typography.titleMedium)
                Text(message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                TextButton(onClick = { reload++ }) { Text("Try again") }
            }
        }
        series?.let { data ->
            Text("${data.symbol} · ${formatPrice(data.points.last().close)}", style = MaterialTheme.typography.headlineSmall)
            Text("Last candle: ${formatTime(data.points.last().time)} UTC · fetched ${formatTime(data.fetchedAt)} UTC", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            NativePriceChart(data.points, Modifier.fillMaxWidth().weight(1f))
            Text("Range in view: ${formatPrice(data.points.minOf { it.close })} – ${formatPrice(data.points.maxOf { it.close })}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text("${data.source} · close-price line, not a candlestick chart", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Spacer(Modifier.height(8.dp))
    }
}

private fun formatPrice(value: Double): String = String.format(Locale.US, "%,.5f", value).trimEnd('0').trimEnd('.')
private fun formatTime(value: Long): String = DateTimeFormatter.ofPattern("MMM d HH:mm", Locale.US).format(Instant.ofEpochMilli(value).atZone(ZoneOffset.UTC))

@Composable
private fun NativePriceChart(points: List<ChartPoint>, modifier: Modifier = Modifier) {
    var visible by remember(points) { mutableStateOf(false) }
    LaunchedEffect(points) { visible = true }
    val reveal by animateFloatAsState(if (visible) 1f else 0f, tween(600), label = "chart reveal")
    val signal = Signal
    val grid = OutlineStrong
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val low = points.minOf { it.close }
        val high = points.maxOf { it.close }
        val range = (high - low).takeIf { it > 0 } ?: 1.0
        for (i in 0..4) drawLine(grid, Offset(0f, size.height * i / 4f), Offset(size.width, size.height * i / 4f), strokeWidth = 1.dp.toPx())
        val path = Path()
        points.forEachIndexed { index, point ->
            val x = size.width * index / (points.size - 1)
            val y = size.height * (1f - ((point.close - low) / range).toFloat())
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        clipRect(right = size.width * reveal) {
            drawPath(path, signal, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}
