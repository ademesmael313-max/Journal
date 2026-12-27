package com.ledgerline.journal.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.stateDescription
import com.ledgerline.journal.util.TimeUtils

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ledgerline.journal.domain.EquityPoint
import com.ledgerline.journal.ui.theme.Loss
import com.ledgerline.journal.ui.theme.Profit
import com.ledgerline.journal.ui.theme.Signal
import com.ledgerline.journal.ui.theme.TextMuted
import com.ledgerline.journal.ui.theme.TextSecondary
import com.ledgerline.journal.ui.theme.White
import com.ledgerline.journal.ui.theme.pnlColor
import com.ledgerline.journal.util.Format
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt


private data class EquityMorphFrame(
    val pair: MorphPair?,
    val fixed: List<CurveSegment>,
    val startAlpha: Float,
    val endAlpha: Float,
)

/**
 * Equity curve with a gradient fill, a wipe-in reveal and a pulsing end marker.
 * Points are (time, equity) pairs; the chart only needs the equity values.
 */
@Composable
fun EquityCurve(
    points: List<EquityPoint>,
    modifier: Modifier = Modifier,
    lineColor: Color = Signal,
    showEndDot: Boolean = true,
    hideAmounts: Boolean = false,
    scrubbable: Boolean = false,
    currency: String = "USD",
) {
    val progress = remember { Animatable(0f) }
    val morph = remember { Animatable(1f) }
    var hasRevealed by remember { mutableStateOf(false) }
    var settled by remember { mutableStateOf(emptyList<CurveSegment>()) }
    var frame by remember { mutableStateOf<EquityMorphFrame?>(null) }
    var handledPoints by remember { mutableStateOf(points) }
    LaunchedEffect(points) {
        val target = equityCurveSegments(points.map { it.equity })
        if (!hasRevealed && target.isNotEmpty()) {
            hasRevealed = true
            handledPoints = points
            settled = target
            frame = null
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = tween(900, easing = FastOutSlowInEasing))
        } else if (hasRevealed && points != handledPoints) {
            val oldFrame = frame
            val fraction = morph.value
            val source = if (oldFrame == null) settled else oldFrame.pair?.let { interpolateEquityCurves(it, fraction) } ?: oldFrame.fixed
            val sourceAlpha = if (oldFrame == null) { if (settled.isEmpty()) 0f else 1f }
                else oldFrame.startAlpha + (oldFrame.endAlpha - oldFrame.startAlpha) * fraction
            val targetAlpha = if (target.isEmpty()) 0f else 1f
            val pair = if (source.isNotEmpty() && target.isNotEmpty()) resampleEquityCurves(source, target) else null
            val fixed = if (source.isNotEmpty()) source else target
            progress.snapTo(1f)
            morph.snapTo(0f)
            frame = EquityMorphFrame(pair, fixed, sourceAlpha, targetAlpha)
            handledPoints = points
            morph.animateTo(1f, animationSpec = tween(450, easing = FastOutSlowInEasing))
            settled = target
            frame = null
        } else {
            handledPoints = points
        }
    }
    val reveal by progress.asState()
    val activeFrame = frame
    val morphFraction by morph.asState()
    val transitioning = activeFrame != null || points != handledPoints

    val pulse = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by pulse.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "pulseAlpha",
    )

    val fillTop = lineColor.copy(alpha = 0.30f)
    val fillBottom = Color.Transparent
    val description = remember(points, hideAmounts) {
        if (points.size < 2) {
            "Equity curve. Not enough closed trades to draw it yet."
        } else if (hideAmounts) {
            "Equity curve over ${points.size - 1} closed trades. Amounts hidden."
        } else {
            "Equity curve over ${points.size - 1} closed trades. " +
                "Starts at ${Format.grouped(points.first().equity, 0)} and ends at " +
                "${Format.grouped(points.last().equity, 0)}."
        }
    }

    val view = LocalView.current
    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(transitioning) {
        if (transitioning) { selectedIndex = null; dragging = false }
    }
    val selection = selectedIndex?.takeIf { points.size >= 2 && !transitioning }?.coerceIn(0, (points.size - 1).coerceAtLeast(0))
    LaunchedEffect(points) {
        selectedIndex = if (points.size < 2) null else selectedIndex?.coerceIn(0, points.lastIndex)
    }
    fun select(index: Int) {
        if (index != selectedIndex) {
            selectedIndex = index
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }
    val readout = selection?.let { index ->
        val point = points[index]
        val label = if (index == 0) "Start" else "Trade $index"
        "$label · ${TimeUtils.formatDate(point.time)} · ${if (hideAmounts) "••••" else Format.money(point.equity, currency)}"
    }
    val interactive = scrubbable && points.size >= 2 && !transitioning
    Column {
    if (scrubbable) {
        Box(Modifier.fillMaxWidth().heightIn(min = 28.dp), contentAlignment = Alignment.CenterStart) {
            if (readout != null) Text(readout, modifier = Modifier.clearAndSetSemantics { }, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        }
    }
    val gestures = if (interactive) {
        Modifier.pointerInput(points) {
            detectTapGestures(onPress = { offset ->
                nearestEquityPointIndex(offset.x, size.width.toFloat(), points.size)?.let(::select)
                try { tryAwaitRelease() } finally { if (!dragging) selectedIndex = null }
            })
        }.pointerInput(points) {
            detectHorizontalDragGestures(
                onDragStart = { offset ->
                    dragging = true
                    nearestEquityPointIndex(offset.x, size.width.toFloat(), points.size)?.let(::select)
                },
                onHorizontalDrag = { change, _ ->
                    nearestEquityPointIndex(change.position.x, size.width.toFloat(), points.size)?.let(::select)
                    change.consume()
                },
                onDragEnd = { dragging = false; selectedIndex = null },
                onDragCancel = { dragging = false; selectedIndex = null },
            )
        }
    } else Modifier
    Canvas(modifier = modifier.then(gestures).semantics {
        contentDescription = description
        if (interactive) {
            if (readout != null) stateDescription = readout
            customActions = listOf(
                CustomAccessibilityAction("Previous equity point") {
                    select(((selection ?: 1) - 1).coerceAtLeast(0)); true
                },
                CustomAccessibilityAction("Next equity point") {
                    select(((selection ?: -1) + 1).coerceAtMost(points.lastIndex)); true
                },
            )
        }
    }) {
        val curveAlpha = activeFrame?.let { it.startAlpha + (it.endAlpha - it.startAlpha) * morphFraction }
            ?: if (points.size >= 2) 1f else 0f
        val baselineAlpha = 1f - curveAlpha
        if (baselineAlpha > 0f) {
            drawLine(
                color = TextMuted.copy(alpha = 0.4f * baselineAlpha),
                start = Offset(0f, size.height / 2f), end = Offset(size.width, size.height / 2f),
                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 10f)),
            )
        }
        if (curveAlpha <= 0f) return@Canvas

        val padTop = 10.dp.toPx()
        val drawableHeight = size.height - padTop - 6.dp.toPx()
        fun pixel(p: CurvePoint) = Offset((p.x * size.width).toFloat(), padTop + (p.y * drawableHeight).toFloat())
        fun blended(a: CurvePoint, b: CurvePoint): CurvePoint {
            val t = morphFraction.toDouble()
            return CurvePoint(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
        }
        val segments = activeFrame?.pair?.from ?: activeFrame?.fixed ?: settled
        if (segments.isEmpty()) return@Canvas
        val targets = activeFrame?.pair?.to
        val first = pixel(if (targets == null) segments.first().p0 else blended(segments.first().p0, targets.first().p0))
        val line = Path().apply { moveTo(first.x, first.y) }
        val area = Path().apply { moveTo(first.x, first.y) }
        var endPoint = first
        segments.forEachIndexed { i, segment ->
            val target = targets?.get(i)
            val p1 = pixel(if (target == null) segment.p1 else blended(segment.p1, target.p1))
            val p2 = pixel(if (target == null) segment.p2 else blended(segment.p2, target.p2))
            val p3 = pixel(if (target == null) segment.p3 else blended(segment.p3, target.p3))
            line.cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
            area.cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
            endPoint = p3
        }
        area.lineTo(endPoint.x, size.height)
        area.lineTo(first.x, size.height)
        area.close()
        clipRect(right = size.width * reveal) {
            drawPath(area, Brush.verticalGradient(listOf(fillTop, fillBottom), startY = padTop, endY = size.height), alpha = curveAlpha)
            drawPath(line, color = lineColor, alpha = curveAlpha, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
        }
        if (showEndDot && reveal > 0.98f) {
            drawCircle(lineColor.copy(alpha = pulseAlpha * curveAlpha), radius = 9.dp.toPx(), center = endPoint)
            drawCircle(lineColor.copy(alpha = curveAlpha), radius = 4.dp.toPx(), center = endPoint)
            drawCircle(White.copy(alpha = curveAlpha), radius = 1.6.dp.toPx(), center = endPoint)
        }
        if (interactive && selection != null) {
            val segment = if (selection == 0) settled.first().p0 else settled[selection - 1].p3
            val point = pixel(segment)
            drawLine(color = lineColor.copy(alpha = 0.65f), start = Offset(point.x, 0f), end = Offset(point.x, size.height), strokeWidth = 1.dp.toPx())
            drawCircle(color = lineColor, radius = 5.dp.toPx(), center = point)
            drawCircle(color = White, radius = 2.dp.toPx(), center = point)
        }
    }
    }
}

/**
 * Vertical bars around a baseline — profit grows up (mint), loss grows down (coral).
 * [items] is (label, value) pairs; labels are rendered underneath in a matching row.
 */
@Composable
fun PnlBars(
    items: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    barHeight: Dp = 92.dp,
    spacing: Dp = 6.dp,
    labelColor: Color = TextMuted,
) {
    val description = remember(items) {
        if (items.isEmpty()) {
            "Daily profit and loss bar chart with no trades yet."
        } else {
            "Daily profit and loss bar chart with ${items.size} days. " +
                "Best day ${Format.grouped(items.maxOf { it.second }, 0)}, " +
                "worst day ${Format.grouped(items.minOf { it.second }, 0)}."
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .semantics { contentDescription = description },
        ) {
            if (items.isEmpty()) return@Canvas
            val maxPos = max(1.0, items.maxOf { max(0.0, it.second) })
            val maxNeg = max(0.0, items.maxOf { max(0.0, -it.second) })
            val total = maxPos + maxNeg
            val baseline = if (total <= 0.0) size.height / 2f else size.height * (maxPos / total).toFloat()

            val gap = spacing.toPx()
            val barWidth = ((size.width - gap * (items.size - 1)) / items.size).coerceAtLeast(2f)
            val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

            // baseline
            drawLine(
                color = TextMuted.copy(alpha = 0.25f),
                start = Offset(0f, baseline),
                end = Offset(size.width, baseline),
                strokeWidth = 1.dp.toPx(),
            )

            items.forEachIndexed { index, (_, value) ->
                val left = index * (barWidth + gap)
                if (value >= 0.0) {
                    val scale = if (maxPos > 0) (baseline - 4.dp.toPx()) / maxPos.toFloat() else 0f
                    val barH = (value.toFloat() * scale).coerceAtLeast(0f)
                    drawRoundRect(
                        color = Profit,
                        topLeft = Offset(left, baseline - barH),
                        size = Size(barWidth, barH),
                        cornerRadius = radius,
                    )
                } else {
                    val scale = if (maxNeg > 0) (size.height - baseline - 4.dp.toPx()) / maxNeg.toFloat() else 0f
                    val barH = (abs(value).toFloat() * scale).coerceAtLeast(0f)
                    drawRoundRect(
                        color = Loss,
                        topLeft = Offset(left, baseline),
                        size = Size(barWidth, barH),
                        cornerRadius = radius,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            items.forEach { (label, value) ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (abs(value) < 0.005) labelColor else pnlColor(value).copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Circular progress ring with a centred percentage. */
@Composable
fun WinRateRing(
    percent: Float,
    modifier: Modifier = Modifier,
    size: Dp = 92.dp,
    strokeWidth: Dp = 9.dp,
    ringColor: Color = Profit,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    caption: String? = null,
) {
    val animated = remember { Animatable(0f) }
    LaunchedEffect(percent) {
        animated.animateTo(percent.coerceIn(0f, 1f), animationSpec = tween(700, easing = FastOutSlowInEasing))
    }
    val sweep by animated.asState()

    val label = caption ?: "Progress"
    Box(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {
                contentDescription = "$label: ${Format.percent(percent * 100.0, 0)}"
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * sweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = Format.percent(percent * 100.0, 0),
                style = MaterialTheme.typography.titleLarge,
                color = White,
            )
            if (caption != null) {
                Text(caption, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
    }
}

/** Horizontal comparison bar with a coloured fill proportional to [fraction]. */
@Composable
fun ComparisonBar(
    label: String,
    valueText: String,
    fraction: Float,
    value: Double,
    modifier: Modifier = Modifier,
    caption: String? = null,
) {
    val barColor = pnlColor(value).let { if (abs(value) < 0.005) TextMuted else it }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = barColor,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        Brush.horizontalGradient(listOf(barColor.copy(alpha = 0.55f), barColor)),
                    ),
            )
        }
        if (caption != null) {
            Spacer(Modifier.height(4.dp))
            Text(caption, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
    }
}

/**
 * Tiny R-multiple readout: five dots, filled from the middle outwards.
 * A +2R trade lights two dots to the right, a −1R trade one dot to the left.
 */
@Composable
fun RStrip(r: Double?, modifier: Modifier = Modifier, dotSize: Dp = 5.dp) {
    val color = when {
        r == null -> TextMuted
        r > 0.05 -> Profit
        r < -0.05 -> Loss
        else -> TextMuted
    }
    val filled = when {
        r == null -> 0
        r > 0 -> r.roundToInt().coerceIn(1, 3)
        r < 0 -> (-r).roundToInt().coerceIn(1, 3)
        else -> 0
    }
    val direction = when {
        r == null -> 0
        r > 0 -> 1
        r < 0 -> -1
        else -> 0
    }

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { index ->
            val distanceFromCenter = 3 - index
            val isFilled = direction < 0 && distanceFromCenter <= filled
            Dot(isFilled, color, dotSize)
            if (index != 2) Spacer(Modifier.width(2.dp))
        }
        Spacer(Modifier.width(2.dp))
        Dot(filled == 0 || direction == 0, TextSecondary, dotSize)
        Spacer(Modifier.width(2.dp))
        repeat(3) { index ->
            val distanceFromCenter = index + 1
            val isFilled = direction > 0 && distanceFromCenter <= filled
            Dot(isFilled, color, dotSize)
            if (index != 2) Spacer(Modifier.width(2.dp))
        }
    }
}

@Composable
private fun Dot(filled: Boolean, color: Color, size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (filled) color else color.copy(alpha = 0.22f)),
    )
}

/** Bare sparkline for stat tiles. */
@Composable
fun Sparkline(
    values: List<Double>,
    modifier: Modifier = Modifier,
    color: Color = Signal,
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val minValue = values.min()
        val maxValue = values.max()
        val span = (maxValue - minValue).takeIf { it > 0.0001 } ?: 1.0
        val stepX = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { index, value ->
            val normalized = ((value - minValue) / span).toFloat()
            val x = index * stepX
            val y = 2.dp.toPx() + (size.height - 4.dp.toPx()) * (1f - normalized)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = color, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** Section wrapper with padding used by analytics charts. */
@Composable
fun ChartFrame(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    LedgerCard(modifier = modifier, contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = White)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
        Spacer(Modifier.height(14.dp))
        content()
    }
}
