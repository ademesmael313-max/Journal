package com.ledgerline.journal.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.Animatable
import com.ledgerline.journal.ui.theme.GlassEdge
import com.ledgerline.journal.ui.theme.Profit
import com.ledgerline.journal.ui.theme.Signal
import com.ledgerline.journal.ui.theme.SignalSoft
import com.ledgerline.journal.ui.theme.SurfaceHigh
import com.ledgerline.journal.ui.theme.White
import kotlin.math.min
import kotlinx.coroutines.delay

/* ---------------------------------- loading --------------------------------- */

/** Three dots that breathe in sequence — replaces a spinner in compact buttons. */
@Composable
fun PulsingDots(
    color: Color,
    modifier: Modifier = Modifier,
    count: Int = 3,
    dotSize: Dp = 6.dp,
) {
    val transition = rememberInfiniteTransition(label = "pulsingDots")
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dotSize * 0.7f),
    ) {
        repeat(count) { index ->
            val scale by transition.animateFloat(
                initialValue = 0.6f,
                targetValue = 1.15f,
                animationSpec = infiniteRepeatable(
                    animation = tween(420, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                    initialStartOffset = StartOffset(index * 130),
                ),
                label = "dot$index",
            )
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = 0.45f + (scale - 0.6f) * 0.8f
                    }
                    .background(color, CircleShape),
            )
        }
    }
}

/** A single shimmering placeholder bar. */
@Composable
fun ShimmerBlock(
    modifier: Modifier = Modifier,
    corner: Dp = 10.dp,
    base: Color = SurfaceHigh,
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerSweep",
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(base)
            .drawWithContent {
                drawContent()
                val width = size.width
                val sweep = width * 0.7f
                val x = -sweep + (width + sweep) * progress
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, White.copy(alpha = 0.07f), Color.Transparent),
                        start = Offset(x, 0f),
                        end = Offset(x + sweep, size.height),
                    ),
                )
            },
    )
}

/** Skeleton copy of a trade row: monogram, two text lines and a right-hand figure. */
@Composable
fun SkeletonTradeRow(modifier: Modifier = Modifier, highlighted: Boolean = false) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, GlassEdge, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShimmerBlock(Modifier.size(44.dp), corner = 14.dp, base = Signal.copy(alpha = if (highlighted) 0.18f else 0.10f))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            ShimmerBlock(Modifier.fillMaxWidth(0.42f).height(13.dp))
            ShimmerBlock(Modifier.fillMaxWidth(0.62f).height(9.dp), base = SurfaceHigh.copy(alpha = 0.7f))
        }
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ShimmerBlock(Modifier.width(64.dp).height(14.dp))
            ShimmerBlock(Modifier.width(34.dp).height(8.dp), base = SurfaceHigh.copy(alpha = 0.7f))
        }
    }
}

/** Stack of skeleton rows used while a journal or dashboard list loads. */
@Composable
fun SkeletonTradeList(count: Int = 4, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(count) { index -> SkeletonTradeRow(highlighted = index == 0) }
    }
}

/* ---------------------------------- feedback -------------------------------- */

/**
 * Checkmark that draws itself with a stroke sweep, inside a mint pulse ring.
 * Used where the app confirms that a plan was followed.
 */
@Composable
fun AnimatedCheckmark(
    color: Color = Profit,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    play: Boolean = true,
) {
    val draw = remember { Animatable(0f) }
    val pulse = remember { Animatable(0f) }
    LaunchedEffect(play) {
        if (play) {
            draw.snapTo(0f)
            pulse.snapTo(0f)
            draw.animateTo(1f, tween(420))
            pulse.animateTo(1f, tween(620))
        } else {
            draw.snapTo(1f)
        }
    }
    val stroke = remember { Path() }
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        stroke.reset()
        stroke.moveTo(w * 0.22f, h * 0.52f)
        stroke.lineTo(w * 0.42f, h * 0.72f)
        stroke.lineTo(w * 0.80f, h * 0.30f)
        val measure = PathMeasure().apply { setPath(stroke, false) }
        val path = Path()
        measure.getSegment(0f, measure.length * draw.value, path, true)
        drawPath(path, color, style = Stroke(width = min(w, h) * 0.14f, cap = StrokeCap.Round))
        if (pulse.value in 0.01f..0.99f) {
            drawCircle(
                color = color.copy(alpha = (1f - pulse.value) * 0.35f),
                radius = min(w, h) * (0.45f + pulse.value * 0.30f),
            )
        }
    }
}

/* ----------------------------------- toast ---------------------------------- */

/** One transient in-app message, with an optional action such as "Undo". */
data class ToastMessage(
    val id: Long,
    val text: String,
    val actionLabel: String? = null,
    val action: (() -> Unit)? = null,
)

/** Holds the single visible toast; screens call [show] from their event handlers. */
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

val LocalToast = staticCompositionLocalOf<ToastController?> { null }

/**
 * Top-right toast: drops in with a spring bounce, waits, then fades and slides away.
 * Nothing is shown when the message is empty.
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
                    .border(1.dp, GlassEdge, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}
