package com.ledgerline.journal.ui.screens.settings

import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.UserProfile
import org.junit.Assert.*
import org.junit.Test

class RestorePolicyTest {
    @Test fun preservesSignedInIdentityButRestoresPreferences() {
        val current = UserProfile(uid = "current", email = "current@example.com", displayName = "Current")
        val backup = UserProfile(uid = "old", email = "old@example.com", currency = "EUR")
        val result = restoredProfile(backup, current)
        assertEquals("current", result.uid)
        assertEquals("current@example.com", result.email)
        assertEquals("Current", result.displayName)
        assertEquals("EUR", result.currency)
    }
    @Test fun restoresTradeWithoutForeignDeviceUri() {
        val backup = Trade(id = "t1", screenshotUri = "content://old/image")
        assertEquals("content://local/image", restoredTrade(backup, mapOf("t1" to "content://local/image")).screenshotUri)
        assertNull(restoredTrade(backup, emptyMap()).screenshotUri)
    }
}
