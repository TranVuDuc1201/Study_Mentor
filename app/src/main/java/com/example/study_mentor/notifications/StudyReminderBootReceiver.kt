package com.example.study_mentor.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Reschedule an opted-in daily reminder after reboot / app update. */
class StudyReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (
            intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            StudyReminderScheduler.schedule(context)
        }
    }
}
