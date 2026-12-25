package app.swiss.core.notify

enum class ReminderMode(val code: String, val label: String) {
    NONE("none", "None"),
    NOTIFICATION("notification", "Notification"),
    ALARM("alarm", "Alarm");

    companion object {
        fun fromCode(code: String?): ReminderMode =
            entries.firstOrNull { it.code == code } ?: NOTIFICATION
    }
}

enum class ReminderSource(val code: String) {
    TASK("task"),
    SUBSCRIPTION("sub"),
    FOCUS("focus");

    companion object {
        fun fromCode(code: String?): ReminderSource? =
            entries.firstOrNull { it.code == code }
    }
}

enum class ReminderAction(val code: String) {
    DONE("done"),
    MARK_PAID("mark_paid"),
    SNOOZE("snooze"),
    DISMISS("dismiss"),
    MISSED("missed"),
}

data class ReminderKey(
    val source: ReminderSource,
    val id: Long,
) {
    fun encode(): String = "${source.code}:$id"

    fun requestCode(): Int {
        val base = (source.ordinal + 1) * 100_000_007
        val low = (id and 0x0FFFFFFFL).toInt()
        return (base xor low) and 0x7FFFFFFF
    }

    fun notificationId(): Int = requestCode()

    fun autoSilenceRequestCode(): Int = (requestCode() xor 0x5A5A5A5) and 0x7FFFFFFF

    companion object {
        fun decode(raw: String?): ReminderKey? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split(':')
            if (parts.size != 2) return null
            val source = ReminderSource.fromCode(parts[0]) ?: return null
            val id = parts[1].toLongOrNull() ?: return null
            return ReminderKey(source, id)
        }
    }
}

data class ScheduledReminder(
    val key: ReminderKey,
    val triggerAtMillis: Long,
    val mode: ReminderMode,
    val title: String,
    val text: String,
)

interface ReminderSourceHandler {
    val source: ReminderSource
    suspend fun pendingReminders(): List<ScheduledReminder>
    suspend fun onAction(id: Long, action: ReminderAction, snoozedUntilMillis: Long? = null)
}

object ReminderSnoozeMath {
    const val AUTO_SILENCE_MILLIS = 2L * 60L * 1000L
    const val ONE_DAY_MILLIS = 24L * 60L * 60L * 1000L

    fun nextSnoozeMillis(
        nowMillis: Long,
        source: ReminderSource,
        defaultSnoozeMinutes: Int,
    ): Long = when (source) {
        ReminderSource.SUBSCRIPTION -> nowMillis + ONE_DAY_MILLIS
        ReminderSource.TASK, ReminderSource.FOCUS -> {
            val minutes = defaultSnoozeMinutes.coerceAtLeast(1)
            nowMillis + minutes * 60_000L
        }
    }
}
