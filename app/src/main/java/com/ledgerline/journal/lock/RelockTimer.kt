package com.ledgerline.journal.lock

/** Monotonic time avoids changes to the device wall clock affecting the timeout. */
class RelockTimer(private val nowMillis: () -> Long) {
    private var stoppedAt: Long? = null
    fun stopped() { stoppedAt = nowMillis() }
    fun resumed(): Boolean {
        val start = stoppedAt ?: return false
        stoppedAt = null
        val now = nowMillis()
        return now < start || now - start >= 30_000L
    }
}
