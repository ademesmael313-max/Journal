package com.ledgerline.journal.domain

import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.data.model.toDocument
import com.ledgerline.journal.data.model.profileFromDocument
import org.junit.Assert.*
import org.junit.Test

class PropTrackerTest {
    @Test fun computesFixedLossAndTargetRemaining() {
        val progress = propProgress(10000.0, 9600.0, 1000.0, 800.0)!!
        assertEquals(400.0, progress.lossUsed, 0.0)
        assertEquals(600.0, progress.remainingLoss, 0.0)
        assertEquals(1200.0, progress.targetRemaining, 0.0)
    }
    @Test fun clampsRemainingAmountsAndRejectsInvalidInputs() {
        assertEquals(0.0, propProgress(10000.0, 8900.0, 1000.0, 800.0)!!.remainingLoss, 0.0)
        assertEquals(0.0, propProgress(10000.0, 10900.0, 1000.0, 800.0)!!.targetRemaining, 0.0)
        assertNull(propProgress(10000.0, 9000.0, 0.0, 800.0))
        assertNull(propProgress(Double.NaN, 9000.0, 1000.0, 800.0))
    }
    @Test fun profileSettingsRoundTrip() {
        val profile = UserProfile(propTrackerEnabled = true, propCurrentBalance = 9500.0, propMaxLoss = 1000.0, propProfitTarget = 800.0)
        val restored = profileFromDocument(profile.toDocument())
        assertTrue(restored.propTrackerEnabled)
        assertEquals(9500.0, restored.propCurrentBalance, 0.0)
        assertEquals(1000.0, restored.propMaxLoss, 0.0)
        assertEquals(800.0, restored.propProfitTarget, 0.0)
    }
}
