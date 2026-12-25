package app.swiss.core.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager

object ReminderChannels {
    const val REMINDERS = "reminders"
    const val ALARMS = "alarms"
    const val FOCUS = "focus"

    fun createAll(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val remindersChannel = NotificationChannel(
            REMINDERS,
            "Reminders",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Task and bill notifications"
            enableVibration(true)
        }

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val alarmsChannel = NotificationChannel(
            ALARMS,
            "Alarms",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Full-screen ringing alarms for urgent reminders"
            setSound(alarmSound, alarmAttrs)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 500L, 300L, 500L)
            setBypassDnd(true)
        }

        val focusChannel = NotificationChannel(
            FOCUS,
            "Focus timer",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Focus session and break completion alerts"
        }

        manager.createNotificationChannels(listOf(remindersChannel, alarmsChannel, focusChannel))
    }
}
