package com.ledgerline.journal.di

import android.annotation.SuppressLint
import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.ledgerline.journal.data.repo.AuthRepository
import com.ledgerline.journal.data.repo.GoogleDriveSyncRepository
import com.ledgerline.journal.data.repo.ProfileRepository
import com.ledgerline.journal.data.repo.TradeRepository
import com.ledgerline.journal.data.repo.LocalTradeRepository
import com.ledgerline.journal.data.repo.LocalProfileRepository
import com.ledgerline.journal.data.repo.LocalReviewRepository
import com.ledgerline.journal.data.repo.ReviewRepository

/**
 * Manual dependency container. Everything the app needs is created once per process and handed
 * to ViewModels through [JournalViewModelFactory] — no DI framework, nothing to configure.
 */
class AppContainer(private val app: Application) {

    /** False until `app/google-services.json` is present and processed. */
    val firebaseConfigured: Boolean = runCatching {
        FirebaseApp.initializeApp(app)
        FirebaseApp.getApps(app).isNotEmpty()
    }.getOrDefault(false)

    /**
     * OAuth web client id from the Firebase config. It is what lets the Google ID token be
     * accepted by Firebase Auth. Null means the Firebase project is not wired up yet.
     */
    val webClientId: String? = if (firebaseConfigured) resolveWebClientId(app) else null

    private val auth: FirebaseAuth? =
        if (firebaseConfigured) runCatching { FirebaseAuth.getInstance() }.getOrNull() else null

    private val firestore: FirebaseFirestore? =
        if (firebaseConfigured) runCatching { FirebaseFirestore.getInstance() }.getOrNull() else null

    val authRepository: AuthRepository? = auth?.let { AuthRepository(it, app) }

    val tradeRepository: TradeRepository? = firestore?.let {
        TradeRepository(it) { auth?.currentUser?.uid }
    }

    val profileRepository: ProfileRepository? = firestore?.let {
        ProfileRepository(it) { auth?.currentUser?.uid }
    }

    val reviewRepository: ReviewRepository? = firestore?.let {
        ReviewRepository(it) { auth?.currentUser?.uid }
    }

    val localTrades = LocalTradeRepository(app)
    val localProfile = LocalProfileRepository(app)
    val localReviews = LocalReviewRepository(app)
    val googleDriveSyncRepository = GoogleDriveSyncRepository(app)

    /** True when sign-in can actually work; the UI falls back to a setup screen otherwise. */
    val isReady: Boolean get() = authRepository != null && tradeRepository != null && profileRepository != null && !webClientId.isNullOrBlank()

    companion object {
        @SuppressLint("DiscouragedApi")
        private fun resolveWebClientId(context: android.content.Context): String? = runCatching {
            val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (id == 0) null else context.getString(id)
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }
}
