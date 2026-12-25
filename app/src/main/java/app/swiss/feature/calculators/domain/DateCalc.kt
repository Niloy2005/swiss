package app.swiss.feature.calculators.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

enum class DateShiftOp(val label: String, val sign: Long) {
    ADD("+", 1L),
    SUBTRACT("\u2212", -1L),
}

enum class DateUnit(val label: String) {
    DAYS("Days"),
    WEEKS("Weeks"),
    MONTHS("Months"),
    YEARS("Years"),
}

data class DateDiffResult(
    val start: LocalDate,
    val end: LocalDate,
    val isReversed: Boolean,
    val totalDays: Long,
    val weeks: Long,
    val remainingDays: Long,
    val years: Int,
    val months: Int,
    val days: Int,
    val weekdays: Long,
)

data class DateShiftResult(
    val base: LocalDate,
    val resultDate: LocalDate,
    val dayOfWeek: DayOfWeek,
)

object DateCalc {

    /**
     * Computes exact duration between [start] and [end].
     * If [end] < [start], [isReversed] is true and all counts are positive magnitudes.
     * [weekdays] counts Mon–Fri in [earlier, later) so it stays strictly <= [totalDays].
     */
    fun between(start: LocalDate, end: LocalDate): DateDiffResult {
        val isReversed = end.isBefore(start)
        val earlier = if (isReversed) end else start
        val later = if (isReversed) start else end

        val totalDays = ChronoUnit.DAYS.between(earlier, later)
        val period = Period.between(earlier, later)
        val weekdays = countWeekdays(earlier, later)

        return DateDiffResult(
            start = start,
            end = end,
            isReversed = isReversed,
            totalDays = totalDays,
            weeks = totalDays / 7L,
            remainingDays = totalDays % 7L,
            years = period.years,
            months = period.months,
            days = period.days,
            weekdays = weekdays,
        )
    }

    /**
     * Shifts [base] by [amount] [unit]s using [java.time.LocalDate] (which clamps month-ends
     * and leap days cleanly, e.g. Jan 31 + 1 month -> Feb 28, Feb 29 + 1 year -> Feb 28).
     */
    fun shift(
        base: LocalDate,
        op: DateShiftOp,
        amount: Long,
        unit: DateUnit,
    ): DateShiftResult {
        val signed = amount.coerceAtLeast(0L) * op.sign
        val result = when (unit) {
            DateUnit.DAYS -> base.plusDays(signed)
            DateUnit.WEEKS -> base.plusWeeks(signed)
            DateUnit.MONTHS -> base.plusMonths(signed)
            DateUnit.YEARS -> base.plusYears(signed)
        }
        return DateShiftResult(
            base = base,
            resultDate = result,
            dayOfWeek = result.dayOfWeek,
        )
    }

    private fun countWeekdays(startInclusive: LocalDate, endExclusive: LocalDate): Long {
        val totalDays = ChronoUnit.DAYS.between(startInclusive, endExclusive)
        if (totalDays <= 0L) return 0L
        val fullWeeks = totalDays / 7L
        val rem = (totalDays % 7L).toInt()
        var extra = 0L
        var cursor = startInclusive.plusWeeks(fullWeeks)
        repeat(rem) {
            val dow = cursor.dayOfWeek
            if (dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY) {
                extra++
            }
            cursor = cursor.plusDays(1)
        }
        return fullWeeks * 5L + extra
    }
}
