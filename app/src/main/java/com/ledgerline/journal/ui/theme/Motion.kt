package com.ledgerline.journal.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Shared timing and physics for every animation in the app, so interactions feel like one system.
 * Micro-interactions stay inside 150-300ms, page transitions inside 400-600ms.
 */
object Motion {
    const val Micro = 180
    const val Short = 240
    const val Page = 420
    const val ListStagger = 60L

    /** Standard "ease out" curve: cubic-bezier(0.4, 0, 0.2, 1). */
    val Standard = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Spring used for press and release; stiffness 300, damping 20. */
    val Press = spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 300f)
}

/**
 * False when the system asks for reduced motion ("Remove animations" in accessibility settings).
 * Every motion helper reads this local, so one switch turns the whole app calm.
 */
val LocalMotionEnabled = staticCompositionLocalOf { true }

@Composable
fun rememberSystemMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        scale > 0f
    }
}

/**
 * Press + hover feedback for anything tappable: spring scale down on press, slight lift on hover.
 * Hover only fires with a mouse or trackpad, so touch devices are unaffected.
 */
@Composable
fun Modifier.pressFeedback(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressScale: Float = 0.95f,
    hoverScale: Float = 1.01f,
): Modifier {
    val motion = LocalMotionEnabled.current
    val pressed by interactionSource.collectIsPressedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val target = when {
        !enabled || !motion -> 1f
        pressed -> pressScale
        hovered -> hoverScale
        else -> 1f
    }
    val scale by animateFloatAsState(target, Motion.Press, label = "pressScale")
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Slide up 20dp while fading in, delayed by [index] to stagger a list or a column. */
@Composable
fun Modifier.staggerIn(index: Int = 0, enabled: Boolean = true): Modifier {
    val motion = LocalMotionEnabled.current
    val animated = enabled && motion
    var appeared by remember { mutableStateOf(!animated) }
    LaunchedEffect(animated) {
        if (animated && !appeared) {
            delay(index.coerceIn(0, 14) * Motion.ListStagger)
            appeared = true
        }
    }
    val rise by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(320, easing = Motion.Standard),
        label = "staggerIn",
    )
    return graphicsLayer {
        alpha = rise
        translationY = (1f - rise) * 20.dp.toPx()
    }
}

/**
 * Horizontal shake for invalid input: 0 → -10 → 10 → -5 → 5 → 0 over 400ms.
 * [trigger] must change (e.g. a new error message) for the shake to run again.
 */
@Composable
fun Modifier.shakeOnError(trigger: Any?, enabled: Boolean = true): Modifier {
    val motion = LocalMotionEnabled.current
    val amplitude = with(LocalDensity.current) { 10.dp.toPx() }
    val shift = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger != null && enabled && motion) {
            shift.snapTo(0f)
            shift.animateTo(-1f, tween(60, easing = Motion.Standard))
            shift.animateTo(1f, tween(80, easing = Motion.Standard))
            shift.animateTo(-0.5f, tween(80, easing = Motion.Standard))
            shift.animateTo(0.5f, tween(70, easing = Motion.Standard))
            shift.animateTo(0f, tween(70, easing = Motion.Standard))
        }
    }
    return graphicsLayer { translationX = shift.value * amplitude }
}
