package com.ledgerline.journal.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledgerline.journal.ui.theme.Amber
import com.ledgerline.journal.ui.theme.Loss
import com.ledgerline.journal.ui.theme.OutlineStrong
import com.ledgerline.journal.ui.theme.Signal
import com.ledgerline.journal.ui.theme.SignalDeep
import com.ledgerline.journal.ui.theme.SignalSoft
import com.ledgerline.journal.ui.theme.TextMuted
import com.ledgerline.journal.ui.theme.TextSecondary
import com.ledgerline.journal.ui.theme.White

/* --------------------------------- buttons --------------------------------- */

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed && enabled && !loading) 0.96f else 1f,
        spring(dampingRatio = 0.75f, stiffness = 600f), label = "primary press")
    Button(
        onClick = onClick,
        interactionSource = interaction,
        enabled = enabled && !loading,
        modifier = modifier
            .scale(pressScale)
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = SignalDeep,
            contentColor = White,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            disabledContentColor = TextSecondary,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = White,
                trackColor = Color.Transparent,
            )
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium, maxLines = 2)
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed && enabled) 0.96f else 1f,
        spring(dampingRatio = 0.75f, stiffness = 600f), label = "secondary press")
    OutlinedButton(
        onClick = onClick,
        interactionSource = interaction,
        enabled = enabled,
        modifier = modifier
            .scale(pressScale)
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineStrong),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface, disabledContentColor = TextSecondary),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = TextSecondary)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium, maxLines = 2)
    }
}

@Composable
fun DangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = Loss,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            disabledContentColor = TextSecondary,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium, maxLines = 2)
    }
}

@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/* ------------------------------- text fields ------------------------------- */

@Composable
fun LedgerTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next,
    isError: Boolean = false,
    supportingText: String? = null,
    prefix: String? = null,
    suffix: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    leadingIcon: ImageVector? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = TextMuted) } },
        singleLine = singleLine,
        minLines = minLines,
        visualTransformation = visualTransformation,
        isError = isError,
        supportingText = supportingText?.let { { Text(it) } },
        prefix = prefix?.let { { Text(it, color = TextSecondary) } },
        suffix = suffix?.let { { Text(it, color = TextSecondary) } },
        leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null, tint = TextSecondary) } },
        keyboardOptions = KeyboardOptions(
            capitalization = capitalization,
            keyboardType = keyboardType,
            imeAction = imeAction,
        ),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Signal,
            unfocusedBorderColor = OutlineStrong,
            errorBorderColor = Loss,
            focusedLabelColor = Signal,
            cursorColor = Signal,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            errorTextColor = MaterialTheme.colorScheme.onSurface,
            focusedPlaceholderColor = TextMuted,
            unfocusedPlaceholderColor = TextMuted,
            focusedSupportingTextColor = TextSecondary,
            errorSupportingTextColor = Loss,
        ),
    )
}

/** Numeric variant — decimal keyboard, no autocorrect. */
@Composable
fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    isError: Boolean = false,
    supportingText: String? = null,
    prefix: String? = null,
    suffix: String? = null,
    imeAction: ImeAction = ImeAction.Next,
) {
    LedgerTextField(
        value = value,
        onValueChange = { raw -> onValueChange(raw.filter { it.isDigit() || it == '.' || it == '-' }) },
        label = label,
        modifier = modifier,
        placeholder = placeholder,
        keyboardType = KeyboardType.Decimal,
        isError = isError,
        supportingText = supportingText,
        prefix = prefix,
        suffix = suffix,
        imeAction = imeAction,
    )
}

/* --------------------------- segmented / selection --------------------------- */

/** Pill segmented control — used for direction, status and sort toggles. */
@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T?,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 54.dp,
) {
    if (options.isEmpty()) return
    val selectedIndex = options.indexOf(selected)
    val controlHeight = maxOf(height, 54.dp * LocalDensity.current.fontScale)
    val transition = updateTransition(targetState = selectedIndex.coerceAtLeast(0), label = "segmented pill")
    // Edges use different springs in each direction: the leading edge moves first.
    val start by transition.animateFloat(transitionSpec = {
        spring(dampingRatio = 1f, stiffness = if (targetState < initialState) 650f else 180f)
    }, label = "pill start") { it.toFloat() }
    val end by transition.animateFloat(transitionSpec = {
        spring(dampingRatio = 1f, stiffness = if (targetState > initialState) 650f else 180f)
    }, label = "pill end") { it.toFloat() + 1f }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(3.dp)
            .selectableGroup(),
    ) {
        val segmentWidth = maxWidth / options.size
        if (selectedIndex >= 0) {
            val left = start.coerceIn(0f, options.size.toFloat())
            val right = end.coerceIn(left, options.size.toFloat())
            Box(
                Modifier.offset(x = segmentWidth * left)
                    .width(segmentWidth * (right - left))
                    .height(controlHeight - 6.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Signal.copy(alpha = 0.22f))
                    .border(1.dp, Signal.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
                    .testTag("segmented-indicator"),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            options.forEach { option ->
                val isSelected = option == selected
                val textColor by animateColorAsState(if (isSelected) White else TextSecondary, label = "segment text")
                Box(
                    modifier = Modifier.weight(1f).height(controlHeight - 6.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(option) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label(option), style = MaterialTheme.typography.labelLarge, color = textColor, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
    }
}

@Composable
fun LedgerFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val chipScale by animateFloatAsState(if (selected) 1f else 0.97f, spring(dampingRatio = 0.7f, stiffness = 450f), label = "chip selection")
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
        leadingIcon = icon?.let {
            {
                Icon(
                    it,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = if (selected) White else TextSecondary,
                )
            }
        },
        shape = RoundedCornerShape(100.dp),
        modifier = modifier.scale(chipScale),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            labelColor = TextSecondary,
            iconColor = TextSecondary,
            selectedContainerColor = Signal.copy(alpha = 0.26f),
            selectedLabelColor = White,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = OutlineStrong,
            selectedBorderColor = Signal.copy(alpha = 0.6f),
        ),
    )
}

/** Field-looking picker backed by a dropdown menu. [selected] may be null ("not set"). */
@Composable
fun <T> OptionPicker(
    label: String,
    options: List<T>,
    selected: T?,
    display: (T) -> String,
    onSelect: (T?) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Not set",
    allowClear: Boolean = true,
    clearLabel: String = "Not set",
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var anchorWidth by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val arrowRotation by animateFloatAsState(if (expanded) 180f else 0f, spring(dampingRatio = 0.8f, stiffness = 400f), label = "picker arrow")

    // Keep the popup in the anchor's layout tree: Material's DropdownMenu computes its
    // position and animation transform origin from this Box, including screen-edge flipping.
    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { anchorWidth = it.width }
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, OutlineStrong, RoundedCornerShape(14.dp))
                .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" }
                .clickable(role = Role.Button) { expanded = !expanded }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = TextMuted, letterSpacing = 0.9.sp)
                Spacer(Modifier.height(3.dp))
                Text(
                    text = selected?.let(display) ?: placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected == null) TextMuted else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, modifier = Modifier.rotate(arrowRotation), tint = TextSecondary)
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .then(if (anchorWidth > 0) Modifier.width(with(density) { anchorWidth.toDp() }) else Modifier)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            if (allowClear) {
                DropdownMenuItem(
                    text = { Text(clearLabel, color = TextSecondary) },
                    onClick = {
                        onSelect(null)
                        expanded = false
                    },
                )
            }
            options.forEach { option ->
                val isSelected = option == selected
                DropdownMenuItem(
                    text = { Text(display(option), color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                    trailingIcon = if (isSelected) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

/* --------------------------------- rating --------------------------------- */

@Composable
fun StarRating(value: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        (1..5).forEach { star ->
            val filled = star <= value
            IconButton(onClick = { onChange(star) }, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Rate $star of 5",
                    tint = if (filled) Amber else TextMuted,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/* --------------------------------- toggles --------------------------------- */

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
        Spacer(Modifier.width(12.dp))
        LiquidSwitchIndicator(checked = checked)
    }
}

/** Decorative indicator; interaction and switch semantics belong to the enclosing row. */
@Composable
private fun LiquidSwitchIndicator(checked: Boolean) {
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "liquid switch position",
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) Signal else MaterialTheme.colorScheme.surfaceContainerHighest,
        animationSpec = tween(400), label = "liquid switch track",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) White else TextSecondary,
        animationSpec = tween(400), label = "liquid switch thumb",
    )
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(Modifier.size(width = 52.dp, height = 32.dp)) {
        val radius = size.height / 2f
        drawRoundRect(trackColor, cornerRadius = CornerRadius(radius))
        drawRoundRect(OutlineStrong.copy(alpha = if (checked) 0.3f else 1f),
            cornerRadius = CornerRadius(radius), style = Stroke(width = 1.dp.toPx()))

        // Stretch most at mid-travel and settle circular at both ends, including reversals.
        val stretch = kotlin.math.sin(progress * Math.PI).toFloat().coerceAtLeast(0f)
        val xProgress = if (rtl) 1f - progress else progress
        val centerX = radius + (size.width - size.height) * xProgress
        val thumbRadius = 11.dp.toPx()
        val halfWidth = thumbRadius + 3.dp.toPx() * stretch
        val halfHeight = thumbRadius - 1.5.dp.toPx() * stretch
        drawOval(
            brush = Brush.verticalGradient(listOf(White.copy(alpha = 0.8f), thumbColor)),
            topLeft = Offset(centerX - halfWidth, radius - halfHeight),
            size = Size(halfWidth * 2f, halfHeight * 2f),
        )
    }
}

/** Yes / no toggle rendered as two chips — reads better than a switch for "did I follow my plan?". */
@Composable
fun BinaryChoice(
    title: String,
    subtitle: String?,
    value: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    trueLabel: String = "Yes",
    falseLabel: String = "No",
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LedgerFilterChip(selected = value, label = trueLabel, onClick = { onChange(true) }, icon = Icons.Rounded.Check)
            LedgerFilterChip(selected = !value, label = falseLabel, onClick = { onChange(false) }, icon = Icons.Rounded.Close)
        }
    }
}

/* -------------------------------- tag editor -------------------------------- */

/** Tags as removable pills, laid out two per row (avoids experimental flow layouts). */
@Composable
fun TagEditor(
    tags: List<String>,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Add a tag",
) {
    var draft by rememberSaveable { mutableStateOf("") }

    Column(modifier = modifier.fillMaxWidth()) {
        tags.chunked(2).forEach { rowTags ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowTags.forEach { tag ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(100.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .heightIn(min = 48.dp)
                            .clickable { onRemove(tag) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(Icons.Rounded.Close, contentDescription = "Remove $tag", tint = TextMuted, modifier = Modifier.size(13.dp))
                    }
                }
                if (rowTags.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            LedgerTextField(
                value = draft,
                onValueChange = { draft = it },
                label = placeholder,
                modifier = Modifier.weight(1f),
                capitalization = KeyboardCapitalization.None,
                imeAction = ImeAction.Done,
            )
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = {
                    onAdd(draft)
                    draft = ""
                },
                enabled = draft.isNotBlank(),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add tag", tint = SignalSoft)
            }
        }
    }
}
