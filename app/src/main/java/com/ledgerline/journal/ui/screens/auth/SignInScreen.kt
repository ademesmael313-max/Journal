package com.ledgerline.journal.ui.screens.auth

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.ledgerline.journal.ui.components.PrimaryButton
import com.ledgerline.journal.ui.theme.OutlineStrong
import com.ledgerline.journal.ui.theme.SurfaceHigh
import com.ledgerline.journal.ui.theme.TextPrimary
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.ApiException
import com.ledgerline.journal.data.repo.AuthRepository
import com.ledgerline.journal.ui.components.LedgerCard
import com.ledgerline.journal.ui.components.PulsingDots
import com.ledgerline.journal.ui.components.SecondaryButton
import com.ledgerline.journal.ui.theme.Cyan
import com.ledgerline.journal.ui.theme.Ink
import com.ledgerline.journal.ui.theme.Loss
import com.ledgerline.journal.ui.theme.Motion
import com.ledgerline.journal.ui.theme.Profit
import com.ledgerline.journal.ui.theme.Signal
import com.ledgerline.journal.ui.theme.TextMuted
import com.ledgerline.journal.ui.theme.TextSecondary
import com.ledgerline.journal.ui.theme.White
import com.ledgerline.journal.ui.theme.shakeOnError
import com.ledgerline.journal.ui.theme.staggerIn
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Google sign-in. The chosen account becomes the Firestore root (`users/{uid}`), so the journal
 * follows the user to every device they sign in on.
 */
@Composable
fun SignInScreen(
    webClientId: String,
    authRepository: AuthRepository,
    onGuest: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var isCreateAccount by remember { mutableStateOf(false) }
    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val idToken = account.idToken
            if (idToken == null) {
                loading = false
                error = "Google did not return an ID token"
            } else {
                scope.launch {
                    authRepository.signInWithGoogle(idToken).fold(
                        onSuccess = { loading = false },
                        onFailure = { e ->
                            loading = false
                            error = friendlyMessage(e)
                        },
                    )
                }
            }
        } catch (e: ApiException) {
            loading = false
            error = if (e.statusCode == 12501) null else friendlyMessage(e)
        }
    }

    SignInContent(
        isCreateAccount = isCreateAccount,
        displayName = displayName,
        email = email,
        password = password,
        loading = loading,
        error = error,
        onModeChange = { create ->
            isCreateAccount = create
            error = null
        },
        onDisplayNameChange = { displayName = it },
        onEmailChange = { email = it },
        onPasswordChange = { password = it },
        onSubmit = {
            loading = true
            error = null
            scope.launch {
                val result = if (isCreateAccount) {
                    authRepository.createAccountWithEmail(email, password, displayName)
                } else {
                    authRepository.signInWithEmail(email, password)
                }
                result.fold(
                    onSuccess = { loading = false },
                    onFailure = { e ->
                        loading = false
                        error = friendlyMessage(e)
                    },
                )
            }
        },
        onGoogle = {
            loading = true
            error = null
            launcher.launch(authRepository.signInIntent(webClientId))
        },
        onGuest = onGuest,
    )
}

/** Stateless sign-in body, split out so it can be rendered in @Preview without Firebase. */
@Composable
fun SignInContent(
    isCreateAccount: Boolean,
    displayName: String,
    email: String,
    password: String,
    loading: Boolean,
    error: String?,
    onModeChange: (Boolean) -> Unit = {},
    onDisplayNameChange: (String) -> Unit = {},
    onEmailChange: (String) -> Unit = {},
    onPasswordChange: (String) -> Unit = {},
    onSubmit: () -> Unit = {},
    onGoogle: () -> Unit = {},
    onGuest: () -> Unit = {},
) {
    Box(modifier = Modifier.fillMaxSize().background(Ink)) {
        AnimatedMesh()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(72.dp))

            Wordmark()

            Spacer(Modifier.height(10.dp))
            Text(
                text = "Every trade, accounted for.",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(44.dp))

            LedgerCard(modifier = Modifier.staggerIn(0), contentPadding = PaddingValues(18.dp)) {
                FeatureRow(Icons.Rounded.ShowChart, "Log the numbers", "Entry, exit, stop, target, size, fees — P&L and R-multiple calculated for you.", Cyan)
                Spacer(Modifier.height(16.dp))
                FeatureRow(Icons.Rounded.Psychology, "Log the mindset", "Emotion, mistakes, plan adherence and a self-rating for every single trade.", Signal)
                Spacer(Modifier.height(16.dp))
                FeatureRow(Icons.Rounded.CloudDone, "Synced to your Google account", "Stored in Cloud Firestore, live on every device, works offline too.", Profit)
            }

            Spacer(Modifier.height(24.dp))

            LedgerCard(modifier = Modifier.staggerIn(1), contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceHigh)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AuthModeTab(
                        label = "Sign in",
                        selected = !isCreateAccount,
                        onClick = { onModeChange(false) },
                        modifier = Modifier.weight(1f),
                    )
                    AuthModeTab(
                        label = "Create account",
                        selected = isCreateAccount,
                        onClick = { onModeChange(true) },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(14.dp))

                AnimatedVisibility(visible = isCreateAccount) {
                    Column {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = onDisplayNameChange,
                            label = { Text("Display name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = authFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    label = { Text("Email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                    colors = authFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    colors = authFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                )
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    text = if (isCreateAccount) "Create account" else "Sign in",
                    loading = loading,
                    enabled = !loading && email.isNotBlank() && password.length >= 6,
                    onClick = onSubmit,
                )
            }

            Spacer(Modifier.height(16.dp))
            Text("or", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            Spacer(Modifier.height(16.dp))

            GoogleButton(
                loading = loading,
                onClick = onGoogle,
                modifier = Modifier.staggerIn(2),
            )

            Spacer(Modifier.height(12.dp))
            SecondaryButton("Continue on this device", onGuest, modifier = Modifier.staggerIn(3))
            Text("Guest trades stay on this device and do not automatically sync.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

            AnimatedVisibility(
                visible = error != null,
                enter = fadeIn(tween(220)) + slideInVertically(tween(260, easing = Motion.Standard)) { -it / 2 },
                exit = fadeOut(tween(140)),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Loss,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.shakeOnError(error),
                    )
                }
            }

            Spacer(Modifier.height(28.dp))
            Text(
                text = "By continuing you agree to store your journal in your own Google Cloud project.",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun Wordmark() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(Signal, Color(0xFF4A32C9)))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = "Ledgerline",
            style = MaterialTheme.typography.headlineLarge,
            color = White,
            letterSpacing = (-0.5).sp,
        )
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, body: String, tint: Color) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = White)
            Spacer(Modifier.height(2.dp))
            Text(body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

/** White Google-branded pill. The "G" is drawn with four arcs plus the blue crossbar. */
@Composable
fun GoogleButton(
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .clickable(enabled = !loading, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (loading) {
            PulsingDots(Color(0xFF1F1F1F), dotSize = 6.dp)
            Spacer(Modifier.width(12.dp))
            Text("Signing in…", color = Color(0xFF1F1F1F), style = MaterialTheme.typography.titleMedium)
        } else {
            GoogleG(modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text("Continue with Google", color = Color(0xFF1F1F1F), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun GoogleG(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.20f
        val diameter = size.minDimension - stroke
        val topLeft = Offset(stroke / 2f, stroke / 2f)
        val arcSize = Size(diameter, diameter)
        val style = Stroke(width = stroke, cap = StrokeCap.Butt)

        drawArc(Color(0xFFEA4335), startAngle = 225f, sweepAngle = 90f, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
        drawArc(Color(0xFFFBBC05), startAngle = 135f, sweepAngle = 90f, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
        drawArc(Color(0xFF34A853), startAngle = 45f, sweepAngle = 90f, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
        drawArc(Color(0xFF4285F4), startAngle = -45f, sweepAngle = 90f, useCenter = false, topLeft = topLeft, size = arcSize, style = style)

        drawRect(
            color = Color(0xFF4285F4),
            topLeft = Offset(size.width / 2f, size.height / 2f - stroke / 2f),
            size = Size(size.width / 2f - stroke / 2f, stroke),
        )
    }
}

/** Slow drifting colour field behind the sign-in card. */
@Composable
private fun AnimatedMesh() {
    val transition = rememberInfiniteTransition(label = "mesh")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(11_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "meshPhase",
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val t = phase * 2f * PI.toFloat()
        val radius = size.maxDimension * 0.55f

        fun blob(color: Color, cx: Float, cy: Float, alpha: Float) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = alpha), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = radius,
                ),
                radius = radius,
                center = Offset(cx, cy),
            )
        }

        blob(
            Signal,
            cx = size.width * (0.25f + 0.12f * cos(t)),
            cy = size.height * (0.18f + 0.08f * sin(t)),
            alpha = 0.42f,
        )
        blob(
            Cyan,
            cx = size.width * (0.85f + 0.08f * sin(t * 0.8f)),
            cy = size.height * (0.45f + 0.1f * cos(t * 0.7f)),
            alpha = 0.20f,
        )
        blob(
            Profit,
            cx = size.width * (0.35f + 0.1f * cos(t * 0.6f)),
            cy = size.height * (0.88f + 0.05f * sin(t)),
            alpha = 0.16f,
        )
    }
}

private fun friendlyMessage(e: Throwable): String = when {
    e is ApiException && e.statusCode == 12501 -> "Sign-in cancelled"
    e is ApiException && e.statusCode == 12500 -> "Google sign-in is not linked to this app yet (web client ID)"
    e is ApiException && e.statusCode == 7 -> "No network connection"
    e is ApiException -> "Google sign-in failed (code ${e.statusCode})"
    e.message?.contains("network", ignoreCase = true) == true -> "Network error — check your connection"
    else -> e.message ?: "Sign-in failed"
}

@Composable
private fun AuthModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background by animateColorAsState(
        targetValue = if (selected) Signal else Color.Transparent,
        animationSpec = tween(220, easing = Motion.Standard),
        label = "authTabBg",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) White else TextSecondary,
        animationSpec = tween(220, easing = Motion.Standard),
        label = "authTabText",
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
        )
    }
}

@Composable
private fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedBorderColor = Signal,
    unfocusedBorderColor = OutlineStrong,
    focusedLabelColor = Signal,
    unfocusedLabelColor = TextSecondary,
    cursorColor = Signal,
)
