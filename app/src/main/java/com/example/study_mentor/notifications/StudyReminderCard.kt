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

/** Lightweight opt-in control on existing Home screen; no new navigation screen. */
@Composable
fun StudyReminderCard() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(StudyReminderScheduler.isEnabled(context)) }
    var status by remember { mutableStateOf("") }
    var requestedAction by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            when (requestedAction) {
                "enable" -> {
                    StudyReminderScheduler.enable(context)
                    enabled = true
                    status = "Đã bật nhắc học hằng ngày (khoảng 20:00)."
                }
                "test" -> {
                    val ok = StudyNotificationHelper.showTestNotification(context)
                    status = if (ok) "Đã gửi thông báo thử." else "Không thể gửi thông báo."
                }
            }
        } else {
            status = "Chưa được cấp quyền thông báo."
        }
        requestedAction = ""
    }

    fun hasPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Nhắc học mỗi ngày", style = MaterialTheme.typography.titleMedium)
                    Text("Khoảng 20:00 • Chỉ bật khi bạn muốn", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.width(10.dp))
                Switch(
                    checked = enabled,
                    onCheckedChange = { checked ->
                        if (!checked) {
                            StudyReminderScheduler.disable(context)
                            enabled = false
                            status = "Đã tắt nhắc học."
                        } else if (hasPermission()) {
                            StudyReminderScheduler.enable(context)
                            enabled = true
                            status = "Đã bật nhắc học hằng ngày (khoảng 20:00)."
                        } else {
                            requestedAction = "enable"
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            }
            Button(onClick = {
                if (hasPermission()) {
                    val ok = StudyNotificationHelper.showTestNotification(context)
                    status = if (ok) "Đã gửi thông báo thử." else "Không thể gửi thông báo."
                } else {
                    requestedAction = "test"
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }) {
                Text("Gửi thử thông báo ngay")
            }
            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
