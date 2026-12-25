package app.swiss.core.time

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

object DeadlinePresets {

    /**
     * now + 60 minutes, rounded UP to the next 5-minute boundary.
     */
    fun plusOneHour(now: Instant, zone: ZoneId): Instant {
        val target = ZonedDateTime.ofInstant(now, zone)
            .plusHours(1)
            .truncatedTo(ChronoUnit.MINUTES)
        val hasSubMinute = ZonedDateTime.ofInstant(now, zone).second > 0 ||
            ZonedDateTime.ofInstant(now, zone).nano > 0
        val bumped = if (hasSubMinute) target.plusMinutes(1) else target
        val rem = bumped.minute % 5
        val rounded = if (rem == 0) bumped else bumped.plusMinutes((5 - rem).toLong())
        return rounded.toInstant()
    }

    /**
     * Today at 21:00 local; if now >= 21:00, tomorrow at 21:00.
     */
    fun tonight(now: Instant, zone: ZoneId): Instant {
        val zdt = ZonedDateTime.ofInstant(now, zone)
        val today21 = zdt.toLocalDate().atTime(LocalTime.of(21, 0)).atZone(zone)
        return if (!zdt.isBefore(today21)) {
            today21.plusDays(1).toInstant()
        } else {
            today21.toInstant()
        }
    }

    /**
     * Tomorrow at 09:00 local.
     */
    fun tomorrowMorning(now: Instant, zone: ZoneId): Instant {
        val zdt = ZonedDateTime.ofInstant(now, zone)
        return zdt.toLocalDate().plusDays(1).atTime(LocalTime.of(9, 0)).atZone(zone).toInstant()
    }
}
