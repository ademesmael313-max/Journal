package com.ledgerline.journal.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private val LedgerColors = darkColorScheme(
    primary = Signal,
    onPrimary = Color.White,
    primaryContainer = SignalDeep,
    onPrimaryContainer = Color.White,
    inversePrimary = SignalSoft,

    secondary = Cyan,
    onSecondary = Ink,
    secondaryContainer = Color(0xFF123C44),
    onSecondaryContainer = Color(0xFFB8F2FA),

    tertiary = Amber,
    onTertiary = Ink,
    tertiaryContainer = Color(0xFF3D2C0E),
    onTertiaryContainer = Color(0xFFFFE3B8),

    error = Loss,
    onError = Color.White,
    errorContainer = Color(0xFF3D1220),
    onErrorContainer = Color(0xFFFFD9DE),

    background = Ink,
    onBackground = TextPrimary,

    surface = Surface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceHigh,
    onSurfaceVariant = TextSecondary,

    surfaceContainerLowest = Color(0xFF05070B),
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = Surface,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHighest,
    surfaceDim = Ink,
    surfaceBright = SurfaceHighest,
    surfaceTint = Signal,

    inverseSurface = Color(0xFFE6EAF2),
    inverseOnSurface = Color(0xFF131722),

    outline = OutlineStrong,
    outlineVariant = OutlineSoft,
    scrim = Color.Black,
)

@Composable
fun LedgerlineTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LedgerColors,
        typography = LedgerTypography,
        shapes = LedgerShapes,
        content = content,
    )
}

/** Mint for profit, coral for loss, muted for flat. */
fun pnlColor(value: Double): Color = when {
    value > 0.005 -> Profit
    value < -0.005 -> Loss
    else -> TextMuted
}
