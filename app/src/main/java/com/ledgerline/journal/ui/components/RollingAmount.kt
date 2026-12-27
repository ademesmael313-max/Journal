package com.ledgerline.journal.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import com.ledgerline.journal.ui.theme.TextSecondary
import com.ledgerline.journal.ui.theme.pnlColor
import com.ledgerline.journal.util.Format

private class PreviousAmount(var value: Double? = null)

/** A single accessible amount whose changing characters roll independently. */
@Composable
fun RollingAmount(
    value: Double,
    currency: String,
    hideAmounts: Boolean,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineLarge,
) {
    val numericStyle = style.copy(fontFeatureSettings = "tnum")
    if (hideAmounts) {
        // Do not retain a value, transition or value-dependent color while hidden.
        Text("••••••", modifier = modifier, style = numericStyle, color = TextSecondary)
    } else {
        val previous = remember { PreviousAmount() }
        val direction = amountDirection(previous.value, value)
        SideEffect { previous.value = value }
        val formatted = Format.moneySigned(value, currency)
        val color by animateColorAsState(pnlColor(value), label = "amount color")
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(modifier = modifier
                .clearAndSetSemantics { contentDescription = formatted }
                .horizontalScroll(rememberScrollState())) {
                alignAmountCharacters(formatted).forEach { column ->
                    key(column.positionFromRight) {
                        AnimatedContent(
                            targetState = column.character,
                            transitionSpec = {
                                when (direction) {
                                    AmountDirection.UP -> (slideInVertically(tween(280)) { it } + fadeIn(tween(200))) togetherWith
                                        (slideOutVertically(tween(280)) { -it } + fadeOut(tween(200)))
                                    AmountDirection.DOWN -> (slideInVertically(tween(280)) { -it } + fadeIn(tween(200))) togetherWith
                                        (slideOutVertically(tween(280)) { it } + fadeOut(tween(200)))
                                    AmountDirection.NONE -> EnterTransition.None togetherWith ExitTransition.None
                                }
                            },
                            label = "amount character",
                        ) { character ->
                            Text(character.toString(), style = numericStyle, color = color, softWrap = false, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
