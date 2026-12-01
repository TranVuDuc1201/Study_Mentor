package com.example.study_mentor.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

/**
 * Local study reminder that is delivered by Android, not by a running Activity.
 * The next day is scheduled again by StudyReminderReceiver.
 * Android can delay inexact alarms due to battery optimizations.
 */
object StudyReminderScheduler {
    private const val PREFS = "study_mentor_reminders"
    private const val ENABLED = "daily_reminder_enabled"
    private const val DAILY_REQUEST_CODE = 24001
    private const val TEST_REQUEST_CODE = 24002

    const val ACTION_DAILY = "com.example.study_mentor.notifications.ACTION_DAILY"
    const val ACTION_BACKGROUND_TEST = "com.example.study_mentor.notifications.ACTION_BACKGROUND_TEST"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(ENABLED, false)

    fun enable(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(ENABLED, true).apply()
        schedule(context)
    }

    fun disable(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(ENABLED, false).apply()
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        manager.cancel(legacyPendingIntent(context))
        manager.cancel(dailyPendingIntent(context))
        manager.cancel(backgroundTestPendingIntent(context))
    }

    /**
     * Set the next daily reminder at ~20:00 local device time.
     * Does not need the special exact-alarm permission on Android 12+.
     * Migrates/cancels an older repeating PendingIntent, if present.
     */
    fun schedule(context: Context) {
        if (!isEnabled(context)) return
        StudyNotificationHelper.createNotificationChannel(context)

        val nextTime = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis

        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        manager.cancel(legacyPendingIntent(context))
        val pending = dailyPendingIntent(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTime, pending)
        } else {
            manager.set(AlarmManager.RTC_WAKEUP, nextTime, pending)
        }
    }

    /** DEBUG ONLY: prove delivery after removing the app from recent apps. */
    fun scheduleBackgroundTest(context: Context): Boolean {
        if (!isEnabled(context) || !StudyNotificationHelper.hasNotificationPermission(context)) {
            return false
        }
        return runCatching {
            val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pending = backgroundTestPendingIntent(context)
            val testAt = System.currentTimeMillis() + 2 * 60 * 1000L
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, testAt, pending)
            } else {
                manager.set(AlarmManager.RTC_WAKEUP, testAt, pending)
            }
            true
        }.getOrDefault(false)
    }

    private fun dailyPendingIntent(context: Context): PendingIntent =
        reminderPendingIntent(context, ACTION_DAILY, DAILY_REQUEST_CODE)

    private fun backgroundTestPendingIntent(context: Context): PendingIntent =
        reminderPendingIntent(context, ACTION_BACKGROUND_TEST, TEST_REQUEST_CODE)

    /** Exactly matches the old schedule's identity so no duplicate old alarm remains. */
    private fun legacyPendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            DAILY_REQUEST_CODE,
            Intent(context, StudyReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun reminderPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, StudyReminderReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}
