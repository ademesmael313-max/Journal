package com.ledgerline.journal.ui.components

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
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(points.size) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(900, easing = FastOutSlowInEasing))
    }
    val reveal by progress.asState()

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

    Canvas(modifier = modifier.semantics { contentDescription = description }) {
        if (points.size < 2) {
            drawLine(
                color = TextMuted.copy(alpha = 0.4f),
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 10f)),
            )
            return@Canvas
        }

        val values = points.map { it.equity }
        val minValue = values.min()
        val maxValue = values.max()
        val span = (maxValue - minValue).takeIf { it > 0.0001 } ?: 1.0
        val padTop = 10.dp.toPx()
        val padBottom = 6.dp.toPx()
        val drawableHeight = size.height - padTop - padBottom
        val stepX = size.width / (points.size - 1)

        fun toOffset(index: Int): Offset {
            val normalized = ((values[index] - minValue) / span).toFloat()
            return Offset(
                x = index * stepX,
                y = padTop + drawableHeight * (1f - normalized),
            )
        }

        val offsets = points.indices.map(::toOffset)
        val line = Path().apply { smoothThrough(offsets) }
        val area = Path().apply {
            smoothThrough(offsets)
            lineTo(offsets.last().x, size.height)
            lineTo(offsets.first().x, size.height)
            close()
        }

        clipRect(right = size.width * reveal) {
            drawPath(
                path = area,
                brush = Brush.verticalGradient(
                    colors = listOf(fillTop, fillBottom),
                    startY = padTop,
                    endY = size.height,
                ),
            )
            drawPath(
                path = line,
                color = lineColor,
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        if (showEndDot && reveal > 0.98f) {
            val end = offsets.last()
            drawCircle(
                color = lineColor.copy(alpha = pulseAlpha),
                radius = 9.dp.toPx(),
                center = end,
            )
            drawCircle(color = lineColor, radius = 4.dp.toPx(), center = end)
            drawCircle(color = White, radius = 1.6.dp.toPx(), center = end)
        }
    }
}

/** Quadratic-ish smoothing through the given points. */
private fun Path.smoothThrough(points: List<Offset>) {
    moveTo(points.first().x, points.first().y)
    for (i in 1 until points.size) {
        val previous = points[i - 1]
        val current = points[i]
        val midX = (previous.x + current.x) / 2f
        cubicTo(midX, previous.y, midX, current.y, current.x, current.y)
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
