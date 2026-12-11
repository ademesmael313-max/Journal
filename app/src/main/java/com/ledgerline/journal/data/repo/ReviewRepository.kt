package com.ledgerline.journal.data.repo

import com.google.firebase.firestore.FirebaseFirestore
import com.ledgerline.journal.data.model.DailyReview
import com.ledgerline.journal.data.model.reviewFromDocument
import com.ledgerline.journal.data.model.toDocument
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Cloud Firestore access for daily reviews: `users/{uid}/reviews/{yyyy-MM-dd}`.
 * One document per day; saving the same day overwrites it.
 */
open class ReviewRepository(
    private val db: FirebaseFirestore?,
    private val uidProvider: () -> String?,
) {

    private fun collection() = uidProvider()?.let { uid ->
        requireNotNull(db).collection(USERS).document(uid).collection(REVIEWS)
    }

    /** Newest day first. Emits `null` until the first snapshot arrives. */
    open fun observeReviews(): Flow<List<DailyReview>?> = callbackFlow {
        val ref = collection()
        if (ref == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val registration = ref.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val reviews = snapshot?.documents?.mapNotNull { doc ->
                doc.data?.let { reviewFromDocument(doc.id, it) }
            } ?: emptyList()
            trySend(reviews.sortedByDescending { it.date })
        }
        awaitClose { registration.remove() }
    }

    open suspend fun save(review: DailyReview): Result<Unit> = runCatching {
        val ref = collection() ?: throw IllegalStateException("Not signed in")
        require(review.date.isNotBlank()) { "A review needs a date" }
        ref.document(review.date).set(
            review.copy(updatedAt = System.currentTimeMillis()).toDocument(),
        ).await()
        Unit
    }

    private companion object {
        const val USERS = "users"
        const val REVIEWS = "reviews"
    }
}
