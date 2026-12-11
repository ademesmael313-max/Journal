package com.ledgerline.journal.data.repo

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.UserProfile
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JournalBackupCodecTest {
    @Test fun roundTripPreservesTradeAndPreferences() {
        val trade = Trade(id = "t1", symbol = "EURUSD", entryTime = 100, entryPrice = 1.2, quantity = 10.0, notes = "review", exitPrice = null, screenshotUri = "content://example/image")
        val profile = UserProfile(currency = "EUR", startingBalance = 1000.0, playbook = mapOf("Model" to "Rule one\nRule two"), dailyWentWell = mapOf("2026-12-04" to "Patience"), propTrackerEnabled = true, propCurrentBalance = 9500.0, propMaxLoss = 1000.0, propProfitTarget = 800.0)
        val decoded = JournalBackupCodec.decode(JournalBackupCodec.encode(profile, listOf(trade)))
        assertEquals(trade.copy(screenshotUri = null), decoded.trades.single())
        assertEquals(profile.playbook, decoded.profile.playbook)
        assertEquals(profile.dailyWentWell, decoded.profile.dailyWentWell)
        assertEquals(profile.propTrackerEnabled, decoded.profile.propTrackerEnabled)
        assertEquals(profile.propCurrentBalance, decoded.profile.propCurrentBalance, 0.0)
        assertEquals(profile.currency, decoded.profile.currency)
        assertEquals(profile.startingBalance, decoded.profile.startingBalance, 0.0)
    }
    @Test(expected = IllegalArgumentException::class) fun rejectsOtherFormats() {
        JournalBackupCodec.decode("{\"version\":1,\"trades\":[]}")
    }
}
