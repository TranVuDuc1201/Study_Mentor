package com.example.study_mentor.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.util.concurrent.atomic.AtomicInteger

/** Local notifications used by study reminders and learning events. */
object StudyNotificationHelper {
    private const val CHANNEL_ID = "study_mentor_notifications"
    private const val CHANNEL_NAME = "Study Mentor Notifications"
    private const val TEST_ID = 1001
    private const val DAILY_ID = 1002
    private val eventId = AtomicInteger(2000)

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily study reminders, quiz results, and AI answer alerts"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun showTestNotification(context: Context): Boolean =
        post(context, "Study Mentor", "Your test notification is working!", TEST_ID)

    fun showDailyReminder(context: Context): Boolean =
        post(context, "Time to study!", "Keep your learning streak going today.", DAILY_ID)

    fun showEventNotification(context: Context, title: String, message: String): Boolean =
        post(context, title, message, eventId.incrementAndGet())

    private fun post(context: Context, title: String, message: String, id: Int): Boolean {
        if (!hasNotificationPermission(context)) return false
        return runCatching {
            createNotificationChannel(context)
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(context, CHANNEL_ID)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(context)
            }
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            if (launch != null) {
                val pending = PendingIntent.getActivity(
                    context, 0, launch,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.setContentIntent(pending)
            }
            manager.notify(
                id,
                builder.setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle(title)
                    .setContentText(message)
                    .setStyle(Notification.BigTextStyle().bigText(message))
                    .setAutoCancel(true)
                    .build()
            )
            true
        }.getOrDefault(false)
    }
}
