package com.ledgerline.journal.data.repo

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Google Sign-In bridged into Firebase Authentication. The account that signs in here is the
 * one whose journal lives under `users/{uid}/...` in Cloud Firestore.
 */
class AuthRepository(
    private val auth: FirebaseAuth,
    private val context: Context,
) {

    val isSignedIn: Boolean get() = auth.currentUser != null

    fun currentUser(): FirebaseUser? = auth.currentUser

    /** Emits the signed-in user (or null) now and on every auth change. */
    fun observeUser(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { state -> trySend(state.currentUser) }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    /** Intent for the Google account chooser. [webClientId] comes from the Firebase config. */
    fun signInIntent(webClientId: String): Intent {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(webClientId)
            .requestEmail()
            .requestProfile()
            .build()
        return GoogleSignIn.getClient(context, options).signInIntent
    }

    /** Exchanges the Google ID token for a Firebase session. */
    suspend fun signInWithGoogle(idToken: String): Result<FirebaseUser> = runCatching {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val user = auth.signInWithCredential(credential).await().user
        user ?: throw IllegalStateException("Google sign-in returned no account")
    }

    suspend fun signOut() {
        runCatching {
            GoogleSignIn.getClient(context, GoogleSignInOptions.DEFAULT_SIGN_IN).signOut().await()
        }
        auth.signOut()
    }
}
