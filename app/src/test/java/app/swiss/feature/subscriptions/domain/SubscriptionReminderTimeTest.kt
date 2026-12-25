package app.swiss.feature.subscriptions.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

class SubscriptionReminderTimeTest {

    @Test
    fun convertsMinutesAndLocalTimeRoundTrip() {
        assertEquals(LocalTime.of(9, 0), SubscriptionReminderTime.minutesToLocalTime(9 * 60))
        assertEquals(LocalTime.of(20, 45), SubscriptionReminderTime.minutesToLocalTime(20 * 60 + 45))
        assertEquals(20 * 60 + 45, SubscriptionReminderTime.localTimeToMinutes(LocalTime.of(20, 45)))
        assertEquals(LocalTime.of(0, 0), SubscriptionReminderTime.minutesToLocalTime(-10))
        assertEquals(LocalTime.of(23, 59), SubscriptionReminderTime.minutesToLocalTime(9999))
    }

    @Test
    fun computesTriggerInstantWithDaysBeforeAndCustomTime() {
        val dueDate = LocalDate.of(2026, 12, 25)
        val sameDay = SubscriptionReminderTime.triggerInstant(
            nextDueEpochDay = dueDate.toEpochDay(),
            remindDaysBefore = 0,
            remindTimeMinutes = 15 * 60 + 30,
            zone = ZoneOffset.UTC,
        )
        assertEquals(
            LocalDate.of(2026, 12, 25).atTime(15, 30).toInstant(ZoneOffset.UTC),
            sameDay,
        )

        val threeDaysBefore = SubscriptionReminderTime.triggerInstant(
            nextDueEpochDay = dueDate.toEpochDay(),
            remindDaysBefore = 3,
            remindTimeMinutes = 8 * 60 + 15,
            zone = ZoneOffset.UTC,
        )
        assertEquals(
            LocalDate.of(2026, 12, 22).atTime(8, 15).toInstant(ZoneOffset.UTC),
            threeDaysBefore,
        )
    }
}
