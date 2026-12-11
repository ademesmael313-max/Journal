package com.ledgerline.journal.data.model

import org.junit.Assert.*
import org.junit.Test

class DailyReviewMappingTest {
    @Test fun profileReviewRoundTrips() {
        val profile = UserProfile(dailyWentWell = mapOf("2026-12-04" to "Kept risk small"), dailyImprove = mapOf("2026-12-04" to "Avoid early entry"))
        val restored = profileFromDocument(profile.toDocument())
        assertEquals(profile.dailyWentWell, restored.dailyWentWell)
        assertEquals(profile.dailyImprove, restored.dailyImprove)
    }
    @Test fun oldProfilesHaveNoReviews() {
        assertTrue(profileFromDocument(emptyMap()).dailyWentWell.isEmpty())
        assertTrue(profileFromDocument(emptyMap()).dailyImprove.isEmpty())
    }
}
