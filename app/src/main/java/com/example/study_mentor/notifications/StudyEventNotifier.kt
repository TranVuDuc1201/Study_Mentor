package com.example.study_mentor.notifications

import android.content.Context

/** Optional notifications for real learning events. Disabled by default. */
object StudyEventNotifier {
    private const val PREFS = "study_mentor_reminders"
    private const val EVENTS_ENABLED = "learning_event_notifications_enabled"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(EVENTS_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(EVENTS_ENABLED, enabled).apply()
    }

    fun onQuizFinished(context: Context, quizTitle: String, score: Int, total: Int) {
        if (!isEnabled(context)) return
        val excellent = total > 0 && score.toFloat() / total >= 0.8f
        val heading = if (excellent) "Excellent quiz result!" else "Quiz completed"
        val shortTitle = quizTitle.take(55)
        StudyNotificationHelper.showEventNotification(
            context,
            heading,
            "You scored $score/$total in $shortTitle."
        )
    }

    fun onAiAnswerReady(context: Context) {
        if (!isEnabled(context)) return
        StudyNotificationHelper.showEventNotification(
            context,
            "AI answer ready",
            "Your Study Mentor answer is ready to review."
        )
    }
}
