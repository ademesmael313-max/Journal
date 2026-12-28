package com.ledgerline.journal.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class ThemeContrastTest {
    private fun luminance(c: Color): Double {
        fun linear(v: Float): Double = if (v <= 0.04045f) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        return 0.2126 * linear(c.red) + 0.7152 * linear(c.green) + 0.0722 * linear(c.blue)
    }
    private fun ratio(foreground: Color, background: Color): Double {
        val a = luminance(foreground)
        val b = luminance(background)
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    @Test fun textTokensAreReadableOnInkSurfaces() {
        val foregrounds = listOf(TextPrimary, TextSecondary, TextMuted, SignalSoft, Profit, Loss, Amber, White)
        val backgrounds = listOf(Ink, InkElevated, SurfaceLow, Surface, SurfaceHigh, SurfaceHighest)
        for (fg in foregrounds) for (bg in backgrounds) {
            assertTrue("$fg on $bg: ${ratio(fg, bg)}", ratio(fg, bg) >= 4.5)
        }
    }

    @Test fun actionAndDestructiveButtonTextIsReadable() {
        assertTrue(ratio(White, SignalDeep) >= 4.5)
        assertTrue(ratio(Ink, SignalSoft) >= 4.5)
        assertTrue(ratio(Loss, Color(0xFF3D1220)) >= 4.5)
        assertTrue(ratio(TextSecondary, SurfaceHigh) >= 4.5)
    }
}
