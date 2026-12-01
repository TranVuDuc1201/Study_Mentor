package com.example.study_mentor.notifications

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Notification controls belong to Profile, not the Home screen. */
@Composable
fun StudyReminderCard() {
    val context = LocalContext.current
    var dailyEnabled by remember { mutableStateOf(StudyReminderScheduler.isEnabled(context)) }
    var eventsEnabled by remember { mutableStateOf(StudyEventNotifier.isEnabled(context)) }
    var status by remember { mutableStateOf("") }
    var pendingAction by remember { mutableStateOf("") }

    fun hasPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            when (pendingAction) {
                "daily" -> {
                    StudyReminderScheduler.enable(context)
                    dailyEnabled = true
                    status = "Daily reminder enabled (around 8:00 PM)."
                }
                "events" -> {
                    StudyEventNotifier.setEnabled(context, true)
                    eventsEnabled = true
                    status = "Learning activity alerts enabled."
                }
                "test" -> {
                    status = if (StudyNotificationHelper.showTestNotification(context))
                        "Test notification sent." else "Could not send test notification."
                }
            }
        } else {
            status = "Notification permission was not granted."
        }
        pendingAction = ""
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Notification settings", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Daily study reminder")
                    Text("Around 8:00 PM every day", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.width(10.dp))
                Switch(checked = dailyEnabled, onCheckedChange = { checked ->
                    if (!checked) {
                        StudyReminderScheduler.disable(context)
                        dailyEnabled = false
                        status = "Daily reminder disabled."
                    } else if (hasPermission()) {
                        StudyReminderScheduler.enable(context)
                        dailyEnabled = true
                        status = "Daily reminder enabled (around 8:00 PM)."
                    } else {
                        pendingAction = "daily"
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Learning activity alerts")
                    Text("Quiz results and AI answers", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.width(10.dp))
                Switch(checked = eventsEnabled, onCheckedChange = { checked ->
                    if (!checked) {
                        StudyEventNotifier.setEnabled(context, false)
                        eventsEnabled = false
                        status = "Learning activity alerts disabled."
                    } else if (hasPermission()) {
                        StudyEventNotifier.setEnabled(context, true)
                        eventsEnabled = true
                        status = "Learning activity alerts enabled."
                    } else {
                        pendingAction = "events"
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                })
            }
            // The debug test is hidden from release APKs.
            if (com.example.study_mentor.BuildConfig.DEBUG) {
                Button(
                    enabled = dailyEnabled,
                    onClick = {
                        status = if (StudyReminderScheduler.scheduleBackgroundTest(context)) {
                            "Background reminder scheduled. Close the app and check in about 2-5 minutes."
                        } else {
                            "Could not schedule. Enable daily reminders and allow notifications first."
                        }
                    }
                ) { Text("Test background reminder (~2 min)") }
            }

            Button(onClick = {
                if (hasPermission()) {
                    status = if (StudyNotificationHelper.showTestNotification(context))
                        "Test notification sent." else "Could not send test notification."
                } else {
                    pendingAction = "test"
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }) { Text("Send test notification") }
            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
