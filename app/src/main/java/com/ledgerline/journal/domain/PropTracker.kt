package com.ledgerline.journal.domain

/** Simple fixed-balance calculation. It is not a broker or challenge rule engine. */
data class PropProgress(val netChange: Double, val lossUsed: Double, val remainingLoss: Double, val targetRemaining: Double)

fun propProgress(start: Double, current: Double, maxLoss: Double, target: Double): PropProgress? {
    if (listOf(start, current, maxLoss, target).any { !it.isFinite() } || start <= 0 || current < 0 || maxLoss <= 0 || target <= 0) return null
    val change = current - start
    val loss = (-change).coerceAtLeast(0.0)
    return PropProgress(change, loss, (maxLoss - loss).coerceAtLeast(0.0), (target - change).coerceAtLeast(0.0))
}
