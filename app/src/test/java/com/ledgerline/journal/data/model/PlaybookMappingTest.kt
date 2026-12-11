package com.ledgerline.journal.data.model

import org.junit.Assert.*
import org.junit.Test

class PlaybookMappingTest {
    @Test fun profileRulesRoundTrip() {
        val profile = UserProfile(playbook = mapOf("Breakout" to "Trend confirmed\nRisk defined"))
        assertEquals(profile.playbook, profileFromDocument(profile.toDocument()).playbook)
    }
    @Test fun tradeChecklistRemainsSnapshot() {
        val trade = Trade(id = "1", strategy = "Breakout", checklistStrategy = "Breakout", checklistRules = listOf("Trend", "Risk"), checklistCompleted = listOf("Risk"))
        val restored = tradeFromDocument(trade.id, trade.toDocument())
        assertEquals(trade.checklistStrategy, restored.checklistStrategy)
        assertEquals(trade.checklistRules, restored.checklistRules)
        assertEquals(trade.checklistCompleted, restored.checklistCompleted)
    }
    @Test fun olderDocumentsDefaultToEmptyPlaybook() {
        assertTrue(profileFromDocument(emptyMap()).playbook.isEmpty())
        assertTrue(tradeFromDocument("1", emptyMap()).checklistRules.isEmpty())
    }
}
