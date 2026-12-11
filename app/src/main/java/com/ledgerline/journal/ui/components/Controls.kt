package com.ledgerline.journal.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledgerline.journal.ui.theme.Amber
import com.ledgerline.journal.ui.theme.LocalMotionEnabled
import com.ledgerline.journal.ui.theme.Loss
import com.ledgerline.journal.ui.theme.Motion
import com.ledgerline.journal.ui.theme.OutlineStrong
import com.ledgerline.journal.ui.theme.Signal
import com.ledgerline.journal.ui.theme.TextMuted
import com.ledgerline.journal.ui.theme.TextSecondary
import com.ledgerline.journal.ui.theme.White
import com.ledgerline.journal.ui.theme.pressFeedback
import com.ledgerline.journal.ui.theme.shakeOnError
import kotlin.math.roundToInt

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
    val active = enabled && !loading
    Button(
        onClick = onClick,
        enabled = active,
        interactionSource = interaction,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .hoverable(interaction)
            .pressFeedback(interaction, enabled = active, pressScale = 0.96f),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Signal,
            contentColor = White,
            disabledContainerColor = Signal.copy(alpha = 0.35f),
            disabledContentColor = White.copy(alpha = 0.75f),
        ),
        contentPadding = PaddingValues(horizontal = 20.dp),
    ) {
        if (loading) {
            PulsingDots(White, dotSize = 6.dp)
            Spacer(Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium, maxLines = 1)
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
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .hoverable(interaction)
            .pressFeedback(interaction, enabled = enabled, pressScale = 0.96f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, OutlineStrong),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        contentPadding = PaddingValues(horizontal = 20.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = TextSecondary)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium, maxLines = 1)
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
    val interaction = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .hoverable(interaction)
            .pressFeedback(interaction, enabled = enabled, pressScale = 0.96f),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Loss.copy(alpha = 0.14f),
            contentColor = Loss,
            disabledContainerColor = Loss.copy(alpha = 0.08f),
            disabledContentColor = Loss.copy(alpha = 0.5f),
        ),
        contentPadding = PaddingValues(horizontal = 20.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium, maxLines = 1)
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
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .shakeOnError(if (isError) supportingText else null),
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = TextMuted) } },
        singleLine = singleLine,
        minLines = minLines,
        isError = isError,
        supportingText = supportingText?.let { message ->
            {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(tween(200)) + slideInVertically(tween(220, easing = Motion.Standard)) { -it / 2 },
                    exit = fadeOut(tween(120)),
                ) {
                    Text(message)
                }
            }
        },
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
    height: Dp = 44.dp,
) {
    val motion = LocalMotionEnabled.current
    val index = options.indexOf(selected).coerceAtLeast(0)
    var rowWidth by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val itemWidth = if (options.isEmpty()) 0f else rowWidth.toFloat() / options.size
    val targetX = itemWidth * index
    val indicatorX by animateFloatAsState(
        targetValue = targetX,
        animationSpec = if (motion) Motion.Press else tween(0),
        label = "segmentIndicator",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(3.dp),
    ) {
        if (itemWidth > 0f && options.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(indicatorX.roundToInt(), 0) }
                    .width(with(density) { itemWidth.toDp() })
                    .height(height - 6.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Signal.copy(alpha = 0.22f))
                    .border(1.dp, Signal.copy(alpha = 0.55f), RoundedCornerShape(11.dp)),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { rowWidth = it.width },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) White else TextSecondary,
                    animationSpec = tween(Motion.Short),
                    label = "segmentText",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(height - 6.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable { onSelect(option) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.labelLarge,
                        color = textColor,
                        maxLines = 1,
                    )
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
        modifier = modifier,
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
    val interaction = remember { MutableInteractionSource() }
    val borderColor by animateColorAsState(
        targetValue = if (expanded) Signal.copy(alpha = 0.7f) else OutlineStrong,
        animationSpec = tween(300, easing = Motion.Standard),
        label = "pickerBorder",
    )

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                .hoverable(interaction)
                .pressFeedback(interaction, pressScale = 0.98f)
                .clickable(interactionSource = interaction, indication = null) { expanded = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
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
            Icon(Icons.Rounded.ExpandMore, contentDescription = "Choose $label", tint = TextSecondary)
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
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
            IconButton(onClick = { onChange(star) }, modifier = Modifier.size(38.dp)) {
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
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .hoverable(interaction)
            .pressFeedback(interaction, pressScale = 0.985f)
            .clickable(interactionSource = interaction, indication = null) { onChange(!checked) }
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
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = White,
                checkedTrackColor = Signal,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                uncheckedBorderColor = OutlineStrong,
            ),
        )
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
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rowTags.forEach { tag ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(100.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .clickable { onRemove(tag) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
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
                Icon(Icons.Rounded.Add, contentDescription = "Add tag", tint = Signal)
            }
        }
    }
}
