package app.swiss.core.notify

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import app.swiss.MainActivity
import app.swiss.R
import app.swiss.SwissApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val key = ReminderKey.decode(intent.getStringExtra(EXTRA_KEY)) ?: return
        val mode = ReminderMode.fromCode(intent.getStringExtra(EXTRA_MODE))
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Swiss Reminder" }
        val text = intent.getStringExtra(EXTRA_TEXT).orEmpty()
        val missed = intent.getBooleanExtra(EXTRA_MISSED, false)

        val app = context.applicationContext as? SwissApp ?: return
        val container = app.container
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        when (intent.action) {
            ACTION_FIRE -> {
                ReminderChannels.createAll(context)
                val settings = container.settings.readSnapshot()
                if (mode == ReminderMode.ALARM && !missed) {
                    AlarmRinger.start(context)
                    if (ReminderPermissions.hasNotificationPermission(context)) {
                        postAlarmNotification(context, nm, key, title, text)
                    }
                    runCatching {
                        context.startActivity(AlarmActivity.createIntent(context, key, title, text))
                    }
                    scheduleAutoSilence(context, key, title, text, container.clock.millis())
                } else {
                    if (!ReminderPermissions.hasNotificationPermission(context)) return
                    postStandardNotification(
                        context = context,
                        nm = nm,
                        key = key,
                        title = title,
                        text = text,
                        sticky = settings.stickyReminders && !missed,
                    )
                }
            }

            ACTION_AUTO_SILENCE -> {
                AlarmRinger.stop()
                nm.cancel(key.notificationId())
                if (ReminderPermissions.hasNotificationPermission(context)) {
                    postSilentMissedNotification(context, nm, key, title, text)
                }
                dispatchToHandler(container, key, ReminderAction.MISSED, null)
            }

            ACTION_DISMISS -> {
                AlarmRinger.stop()
                nm.cancel(key.notificationId())
                container.reminderScheduler.cancel(key)
                dispatchToHandler(container, key, ReminderAction.DISMISS, null)
            }

            ACTION_DONE -> {
                AlarmRinger.stop()
                nm.cancel(key.notificationId())
                container.reminderScheduler.cancel(key)
                dispatchToHandler(container, key, ReminderAction.DONE, null)
            }

            ACTION_MARK_PAID -> {
                AlarmRinger.stop()
                nm.cancel(key.notificationId())
                container.reminderScheduler.cancel(key)
                dispatchToHandler(container, key, ReminderAction.MARK_PAID, null)
            }

            ACTION_SNOOZE -> {
                AlarmRinger.stop()
                nm.cancel(key.notificationId())
                container.reminderScheduler.cancel(key)
                val settings = container.settings.readSnapshot()
                val nextMillis = ReminderSnoozeMath.nextSnoozeMillis(
                    nowMillis = container.clock.millis(),
                    source = key.source,
                    defaultSnoozeMinutes = settings.snoozeMinutes,
                )
                container.reminderScheduler.schedule(
                    key = key,
                    at = Instant.ofEpochMilli(nextMillis),
                    mode = mode,
                    title = title,
                    text = text,
                )
                dispatchToHandler(container, key, ReminderAction.SNOOZE, nextMillis)
            }
        }
    }

    private fun dispatchToHandler(
        container: app.swiss.AppContainer,
        key: ReminderKey,
        action: ReminderAction,
        snoozedUntilMillis: Long?,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                container.reminderHandlers
                    .firstOrNull { it.source == key.source }
                    ?.onAction(key.id, action, snoozedUntilMillis)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postStandardNotification(
        context: Context,
        nm: NotificationManager,
        key: ReminderKey,
        title: String,
        text: String,
        sticky: Boolean,
    ) {
        val channelId = if (key.source == ReminderSource.FOCUS) {
            ReminderChannels.FOCUS
        } else {
            ReminderChannels.REMINDERS
        }

        val openAppPi = PendingIntent.getActivity(
            context,
            key.requestCode(),
            Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_swiss)
            .setColor(INK_COLOR)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openAppPi)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(sticky)
            .setAutoCancel(!sticky)

        when (key.source) {
            ReminderSource.TASK -> {
                builder.addAction(
                    0,
                    "Done",
                    actionPendingIntent(context, ACTION_DONE, key, ReminderMode.NOTIFICATION, title, text, 1),
                )
                builder.addAction(
                    0,
                    "Snooze",
                    actionPendingIntent(context, ACTION_SNOOZE, key, ReminderMode.NOTIFICATION, title, text, 2),
                )
                builder.addAction(
                    0,
                    "Dismiss",
                    actionPendingIntent(context, ACTION_DISMISS, key, ReminderMode.NOTIFICATION, title, text, 3),
                )
            }

            ReminderSource.SUBSCRIPTION -> {
                builder.addAction(
                    0,
                    "Mark Paid",
                    actionPendingIntent(context, ACTION_MARK_PAID, key, ReminderMode.NOTIFICATION, title, text, 1),
                )
                builder.addAction(
                    0,
                    "Snooze 1d",
                    actionPendingIntent(context, ACTION_SNOOZE, key, ReminderMode.NOTIFICATION, title, text, 2),
                )
                builder.addAction(
                    0,
                    "Dismiss",
                    actionPendingIntent(context, ACTION_DISMISS, key, ReminderMode.NOTIFICATION, title, text, 3),
                )
            }

            ReminderSource.FOCUS -> {
                builder.addAction(
                    0,
                    "Dismiss",
                    actionPendingIntent(context, ACTION_DISMISS, key, ReminderMode.NOTIFICATION, title, text, 3),
                )
            }
        }

        nm.notify(key.notificationId(), builder.build())
    }

    private fun postAlarmNotification(
        context: Context,
        nm: NotificationManager,
        key: ReminderKey,
        title: String,
        text: String,
    ) {
        val alarmIntent = AlarmActivity.createIntent(context, key, title, text)
        val fullScreenPi = PendingIntent.getActivity(
            context,
            key.requestCode(),
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, ReminderChannels.ALARMS)
            .setSmallIcon(R.drawable.ic_stat_swiss)
            .setColor(INK_COLOR)
            .setContentTitle(title)
            .setContentText(text.ifBlank { "Alarm" })
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPi)
            .setFullScreenIntent(fullScreenPi, true)
            .addAction(
                0,
                "Dismiss",
                actionPendingIntent(context, ACTION_DISMISS, key, ReminderMode.ALARM, title, text, 3),
            )
            .addAction(
                0,
                "Snooze",
                actionPendingIntent(context, ACTION_SNOOZE, key, ReminderMode.ALARM, title, text, 2),
            )

        val notification = builder.build()
        notification.flags = notification.flags or Notification.FLAG_INSISTENT
        nm.notify(key.notificationId(), notification)
    }

    private fun postSilentMissedNotification(
        context: Context,
        nm: NotificationManager,
        key: ReminderKey,
        title: String,
        text: String,
    ) {
        val notification = NotificationCompat.Builder(context, ReminderChannels.REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_swiss)
            .setColor(INK_COLOR)
            .setContentTitle("Missed alarm · $title")
            .setContentText(text)
            .setSilent(true)
            .setAutoCancel(true)
            .build()
        nm.notify(key.notificationId(), notification)
    }

    private fun scheduleAutoSilence(
        context: Context,
        key: ReminderKey,
        title: String,
        text: String,
        nowMillis: Long,
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_AUTO_SILENCE
            putExtra(EXTRA_KEY, key.encode())
            putExtra(EXTRA_MODE, ReminderMode.ALARM.code)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_TEXT, text)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            key.autoSilenceRequestCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val triggerAt = nowMillis + ReminderSnoozeMath.AUTO_SILENCE_MILLIS
        if (ReminderPermissions.canScheduleExactAlarms(context)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    private fun actionPendingIntent(
        context: Context,
        action: String,
        key: ReminderKey,
        mode: ReminderMode,
        title: String,
        text: String,
        salt: Int,
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_KEY, key.encode())
            putExtra(EXTRA_MODE, mode.code)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_TEXT, text)
        }
        val code = (key.requestCode() xor (salt * 31_337)) and 0x7FFFFFFF
        return PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        private const val INK_COLOR = 0xFF1A1A1A.toInt()

        const val ACTION_FIRE = "app.swiss.action.REMINDER_FIRE"
        const val ACTION_DONE = "app.swiss.action.REMINDER_DONE"
        const val ACTION_MARK_PAID = "app.swiss.action.REMINDER_MARK_PAID"
        const val ACTION_SNOOZE = "app.swiss.action.REMINDER_SNOOZE"
        const val ACTION_DISMISS = "app.swiss.action.REMINDER_DISMISS"
        const val ACTION_AUTO_SILENCE = "app.swiss.action.REMINDER_AUTO_SILENCE"

        const val EXTRA_KEY = "extra_key"
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_TEXT = "extra_text"
        const val EXTRA_MISSED = "extra_missed"

        fun fireIntent(
            context: Context,
            key: ReminderKey,
            mode: ReminderMode,
            title: String,
            text: String,
            missed: Boolean,
        ): Intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_FIRE
            putExtra(EXTRA_KEY, key.encode())
            putExtra(EXTRA_MODE, mode.code)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_TEXT, text)
            putExtra(EXTRA_MISSED, missed)
        }

        fun dismissIntent(
            context: Context,
            key: ReminderKey,
            title: String,
            text: String,
        ): Intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_DISMISS
            putExtra(EXTRA_KEY, key.encode())
            putExtra(EXTRA_MODE, ReminderMode.ALARM.code)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_TEXT, text)
        }

        fun snoozeIntent(
            context: Context,
            key: ReminderKey,
            title: String,
            text: String,
        ): Intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_KEY, key.encode())
            putExtra(EXTRA_MODE, ReminderMode.ALARM.code)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_TEXT, text)
        }
    }
}
