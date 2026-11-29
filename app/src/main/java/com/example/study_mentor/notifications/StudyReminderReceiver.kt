package com.example.study_mentor.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Triggered by the daily alarm, even when the activity is not open. */
class StudyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (StudyReminderScheduler.isEnabled(context)) {
            StudyNotificationHelper.showTestNotification(context)
        }
    }
}
