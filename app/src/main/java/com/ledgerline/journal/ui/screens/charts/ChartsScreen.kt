package com.ledgerline.journal.ui.screens.charts

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.ledgerline.journal.ui.components.Eyebrow
import com.ledgerline.journal.ui.components.LedgerFilterChip
import com.ledgerline.journal.ui.components.PrimaryButton
import com.ledgerline.journal.ui.theme.*

@Composable
fun ChartsScreen(onBack: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf(ChartInstrument.GBPUSD.name) }
    var consent by rememberSaveable { mutableStateOf(false) }
    val instrument = ChartInstrument.entries.firstOrNull { it.name == selected } ?: ChartInstrument.GBPUSD
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(onClick = onBack) { Text("← Dashboard") }
        Eyebrow("MARKET VIEW", color = Signal)
        Text("Charts", style = MaterialTheme.typography.headlineMedium)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChartInstrument.entries.forEach { item ->
                LedgerFilterChip(item == instrument, item.label, { selected = item.name })
            }
        }
        Text("${instrument.feed} · ${instrument.symbol}", style = MaterialTheme.typography.labelLarge, color = SignalSoft)
        Text("TradingView data may be delayed or unavailable and can differ from FundingPips. Charts are for reference, not execution.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        if (!consent) {
            Text("Loading a chart connects to TradingView, which receives your network and device information under its privacy terms.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            PrimaryButton("Load TradingView charts", { consent = true })
        } else {
            key(instrument) {
                TradingViewWidget(instrument, Modifier.fillMaxWidth().weight(1f))
            }
            TextButton(onClick = {
                val uri = Uri.Builder().scheme("https").authority("www.tradingview.com").appendPath("chart").appendQueryParameter("symbol", instrument.symbol).build()
                try { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                catch (_: ActivityNotFoundException) { Toast.makeText(context, "No browser is available", Toast.LENGTH_LONG).show() }
            }) { Text("Open in TradingView ↗") }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** JavaScript is required by the TradingView widget; no JavaScript bridge or file access is exposed. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun TradingViewWidget(instrument: ChartInstrument, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val webView = remember(instrument) {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            webViewClient = object : WebViewClient() {
                // Keep arbitrary top-level navigation out of the privileged embedded view.
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = request?.isForMainFrame == true
            }
            setBackgroundColor(android.graphics.Color.rgb(14, 19, 27))
            loadDataWithBaseURL("https://appassets.androidplatform.net/", chartHtml(instrument), "text/html", "UTF-8", null)
        }
    }
    DisposableEffect(webView) { onDispose { webView.stopLoading(); webView.destroy() } }
    AndroidView(factory = { webView }, modifier = modifier)
}
