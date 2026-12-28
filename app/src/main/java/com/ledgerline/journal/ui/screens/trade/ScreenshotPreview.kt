package com.ledgerline.journal.ui.screens.trade

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ledgerline.journal.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Decodes a bounded preview off the UI thread; inaccessible documents are handled gracefully. */
@Composable
fun ScreenshotPreview(reference: String?, modifier: Modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
    val context = LocalContext.current
    val preview by produceState<PreviewState>(initialValue = PreviewState.Loading, reference) {
        value = PreviewState.Loading
        if (reference == null) { value = PreviewState.Unavailable; return@produceState }
        val bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(reference)
                require(uri.scheme == "content")
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                require(bounds.outWidth > 0 && bounds.outHeight > 0)
                var sample = 1
                while (bounds.outWidth / sample > 1024 || bounds.outHeight / sample > 1024) sample *= 2
                val options = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            }.getOrNull()
        }
        value = bitmap?.let { PreviewState.Ready(it) } ?: PreviewState.Unavailable
    }
    when (val result = preview) {
        is PreviewState.Ready -> Image(result.bitmap.asImageBitmap(), contentDescription = "Trade screenshot", modifier = modifier, contentScale = ContentScale.Fit)
        PreviewState.Loading -> Text("Loading screenshot…", modifier = modifier, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        PreviewState.Unavailable -> Text("Screenshot preview unavailable. Reattach it on this device if needed.", modifier = modifier, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
    }
}

private sealed interface PreviewState {
    data object Loading : PreviewState
    data object Unavailable : PreviewState
    data class Ready(val bitmap: Bitmap) : PreviewState
}
