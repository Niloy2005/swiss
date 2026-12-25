package app.swiss.core.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.swiss.MainActivity
import java.time.Clock
import java.time.Instant

interface ReminderScheduler {
    fun schedule(
        key: ReminderKey,
        at: Instant,
        mode: ReminderMode,
        title: String,
        text: String,
    )

    fun cancel(key: ReminderKey)

    suspend fun rescheduleAll()
}

class AlarmReminderScheduler(
    private val context: Context,
    private val clock: Clock,
    private val handlersProvider: () -> List<ReminderSourceHandler>,
) : ReminderScheduler {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    override fun schedule(
        key: ReminderKey,
        at: Instant,
        mode: ReminderMode,
        title: String,
        text: String,
    ) {
        if (mode == ReminderMode.NONE) {
            cancel(key)
            return
        }

        val triggerAtMillis = at.toEpochMilli()
        val fireIntent = ReminderReceiver.fireIntent(
            context = context,
            key = key,
            mode = mode,
            title = title,
            text = text,
            missed = false,
        )
        val operation = PendingIntent.getBroadcast(
            context,
            key.requestCode(),
            fireIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val canExact = ReminderPermissions.canScheduleExactAlarms(context)
        when (mode) {
            ReminderMode.ALARM -> {
                if (canExact) {
                    val showIntent = PendingIntent.getActivity(
                        context,
                        key.requestCode(),
                        Intent(context, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    try {
                        alarmManager.setAlarmClock(
                            AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                            operation,
                        )
                    } catch (_: SecurityException) {
                        alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAtMillis,
                            operation,
                        )
                    }
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        operation,
                    )
                }
            }
            ReminderMode.NOTIFICATION -> {
                if (canExact) {
                    try {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAtMillis,
                            operation,
                        )
                    } catch (_: SecurityException) {
                        alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAtMillis,
                            operation,
                        )
                    }
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        operation,
                    )
                }
            }
            ReminderMode.NONE -> Unit
        }
    }

    override fun cancel(key: ReminderKey) {
        val fireIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_FIRE
        }
        val firePi = PendingIntent.getBroadcast(
            context,
            key.requestCode(),
            fireIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (firePi != null) {
            alarmManager.cancel(firePi)
            firePi.cancel()
        }

        val silenceIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_AUTO_SILENCE
        }
        val silencePi = PendingIntent.getBroadcast(
            context,
            key.autoSilenceRequestCode(),
            silenceIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (silencePi != null) {
            alarmManager.cancel(silencePi)
            silencePi.cancel()
        }
    }

    override suspend fun rescheduleAll() {
        val nowMillis = clock.millis()
        for (handler in handlersProvider()) {
            for (item in handler.pendingReminders()) {
                if (item.mode == ReminderMode.NONE) continue
                if (item.triggerAtMillis <= nowMillis) {
                    val missedIntent = ReminderReceiver.fireIntent(
                        context = context,
                        key = item.key,
                        mode = ReminderMode.NOTIFICATION,
                        title = item.title,
                        text = "Missed · ${item.text}",
                        missed = true,
                    )
                    context.sendBroadcast(missedIntent)
                } else {
                    schedule(
                        key = item.key,
                        at = Instant.ofEpochMilli(item.triggerAtMillis),
                        mode = item.mode,
                        title = item.title,
                        text = item.text,
                    )
                }
            }
        }
    }
}
