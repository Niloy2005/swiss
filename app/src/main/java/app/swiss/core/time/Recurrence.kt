package app.swiss.core.time

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToLong

enum class Cadence(val code: String, val label: String) {
    WEEKLY("weekly", "Weekly"),
    MONTHLY("monthly", "Monthly"),
    YEARLY("yearly", "Yearly");

    companion object {
        fun fromCode(code: String?): Cadence =
            entries.firstOrNull { it.code == code } ?: MONTHLY
    }
}

object Recurrence {

    /**
     * Advances a recurring due date strictly after [after], preserving [anchor]'s
     * day-of-month without drift (e.g. anchor Jan 31 -> Feb 28/29 -> Mar 31 -> Apr 30).
     */
    fun nextDue(
        anchor: LocalDate,
        cadence: Cadence,
        interval: Int,
        after: LocalDate,
    ): LocalDate {
        val step = interval.coerceAtLeast(1)
        if (after.isBefore(anchor)) return anchor

        return when (cadence) {
            Cadence.WEEKLY -> {
                var candidate = anchor
                while (!candidate.isAfter(after)) {
                    candidate = candidate.plusWeeks(step.toLong())
                }
                candidate
            }

            Cadence.MONTHLY -> {
                var k = 0L
                var candidate = clampDay(anchor.year, anchor.monthValue, anchor.dayOfMonth)
                while (!candidate.isAfter(after)) {
                    k += step
                    val ym = YearMonth.of(anchor.year, anchor.monthValue).plusMonths(k)
                    candidate = clampDay(ym.year, ym.monthValue, anchor.dayOfMonth)
                }
                candidate
            }

            Cadence.YEARLY -> {
                var k = 0L
                var candidate = clampDay(anchor.year, anchor.monthValue, anchor.dayOfMonth)
                while (!candidate.isAfter(after)) {
                    k += step
                    candidate = clampDay(anchor.year + k.toInt(), anchor.monthValue, anchor.dayOfMonth)
                }
                candidate
            }
        }
    }

    /**
     * Next occurrence of an annual event on or after [today].
     * Feb 29 becomes Feb 28 in non-leap years.
     */
    fun nextYearly(anchor: LocalDate, today: LocalDate): LocalDate {
        val thisYear = clampDay(today.year, anchor.monthValue, anchor.dayOfMonth)
        return if (!thisYear.isBefore(today)) {
            thisYear
        } else {
            clampDay(today.year + 1, anchor.monthValue, anchor.dayOfMonth)
        }
    }

    /**
     * Monthly equivalent in minor units (weekly * 52 / 12, yearly / 12, rounded half-up).
     */
    fun monthlyEquivalentMinor(
        amountMinor: Long,
        cadence: Cadence,
        interval: Int = 1,
    ): Long {
        val step = interval.coerceAtLeast(1).toDouble()
        val monthly = when (cadence) {
            Cadence.WEEKLY -> (amountMinor * 52.0) / (12.0 * step)
            Cadence.MONTHLY -> amountMinor / step
            Cadence.YEARLY -> amountMinor / (12.0 * step)
        }
        return monthly.roundToLong()
    }

    fun clampDay(year: Int, month: Int, desiredDay: Int): LocalDate {
        val maxDay = YearMonth.of(year, month).lengthOfMonth()
        return LocalDate.of(year, month, desiredDay.coerceAtMost(maxDay))
    }
}
