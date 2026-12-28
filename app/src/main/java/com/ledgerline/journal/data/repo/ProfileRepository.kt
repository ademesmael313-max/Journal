package com.ledgerline.journal.data.repo

import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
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

    /** Update privacy without writing a stale copy of other profile fields. */
    open suspend fun saveHideAmounts(hidden: Boolean): Result<Unit> = runCatching {
        val ref = document() ?: throw IllegalStateException("Not signed in")
        ref.set(mapOf("hideAmounts" to hidden), SetOptions.mergeFields("hideAmounts")).await()
        Unit
    }

    /** Update only the playbook field, without replacing unrelated profile changes. */
    open suspend fun savePlaybook(playbook: Map<String, String>): Result<Unit> = runCatching {
        val ref = document() ?: throw IllegalStateException("Not signed in")
        ref.set(mapOf("playbook" to playbook), SetOptions.mergeFields("playbook")).await()
        Unit
    }

    /** Settings no longer edits playbook; do not overwrite it with an older draft. */
    open suspend fun saveSettings(profile: UserProfile): Result<Unit> = runCatching {
        val ref = document() ?: throw IllegalStateException("Not signed in")
        val fields = profile.copy(updatedAt = System.currentTimeMillis()).toDocument().filterKeys { it in settingsFields }
        ref.set(fields, SetOptions.mergeFields(fields.keys.toList())).await()
        Unit
    }

    /** Persist only fields owned by the specified settings page. */
    open suspend fun saveSettingsPage(profile: UserProfile, page: SettingsProfilePage): Result<Unit> = runCatching {
        val ref = document() ?: throw IllegalStateException("Not signed in")
        val fields = profile.copy(updatedAt = System.currentTimeMillis()).toDocument()
            .filterKeys { it in page.fields || it == "updatedAt" }
        ref.set(fields, SetOptions.mergeFields(fields.keys.toList())).await()
        Unit
    }

    open suspend fun saveDailyReview(date: String, wentWell: String, improve: String): Result<Unit> = runCatching {
        val ref = document() ?: throw IllegalStateException("Not signed in")
        require(runCatching { java.time.LocalDate.parse(date) }.isSuccess) { "Invalid review date" }
        ref.set(mapOf("dailyWentWell" to mapOf(date to wentWell), "dailyImprove" to mapOf(date to improve)), SetOptions.merge()).await()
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
        // Only update identity fields: overwriting the whole profile can race with edits on
        // another device. Firestore fills missing preferences with defaults on reads.
        val identity = mutableMapOf<String, Any>(
            "uid" to user.uid,
            "displayName" to merged.displayName,
            "email" to merged.email,
            "updatedAt" to now,
        )
        merged.photoUrl?.let { identity["photoUrl"] = it }
        if (existing == null) identity["createdAt"] = now
        ref.set(identity, SetOptions.merge()).await()
        merged
    }

    private companion object {
        val settingsFields = setOf("startingBalance", "riskPercent", "dailyLossLimit", "propTrackerEnabled", "propCurrentBalance", "propMaxLoss", "propProfitTarget", "currency", "defaultSymbol", "defaultAssetClass", "strategies", "setups", "hideAmounts", "updatedAt")
        const val USERS = "users"
        const val PROFILE = "profile"
        const val MAIN = "main"
    }
}

/** Settings pages own disjoint fields; no stored profile format is changed. */
enum class SettingsProfilePage(val fields: Set<String>) {
    ACCOUNT(setOf("currency", "hideAmounts")),
    RISK(setOf("startingBalance", "riskPercent", "dailyLossLimit", "propTrackerEnabled", "propCurrentBalance", "propMaxLoss", "propProfitTarget")),
}

fun mergeSettingsPage(current: UserProfile, draft: UserProfile, page: SettingsProfilePage): UserProfile = when (page) {
    SettingsProfilePage.ACCOUNT -> current.copy(currency = draft.currency, hideAmounts = draft.hideAmounts)
    SettingsProfilePage.RISK -> current.copy(startingBalance = draft.startingBalance, riskPercent = draft.riskPercent,
        dailyLossLimit = draft.dailyLossLimit, propTrackerEnabled = draft.propTrackerEnabled,
        propCurrentBalance = draft.propCurrentBalance, propMaxLoss = draft.propMaxLoss, propProfitTarget = draft.propProfitTarget)
}
