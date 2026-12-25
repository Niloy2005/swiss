package app.swiss.core.designsystem.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.notify.ReminderMode
import app.swiss.core.notify.ReminderPermissions

@Composable
fun ReminderModePicker(
    selected: ReminderMode,
    onSelect: (ReminderMode) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Reminder",
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = SwissTheme.colors

    var permStatus by remember { mutableStateOf(ReminderPermissions.check(context)) }
    var showAlarmPermDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permStatus = ReminderPermissions.check(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        permStatus = ReminderPermissions.check(context)
        if (selected == ReminderMode.ALARM &&
            (!permStatus.exactAlarmsGranted || !permStatus.fullScreenIntentGranted)
        ) {
            showAlarmPermDialog = true
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label.uppercase(),
            style = SwissTheme.typography.label,
            color = colors.inkMuted,
        )
        Spacer(Modifier.height(8.dp))
        SegmentedToggle(
            options = ReminderMode.entries,
            selected = selected,
            labelOf = { it.label },
            onSelect = { mode ->
                onSelect(mode)
                permStatus = ReminderPermissions.check(context)
                when (mode) {
                    ReminderMode.NOTIFICATION -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permStatus.notificationsGranted) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }

                    ReminderMode.ALARM -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permStatus.notificationsGranted) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else if (!permStatus.exactAlarmsGranted || !permStatus.fullScreenIntentGranted) {
                            showAlarmPermDialog = true
                        }
                    }

                    ReminderMode.NONE -> Unit
                }
            },
        )
    }

    if (showAlarmPermDialog) {
        val missingExact = !permStatus.exactAlarmsGranted
        val missingFullScreen = !permStatus.fullScreenIntentGranted
        val message = when {
            missingExact && missingFullScreen ->
                "Allow Swiss to schedule exact alarms and show full-screen alarms so urgent reminders ring on time."
            missingExact ->
                "Allow Swiss to schedule exact alarms so reminders ring on time even when your phone is asleep."
            else ->
                "Allow full-screen alarms so Swiss can ring on your lock screen with Dismiss and Snooze."
        }
        AlertDialog(
            onDismissRequest = { showAlarmPermDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.ink,
            textContentColor = colors.inkMuted,
            title = { Text("Allow alarm permission", style = SwissTheme.typography.headline) },
            text = { Text(message, style = SwissTheme.typography.body) },
            confirmButton = {
                InkButton(
                    text = "Allow",
                    onClick = {
                        showAlarmPermDialog = false
                        val intent = if (missingExact) {
                            ReminderPermissions.exactAlarmSettingsIntent(context)
                        } else {
                            ReminderPermissions.fullScreenIntentSettingsIntent(context)
                        }
                        context.startActivity(intent)
                    },
                    style = InkButtonStyle.FILLED,
                )
            },
            dismissButton = {
                InkButton(
                    text = "Not now",
                    onClick = { showAlarmPermDialog = false },
                    style = InkButtonStyle.TEXT,
                )
            },
        )
    }
}
