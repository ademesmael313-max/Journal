package com.ledgerline.journal.ui.components

import kotlin.math.roundToInt

/** Nearest equally spaced chart point, or null when no usable geometry exists. */
internal fun nearestEquityPointIndex(x: Float, width: Float, count: Int): Int? {
    if (count < 2 || !width.isFinite() || width <= 0f || !x.isFinite()) return null
    return (x.coerceIn(0f, width) / width * (count - 1)).roundToInt().coerceIn(0, count - 1)
}
