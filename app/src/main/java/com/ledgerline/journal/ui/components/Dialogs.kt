package com.ledgerline.journal.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledgerline.journal.ui.theme.Loss
import com.ledgerline.journal.ui.theme.OutlineStrong
import com.ledgerline.journal.ui.theme.SignalSoft
import com.ledgerline.journal.ui.theme.TextMuted
import com.ledgerline.journal.ui.theme.TextSecondary
import com.ledgerline.journal.ui.theme.White
import com.ledgerline.journal.util.Format
import com.ledgerline.journal.util.TimeUtils
import java.time.LocalDate
import java.time.LocalTime

/**
 * Tappable field that opens a date picker followed by a time picker.
 * Material3 pickers work in UTC-midnight millis; [TimeUtils] converts to and from local time.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimeField(
    label: String,
    millis: Long?,
    onChange: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    allowClear: Boolean = false,
    isError: Boolean = false,
) {
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    var pickedDate by remember { mutableStateOf<LocalDate?>(null) }

    val anchor = millis ?: System.currentTimeMillis()
    val dateState = rememberDatePickerState(
        initialSelectedDateMillis = TimeUtils.localDateToPickerMillis(TimeUtils.localDate(anchor)),
    )
    val anchorTime = TimeUtils.localTime(anchor)
    val timeState = rememberTimePickerState(
        initialHour = anchorTime.hour,
        initialMinute = anchorTime.minute,
        is24Hour = true,
    )

    FieldButton(
        label = label,
        value = millis?.let { TimeUtils.formatDateTime(it) } ?: "Not set",
        icon = Icons.Rounded.Schedule,
        onClick = { showDate = true },
        modifier = modifier,
        isError = isError,
        trailing = if (allowClear && millis != null) {
            {
                Text(
                    text = "Clear",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onChange(null) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        } else {
            null
        },
    )

    if (showDate) {
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    val selected = dateState.selectedDateMillis
                    if (selected != null) {
                        pickedDate = TimeUtils.pickerMillisToLocalDate(selected)
                        showDate = false
                        showTime = true
                    } else {
                        showDate = false
                    }
                }) { Text("Next", color = SignalSoft) }
            },
            dismissButton = {
                TextButton(onClick = { showDate = false }) { Text("Cancel", color = TextSecondary) }
            },
        ) {
            DatePicker(state = dateState, title = {
                Text(
                    "Pick a day",
                    modifier = Modifier.padding(start = 24.dp, top = 16.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
            })
        }
    }

    if (showTime) {
        AlertDialog(
            onDismissRequest = { showTime = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            confirmButton = {
                TextButton(onClick = {
                    val date = pickedDate ?: TimeUtils.localDate(System.currentTimeMillis())
                    onChange(TimeUtils.millisOf(date, LocalTime.of(timeState.hour, timeState.minute)))
                    showTime = false
                }) { Text("Set time", color = SignalSoft) }
            },
            dismissButton = {
                TextButton(onClick = { showTime = false }) { Text("Cancel", color = TextSecondary) }
            },
            text = { TimePicker(state = timeState) },
        )
    }
}

/** Read-only field used for pickers and computed values. */
@Composable
fun FieldButton(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isError: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (isError) Loss else TextSecondary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                letterSpacing = 0.9.sp,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isError) Loss else MaterialTheme.colorScheme.onSurface,
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = null,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text, style = MaterialTheme.typography.bodyMedium, color = TextSecondary) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = if (destructive) Loss else SignalSoft)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        },
        shape = RoundedCornerShape(24.dp),
    )
}

/** One row of the bottom action sheet. */
data class SheetAction(
    val label: String,
    val icon: ImageVector,
    val destructive: Boolean = false,
    val onClick: () -> Unit,
)

/** Bottom sheet used for long-press menus and filter panels. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerSheet(
    onDismiss: () -> Unit,
    title: String?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 8.dp)
                .navigationBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(OutlineStrong),
            )
            Spacer(Modifier.height(16.dp))
            if (title != null) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (subtitle != null) {
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Spacer(Modifier.height(16.dp))
            content()
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun SheetActionRow(action: SheetAction) {
    val tint = if (action.destructive) Loss else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = action.onClick)
            .padding(horizontal = 12.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(action.icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(action.label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

/** Compact "computed value" readout used in the editor's live preview. */
@Composable
fun ComputedValue(label: String, value: String, modifier: Modifier = Modifier, color: Color = White) {
    Column(modifier = modifier, horizontalAlignment = Alignment.Start) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = TextMuted, letterSpacing = 0.9.sp)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = color, maxLines = 1, textAlign = TextAlign.Start)
    }
}

/** Small helper for sheet bodies that list money values. */
fun moneyOrDash(value: Double?, currency: String): String =
    if (value == null) "—" else Format.money(value, currency)
