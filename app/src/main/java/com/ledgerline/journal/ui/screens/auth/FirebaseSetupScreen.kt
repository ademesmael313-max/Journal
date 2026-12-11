package com.ledgerline.journal.ui.screens.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ledgerline.journal.ui.components.LedgerCard
import com.ledgerline.journal.ui.components.SecondaryButton
import com.ledgerline.journal.ui.theme.TextSecondary
import com.ledgerline.journal.ui.theme.staggerIn

@Composable
fun FirebaseSetupScreen(firebaseConfigured: Boolean, webClientIdPresent: Boolean, onGuest: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Spacer(Modifier.height(42.dp))
        Text(
            "LEDGERLINE / SETUP",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.staggerIn(0),
        )
        Text(
            "Your journal needs a home.",
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.staggerIn(1),
        )
        Text(
            "Connect a Firebase project to enable Google sign-in and private cloud storage.",
            color = TextSecondary,
            modifier = Modifier.staggerIn(2),
        )
        LedgerCard(modifier = Modifier.staggerIn(3)) {
            Text("1  Create a Firebase project and add Android app com.ledgerline.journal")
            Spacer(Modifier.height(16.dp))
            Text("2  Enable Google sign-in and Cloud Firestore; add your signing SHA-1.")
            Spacer(Modifier.height(16.dp))
            Text("3  Place google-services.json in the app folder and rebuild.")
        }
        SecondaryButton("Continue on this device", onGuest, modifier = Modifier.staggerIn(4))
        Text(
            "Guest trades stay on this device and do not automatically sync.",
            color = TextSecondary,
            modifier = Modifier.staggerIn(5),
        )
        Text("See firebase-setup.md in the project for security rules and complete instructions. Firebase configured: $firebaseConfigured · OAuth client found: $webClientIdPresent", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}
