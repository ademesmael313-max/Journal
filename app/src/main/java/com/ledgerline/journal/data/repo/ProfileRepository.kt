package com.ledgerline.journal.data.repo

import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.ledgerline.journal.data.model.UserProfile
import com.ledgerline.journal.data.model.profileFromDocument
import com.ledgerline.journal.data.model.toDocument
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Account settings at `users/{uid}/profile/main`. */
open class ProfileRepository(
    private val db: FirebaseFirestore?,
    private val uidProvider: () -> String?,
) {

    private fun document() = uidProvider()?.let { uid ->
        requireNotNull(db).collection(USERS).document(uid).collection(PROFILE).document(MAIN)
    }

    /** Emits null until the profile document exists. */
    open fun observeProfile(): Flow<UserProfile?> = callbackFlow {
        val ref = document()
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
            trySend(snapshot?.data?.let { profileFromDocument(it) })
        }
        awaitClose { registration.remove() }
    }

    open suspend fun save(profile: UserProfile): Result<Unit> = runCatching {
        val ref = document() ?: throw IllegalStateException("Not signed in")
        ref.set(profile.copy(updatedAt = System.currentTimeMillis()).toDocument()).await()
        Unit
    }

    /**
     * Creates the profile on first sign-in and keeps the Google display name, email and photo
     * in sync with whatever the account says today.
     */
    suspend fun syncFromUser(user: FirebaseUser): Result<UserProfile> = runCatching {
        val ref = document() ?: throw IllegalStateException("Not signed in")
        val now = System.currentTimeMillis()
        val existing = ref.get().await().data?.let { profileFromDocument(it) }
        val merged = (existing ?: UserProfile(uid = user.uid, createdAt = now)).copy(
            uid = user.uid,
            displayName = user.displayName?.takeIf { it.isNotBlank() } ?: existing?.displayName.orEmpty(),
            email = user.email?.takeIf { it.isNotBlank() } ?: existing?.email.orEmpty(),
            photoUrl = user.photoUrl?.toString()?.takeIf { it.isNotBlank() } ?: existing?.photoUrl,
            updatedAt = now,
        )
        ref.set(merged.toDocument()).await()
        merged
    }

    private companion object {
        const val USERS = "users"
        const val PROFILE = "profile"
        const val MAIN = "main"
    }
}
