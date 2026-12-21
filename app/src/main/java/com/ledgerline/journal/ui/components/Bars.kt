package com.ledgerline.journal.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ledgerline.journal.ui.navigation.Routes
import com.ledgerline.journal.ui.theme.Signal
import com.ledgerline.journal.ui.theme.TextMuted
import com.ledgerline.journal.ui.theme.TextSecondary
import com.ledgerline.journal.ui.theme.White

private data class BottomItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val bottomItems = listOf(
    BottomItem(Routes.HOME, "Home", Icons.Rounded.Home),
    BottomItem(Routes.JOURNAL, "Journal", Icons.Rounded.MenuBook),
    BottomItem(Routes.ANALYTICS, "Insights", Icons.Rounded.QueryStats),
    BottomItem(Routes.SETTINGS, "You", Icons.Rounded.Settings),
)

/** Floating navigation with a shared, elastic active indicator. */
@Composable
fun LedgerBottomBar(
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedIndex = bottomItems.indexOfFirst { it.route == currentRoute }
    val transition = updateTransition(selectedIndex.coerceAtLeast(0), label = "navigation pill")
    // Different edge stiffnesses make the leading edge arrive before the trailing edge.
    val leadingStart by transition.animateFloat(transitionSpec = {
        spring(dampingRatio = 0.95f, stiffness = if (targetState < initialState) 500f else 220f)
    }, label = "navigation pill start") { it.toFloat() }
    val leadingEnd by transition.animateFloat(transitionSpec = {
        spring(dampingRatio = 0.95f, stiffness = if (targetState > initialState) 500f else 220f)
    }, label = "navigation pill end") { it.toFloat() + 1f }

    var rowHeight by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), RoundedCornerShape(26.dp))
            .padding(6.dp)
            .selectableGroup(),
    ) {
        val itemWidth = maxWidth / bottomItems.size
        if (selectedIndex >= 0) {
            // Cap stretching across long jumps, so the highlight stays a compact bubble.
            val center = ((leadingStart + leadingEnd) / 2f).coerceIn(0.5f, bottomItems.size - 0.5f)
            val width = (leadingEnd - leadingStart).coerceIn(1f, 1.4f)
                .coerceAtMost(2f * minOf(center, bottomItems.size - center))
            Box(
                Modifier.offset(x = itemWidth * (center - width / 2f))
                    .width(itemWidth * width)
                    .height(with(density) { rowHeight.toDp() })
                    .clip(RoundedCornerShape(20.dp))
                    .background(Signal.copy(alpha = 0.24f))
                    .testTag("bottom-nav-indicator"),
            )
        }
        Row(modifier = Modifier.onSizeChanged { rowHeight = it.height }, verticalAlignment = Alignment.CenterVertically) {
            bottomItems.forEach { item ->
                val selected = currentRoute == item.route
                val tint by animateColorAsState(
                    targetValue = if (selected) White else TextMuted,
                    label = "navTint",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 55.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(item.route) })
                        .padding(vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(item.label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun NewTradeFab(onClick: () -> Unit, modifier: Modifier = Modifier, label: String = "New trade") {
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        containerColor = Signal,
        contentColor = White,
        shape = RoundedCornerShape(18.dp),
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.titleMedium)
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
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(6.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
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
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp)) {
                actions()
            }
        }
    }
}
