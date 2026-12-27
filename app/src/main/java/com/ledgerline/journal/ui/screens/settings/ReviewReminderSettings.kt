package com.ledgerline.journal.ui.screens.settings

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ledgerline.journal.LedgerlineApp
import com.ledgerline.journal.reminder.ReviewReminder
import com.ledgerline.journal.ui.components.SecondaryButton
import com.ledgerline.journal.ui.components.SwitchRow
import com.ledgerline.journal.ui.theme.TextSecondary
import java.util.Calendar

@Composable
fun ReviewReminderSettings(guest: Boolean) {
    val context = LocalContext.current
    val app = context.applicationContext as LedgerlineApp
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var enabled by remember { mutableStateOf(ReviewReminder.enabled(context)) }
    var hour by remember { mutableIntStateOf(ReviewReminder.hour(context)) }
    var minute by remember { mutableIntStateOf(ReviewReminder.minute(context)) }
    var showPermissionHelp by rememberSaveable { mutableStateOf(false) }

    fun enableIfPossible() {
        val owner = if (guest) ReviewReminder.GUEST else app.container.authRepository?.currentUser()?.uid?.let { "uid:$it" }
        if (owner != null && ReviewReminder.hasPermission(context)) {
            ReviewReminder.enable(context, owner)
            enabled = true
            showPermissionHelp = false
        } else {
            ReviewReminder.disable(context)
            enabled = false
            showPermissionHelp = true
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) enableIfPossible() else {
            ReviewReminder.disable(context)
            enabled = false
            showPermissionHelp = true
        }
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (ReviewReminder.enabled(context) && !ReviewReminder.hasPermission(context)) {
                    ReviewReminder.disable(context)
                    showPermissionHelp = true
                }
                enabled = ReviewReminder.enabled(context)
                hour = ReviewReminder.hour(context)
                minute = ReviewReminder.minute(context)
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val formatted = remember(hour, minute) {
        val calendar = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute) }
        DateFormat.getTimeFormat(context).format(calendar.time)
    }
    SwitchRow("Daily review reminder", enabled, { checked ->
        if (!checked) {
            ReviewReminder.disable(context)
            enabled = false
            showPermissionHelp = false
        } else if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else enableIfPossible()
    }, subtitle = "A private, inexact daily reminder on this device")
    SecondaryButton("Reminder time · $formatted", {
        TimePickerDialog(context, { _, selectedHour, selectedMinute ->
            hour = selectedHour
            minute = selectedMinute
            ReviewReminder.setTime(context, hour, minute)
        }, hour, minute, DateFormat.is24HourFormat(context)).show()
    })
    if (showPermissionHelp) {
        Text("Notifications are off or an account is unavailable. Enable notifications in Android settings, then turn the reminder on again.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        TextButton(onClick = {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            context.startActivity(intent)
        }) { Text("Open notification settings") }
    }
}
