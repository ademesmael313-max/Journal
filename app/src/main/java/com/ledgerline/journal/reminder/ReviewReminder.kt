package com.ledgerline.journal.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.ledgerline.journal.LedgerlineApp
import com.ledgerline.journal.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

object ReviewReminder {
    const val EXTRA_OPEN_CALENDAR = "com.ledgerline.journal.OPEN_REVIEW_CALENDAR"
    const val GUEST = "guest"
    private const val PREFS = "daily_review_reminder"
    private const val CHANNEL = "daily_review"
    private const val NOTIFICATION_ID = 2001
    private const val WINDOW = 10 * 60 * 1000L

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun enabled(context: Context) = prefs(context).getBoolean("enabled", false)
    fun hour(context: Context) = prefs(context).getInt("hour", 20).coerceIn(0, 23)
    fun minute(context: Context) = prefs(context).getInt("minute", 0).coerceIn(0, 59)
    fun owner(context: Context) = prefs(context).getString("owner", null)
    fun hasPermission(context: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun enable(context: Context, owner: String) {
        val storage = prefs(context)
        val edit = storage.edit().putBoolean("enabled", true).putString("owner", owner).putString("last_owner", owner)
        if (storage.getString("last_owner", null) != owner) edit.remove("last_notified")
        edit.apply()
        schedule(context)
    }
    fun setTime(context: Context, hour: Int, minute: Int) {
        prefs(context).edit().putInt("hour", hour).putInt("minute", minute).apply()
        if (enabled(context)) schedule(context)
    }
    fun disable(context: Context) {
        prefs(context).edit().putBoolean("enabled", false).remove("owner").apply()
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(alarmIntent(context))
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }
    fun disableIfSignedInOwner(context: Context) {
        if (enabled(context) && owner(context) != GUEST) disable(context)
    }
    private fun alarmIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 0, Intent(context, ReviewAlarmReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    fun schedule(context: Context) {
        if (!enabled(context)) return
        val next = nextReviewReminder(Instant.now(), ZoneId.systemDefault(), LocalTime.of(hour(context), minute(context)))
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).setWindow(AlarmManager.RTC_WAKEUP, next.toEpochMilli(), WINDOW, alarmIntent(context))
    }
    internal fun alreadyNotified(context: Context, date: String) = prefs(context).getString("last_notified", null) == date
    internal fun markNotified(context: Context, date: String) { prefs(context).edit().putString("last_notified", date).apply() }

    @Synchronized
    internal fun notify(context: Context) {
        if (!enabled(context) || !hasPermission(context) || alreadyNotified(context, LocalDate.now().toString())) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel(CHANNEL, "Daily review reminders", NotificationManager.IMPORTANCE_DEFAULT))
        val intent = Intent(context, MainActivity::class.java).putExtra(EXTRA_OPEN_CALENDAR, true)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val tap = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_agenda)
            .setContentTitle("Daily review")
            .setContentText("Take a moment to write your trading review.")
            .setContentIntent(tap).setAutoCancel(true).setOnlyAlertOnce(true).build()
        try { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification) }
        catch (_: SecurityException) { return }
        markNotified(context, LocalDate.now().toString())
    }
}

class ReviewAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!ReviewReminder.enabled(context)) return
        val app = context.applicationContext as LedgerlineApp
        val owner = ReviewReminder.owner(context) ?: return
        val currentOwner = if (!app.container.isReady) ReviewReminder.GUEST else app.container.authRepository?.currentUser()?.uid?.let { "uid:$it" }
        if (owner != currentOwner) { ReviewReminder.disable(context); return }
        ReviewReminder.schedule(context)
        if (!ReviewReminder.hasPermission(context)) return
        val today = LocalDate.now().toString() // Review maps use LocalDate.toString(): yyyy-MM-dd.
        if (ReviewReminder.alreadyNotified(context, today)) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val reviewed = withTimeoutOrNull(3_000) {
                    if (owner == ReviewReminder.GUEST) {
                        val profile = app.container.localProfile.observeProfile().first()
                        profile != null && (today in profile.dailyWentWell || today in profile.dailyImprove)
                    } else {
                        val uid = owner.removePrefix("uid:")
                        val snapshot = FirebaseFirestore.getInstance().collection("users").document(uid).collection("profile").document("main").get(Source.CACHE).await()
                        val a = snapshot.get("dailyWentWell") as? Map<*, *>
                        val b = snapshot.get("dailyImprove") as? Map<*, *>
                        a?.containsKey(today) == true || b?.containsKey(today) == true
                    }
                } ?: false
                if (!reviewed && ReviewReminder.enabled(context) && ReviewReminder.owner(context) == owner) ReviewReminder.notify(context)
            } catch (_: Exception) {
                // A missing local profile/cache is unknown, not proof of a saved review.
                if (ReviewReminder.enabled(context) && ReviewReminder.owner(context) == owner) ReviewReminder.notify(context)
            } finally { pending.finish() }
        }
    }
}

class ReviewRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED)) {
            ReviewReminder.schedule(context)
        }
    }
}
