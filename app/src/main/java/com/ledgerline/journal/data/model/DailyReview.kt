package com.ledgerline.journal.data.model

/**
 * One day's reflection, stored at `users/{uid}/reviews/{yyyy-MM-dd}`.
 * The date is the document id, so each day has exactly one review.
 */
data class DailyReview(
    val date: String = "",
    val grade: DayGrade? = null,
    val mood: String = "",
    val lessons: String = "",
    val tomorrowFocus: String = "",
    val updatedAt: Long = 0L,
) {
    val isEmpty: Boolean
        get() = grade == null && mood.isBlank() && lessons.isBlank() && tomorrowFocus.isBlank()
}
