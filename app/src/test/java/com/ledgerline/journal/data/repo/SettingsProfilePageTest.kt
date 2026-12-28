package com.ledgerline.journal.data.repo

import com.ledgerline.journal.data.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsProfilePageTest {
    @Test fun savingAccountPreservesCurrentRiskAndOtherSettings() {
        val current = UserProfile(currency = "USD", startingBalance = 25000.0, riskPercent = 2.0, dailyLossLimit = 200.0, propTrackerEnabled = true, playbook = mapOf("Model" to "Rule"))
        val staleDraft = UserProfile(currency = "EUR", hideAmounts = true, startingBalance = 1.0, riskPercent = 99.0)
        val saved = mergeSettingsPage(current, staleDraft, SettingsProfilePage.ACCOUNT)
        assertEquals(current.copy(currency = "EUR", hideAmounts = true), saved)
    }

    @Test fun savingRiskPreservesCurrentAccountAndOtherSettings() {
        val current = UserProfile(currency = "ETB", hideAmounts = true, strategies = listOf("A"), propMaxLoss = 50.0)
        val staleDraft = UserProfile(currency = "USD", hideAmounts = false, startingBalance = 1000.0, riskPercent = 0.5, propMaxLoss = 100.0)
        val saved = mergeSettingsPage(current, staleDraft, SettingsProfilePage.RISK)
        assertEquals(current.copy(startingBalance = 1000.0, riskPercent = 0.5, propMaxLoss = 100.0), saved)
    }

    @Test fun remotePageFieldSetsDoNotOverlap() {
        assertTrue(SettingsProfilePage.ACCOUNT.fields.intersect(SettingsProfilePage.RISK.fields).isEmpty())
    }
}
