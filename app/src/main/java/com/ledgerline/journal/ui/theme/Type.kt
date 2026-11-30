package com.ledgerline.journal.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

private const val TABULAR_FIGURES = "tnum"

private fun style(
    size: Int,
    line: Float,
    weight: FontWeight,
    tracking: Float = 0f,
    tabular: Boolean = false,
): TextStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = (size * line).sp,
    letterSpacing = tracking.sp,
    fontFeatureSettings = if (tabular) TABULAR_FIGURES else null,
)

/**
 * Typography for the whole app. Numeric styles (display*, label*) enable tabular figures so
 * amounts keep a steady width while they animate.
 */
val LedgerTypography = Typography(
    displayLarge = style(46, 1.02f, FontWeight.Bold, -1.8f, tabular = true),
    displayMedium = style(34, 1.08f, FontWeight.Bold, -1.2f, tabular = true),
    displaySmall = style(28, 1.12f, FontWeight.Bold, -0.8f, tabular = true),
    headlineLarge = style(26, 1.20f, FontWeight.Bold, -0.6f),
    headlineMedium = style(22, 1.25f, FontWeight.Bold, -0.4f),
    headlineSmall = style(19, 1.30f, FontWeight.SemiBold, -0.2f),
    titleLarge = style(18, 1.35f, FontWeight.SemiBold, -0.2f),
    titleMedium = style(16, 1.40f, FontWeight.SemiBold, -0.1f),
    titleSmall = style(14, 1.40f, FontWeight.Medium, 0f),
    bodyLarge = style(16, 1.50f, FontWeight.Normal, 0f),
    bodyMedium = style(14, 1.50f, FontWeight.Normal, 0.1f),
    bodySmall = style(12, 1.45f, FontWeight.Normal, 0.2f),
    labelLarge = style(14, 1.20f, FontWeight.SemiBold, 0.2f, tabular = true),
    labelMedium = style(12, 1.20f, FontWeight.SemiBold, 0.5f, tabular = true),
    labelSmall = style(10, 1.20f, FontWeight.SemiBold, 0.9f, tabular = true),
)

/** Letter spacing used for small all-caps labels. */
val CapsTracking: TextUnit = 1.1.sp
