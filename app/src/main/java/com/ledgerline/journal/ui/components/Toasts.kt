package com.ledgerline.journal.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import com.ledgerline.journal.ui.theme.Signal
import com.ledgerline.journal.ui.theme.SignalSoft
import com.ledgerline.journal.ui.theme.White
import kotlinx.coroutines.delay

data class ToastMessage(
    val id: Long,
    val text: String,
    val actionLabel: String? = null,
    val action: (() -> Unit)? = null,
)

/** Holds the one toast that is on screen. Lives at the app shell so it survives a screen pop. */
class ToastController {
    var current by mutableStateOf<ToastMessage?>(null)
        private set
    private var nextId = 0L

    fun show(text: String, actionLabel: String? = null, action: (() -> Unit)? = null) {
        nextId += 1
        current = ToastMessage(nextId, text, actionLabel, action)
    }

    fun dismiss(id: Long) {
        if (current?.id == id) current = null
    }
}

/**
 * Top-right toast. It waits longer when it offers an action, so the user has time to tap it.
 */
@Composable
fun LedgerToastHost(controller: ToastController, modifier: Modifier = Modifier) {
    val message = controller.current
    var last by remember { mutableStateOf<ToastMessage?>(null) }
    LaunchedEffect(message) {
        if (message != null) {
            last = message
            delay(if (message.actionLabel != null) 4600 else 2600)
            controller.dismiss(message.id)
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
        AnimatedVisibility(
            visible = message != null,
            enter = slideInVertically(
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 260f),
                initialOffsetY = { -it },
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(200)),
        ) {
            val text = (message ?: last)?.text ?: ""
            Row(
                modifier = Modifier
                    .padding(top = 56.dp, end = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.98f))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.size(7.dp).background(Signal, CircleShape))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = White,
                )
                val active = message
                if (active?.actionLabel != null && active.action != null) {
                    Text(
                        text = active.actionLabel.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = SignalSoft,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                controller.dismiss(active.id)
                                active.action.invoke()
                            }
                            .heightIn(min = 48.dp)
                            .widthIn(min = 48.dp)
                            .wrapContentHeight(Alignment.CenterVertically)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}
