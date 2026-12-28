package com.ledgerline.journal.ui.screens.analytics

import com.ledgerline.journal.domain.Bucket

internal const val MIN_FINDING_TRADES = 5

/**
 * Uses the first grouping with enough data, then its highest average P&L.
 * Ties are resolved by label (case-insensitively), then key and label, ascending.
 * Negative averages remain eligible; "highest" does not imply a profit.
 */
internal fun selectFinding(groups: List<Pair<String, List<Bucket>>>): InsightsFinding? {
    for ((group, buckets) in groups) {
        val best = buckets.asSequence()
            .filter { it.trades >= MIN_FINDING_TRADES && it.avgPnl.isFinite() }
            .sortedWith(compareByDescending<Bucket> { it.avgPnl }
                .thenBy { it.label.lowercase(java.util.Locale.ROOT) }
                .thenBy { it.key }
                .thenBy { it.label })
            .firstOrNull()
        if (best != null) return InsightsFinding(group, best)
    }
    return null
}

internal data class InsightsFinding(val group: String, val bucket: Bucket)
