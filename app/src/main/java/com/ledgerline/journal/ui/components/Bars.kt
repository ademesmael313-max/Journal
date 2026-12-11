package com.ledgerline.journal.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ledgerline.journal.ui.navigation.Routes
import com.ledgerline.journal.ui.theme.GlassEdge
import com.ledgerline.journal.ui.theme.GlassEdgeSoft
import com.ledgerline.journal.ui.theme.LocalMotionEnabled
import com.ledgerline.journal.ui.theme.Motion
import com.ledgerline.journal.ui.theme.Signal
import com.ledgerline.journal.ui.theme.SignalSweep
import com.ledgerline.journal.ui.theme.TextMuted
import com.ledgerline.journal.ui.theme.TextSecondary
import com.ledgerline.journal.ui.theme.White
import com.ledgerline.journal.ui.theme.pressFeedback
import kotlin.math.roundToInt

private data class BottomItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val bottomItems = listOf(
    BottomItem(Routes.HOME, "Home", Icons.Rounded.Home),
    BottomItem(Routes.JOURNAL, "Journal", Icons.Rounded.MenuBook),
    BottomItem(Routes.CALENDAR, "Calendar", Icons.Rounded.CalendarMonth),
    BottomItem(Routes.ANALYTICS, "Insights", Icons.Rounded.QueryStats),
    BottomItem(Routes.SETTINGS, "You", Icons.Rounded.Settings),
)

/**
 * Floating pill navigation. The active tab gets a violet gradient slab, a lifted icon and a
 * white label; everything else fades back to muted grey.
 */
@Composable
fun LedgerBottomBar(
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val barShape = RoundedCornerShape(28.dp)
    val motion = LocalMotionEnabled.current
    val density = LocalDensity.current
    val index = bottomItems.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    var rowWidth by remember { mutableIntStateOf(0) }
    var rowHeight by remember { mutableIntStateOf(0) }
    val itemWidth = if (bottomItems.isEmpty()) 0f else rowWidth.toFloat() / bottomItems.size
    val targetX = itemWidth * index
    val indicatorX by animateFloatAsState(
        targetValue = targetX,
        animationSpec = if (motion) Motion.Press else tween(0),
        label = "navIndicator",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(barShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f))
            .border(
                1.dp,
                Brush.linearGradient(listOf(GlassEdge, GlassEdgeSoft)),
                barShape,
            )
            .padding(6.dp),
    ) {
        if (itemWidth > 0f && rowHeight > 0) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(indicatorX.roundToInt(), 0) }
                    .width(with(density) { itemWidth.toDp() })
                    .height(with(density) { rowHeight.toDp() })
                    .clip(RoundedCornerShape(22.dp))
                    .background(SignalSweep),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged {
                    rowWidth = it.width
                    rowHeight = it.height
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            bottomItems.forEach { item ->
                val selected = currentRoute == item.route
                val interaction = remember { MutableInteractionSource() }
                val tint by animateColorAsState(
                    targetValue = if (selected) White else TextMuted,
                    animationSpec = tween(220),
                    label = "navTint",
                )
                val lift by animateFloatAsState(
                    targetValue = if (selected) 1f else 0f,
                    animationSpec = tween(260),
                    label = "navLift",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .hoverable(interaction)
                        .pressFeedback(interaction, pressScale = 0.92f, hoverScale = 1.02f)
                        .clickable(
                            interactionSource = interaction,
                            indication = LocalIndication.current,
                        ) { onSelect(item.route) }
                        .padding(vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        item.icon,
                        contentDescription = item.label,
                        tint = tint,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer {
                                scaleX = 1f + 0.08f * lift
                                scaleY = 1f + 0.08f * lift
                            },
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Primary action: a violet gradient pill with a coloured glow underneath. */
@Composable
fun NewTradeFab(onClick: () -> Unit, modifier: Modifier = Modifier, label: String = "New trade") {
    val shape = RoundedCornerShape(20.dp)
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .shadow(16.dp, shape, ambientColor = Signal, spotColor = Signal)
            .clip(shape)
            .background(SignalSweep)
            .border(1.dp, White.copy(alpha = 0.18f), shape)
            .hoverable(interaction)
            .pressFeedback(interaction, pressScale = 0.94f, hoverScale = 1.03f)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, tint = White, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, color = White, maxLines = 1)
    }
}

/** Screen header. Insets are handled by the root Scaffold, so no window-inset padding here. */
@Composable
fun LedgerTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            val backInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = onBack,
                interactionSource = backInteraction,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .hoverable(backInteraction)
                    .pressFeedback(backInteraction, pressScale = 0.9f),
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
            }
        }
        if (actions != null) {
            Spacer(Modifier.width(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                actions()
            }
        }
    }
}
