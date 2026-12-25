package app.swiss.feature.subscriptions.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

object SubscriptionReminderTime {
    const val DEFAULT_MINUTES = 9 * 60

    fun minutesToLocalTime(minutes: Int): LocalTime {
        val clamped = minutes.coerceIn(0, 23 * 60 + 59)
        return LocalTime.of(clamped / 60, clamped % 60)
    }

    fun localTimeToMinutes(time: LocalTime): Int = time.hour * 60 + time.minute

    fun triggerInstant(
        nextDueEpochDay: Long,
        remindDaysBefore: Int,
        remindTimeMinutes: Int,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Instant {
        val remindDate = LocalDate.ofEpochDay(nextDueEpochDay)
            .minusDays(remindDaysBefore.coerceAtLeast(0).toLong())
        val time = minutesToLocalTime(remindTimeMinutes)
        return remindDate.atTime(time).atZone(zone).toInstant()
    }
}
