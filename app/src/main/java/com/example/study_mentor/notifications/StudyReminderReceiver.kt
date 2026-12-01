package com.example.study_mentor.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Broadcast can be delivered even after the Activity/process has been closed. */
class StudyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!StudyReminderScheduler.isEnabled(context)) return

        if (intent.action == StudyReminderScheduler.ACTION_BACKGROUND_TEST) {
            StudyNotificationHelper.showEventNotification(
                context,
                "Background reminder test",
                "Study Mentor can remind you even when the app is closed."
            )
            return
        }

        // Daily notification (including any pending alarm created by an older version).
        try {
            StudyNotificationHelper.showDailyReminder(context)
        } finally {
            // The next day's alarm is scheduled here, even if the Activity isn't open.
            StudyReminderScheduler.schedule(context)
        }
    }
}
