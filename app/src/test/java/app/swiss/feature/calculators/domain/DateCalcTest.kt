package app.swiss.feature.calculators.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class DateCalcTest {

    @Test
    fun betweenDatesHandlesLeapYearAndBreakdown() {
        val diff = DateCalc.between(
            start = LocalDate.of(2024, 2, 28),
            end = LocalDate.of(2024, 3, 1),
        )
        assertFalse(diff.isReversed)
        assertEquals(2L, diff.totalDays)
        assertEquals(0L, diff.weeks)
        assertEquals(2L, diff.remainingDays)
        assertEquals(0, diff.years)
        assertEquals(0, diff.months)
        assertEquals(2, diff.days)
        assertEquals(2L, diff.weekdays) // Wed Feb 28, Thu Feb 29

        val multiYear = DateCalc.between(
            start = LocalDate.of(2024, 1, 15),
            end = LocalDate.of(2026, 4, 20),
        )
        assertEquals(2, multiYear.years)
        assertEquals(3, multiYear.months)
        assertEquals(5, multiYear.days)
        assertEquals(826L, multiYear.totalDays)
        assertEquals(118L, multiYear.weeks)
        assertEquals(0L, multiYear.remainingDays)
    }

    @Test
    fun betweenDatesHandlesSwappedDatesAndSameDay() {
        val reversed = DateCalc.between(
            start = LocalDate.of(2027, 1, 15),
            end = LocalDate.of(2027, 1, 5),
        )
        assertTrue(reversed.isReversed)
        assertEquals(10L, reversed.totalDays)
        assertEquals(1L, reversed.weeks)
        assertEquals(3L, reversed.remainingDays)

        val same = DateCalc.between(
            start = LocalDate.of(2027, 1, 10),
            end = LocalDate.of(2027, 1, 10),
        )
        assertFalse(same.isReversed)
        assertEquals(0L, same.totalDays)
        assertEquals(0L, same.weekdays)
    }

    @Test
    fun weekdayCountsExcludeSaturdaysAndSundays() {
        // Full week Mon Jan 4 -> Mon Jan 11 (7 days, 5 weekdays)
        val fullWeek = DateCalc.between(LocalDate.of(2027, 1, 4), LocalDate.of(2027, 1, 11))
        assertEquals(7L, fullWeek.totalDays)
        assertEquals(5L, fullWeek.weekdays)

        // Weekend only Sat Jan 9 -> Mon Jan 11 (2 days, 0 weekdays)
        val weekend = DateCalc.between(LocalDate.of(2027, 1, 9), LocalDate.of(2027, 1, 11))
        assertEquals(2L, weekend.totalDays)
        assertEquals(0L, weekend.weekdays)

        // Mon Jan 4 -> Fri Jan 8 (4 days: Mon, Tue, Wed, Thu = 4 weekdays)
        val monToFri = DateCalc.between(LocalDate.of(2027, 1, 4), LocalDate.of(2027, 1, 8))
        assertEquals(4L, monToFri.weekdays)
    }

    @Test
    fun addAndSubtractClampsMonthEndsAndLeapYears() {
        val jan31 = LocalDate.of(2027, 1, 31)
        val plusMonth = DateCalc.shift(jan31, DateShiftOp.ADD, 1, DateUnit.MONTHS)
        assertEquals(LocalDate.of(2027, 2, 28), plusMonth.resultDate)
        assertEquals(DayOfWeek.SUNDAY, plusMonth.dayOfWeek)

        val mar31 = LocalDate.of(2027, 3, 31)
        val minusMonth = DateCalc.shift(mar31, DateShiftOp.SUBTRACT, 1, DateUnit.MONTHS)
        assertEquals(LocalDate.of(2027, 2, 28), minusMonth.resultDate)

        val leapDay = LocalDate.of(2024, 2, 29)
        assertEquals(
            LocalDate.of(2025, 2, 28),
            DateCalc.shift(leapDay, DateShiftOp.ADD, 1, DateUnit.YEARS).resultDate,
        )
        assertEquals(
            LocalDate.of(2024, 3, 14),
            DateCalc.shift(leapDay, DateShiftOp.ADD, 2, DateUnit.WEEKS).resultDate,
        )
        assertEquals(
            LocalDate.of(2024, 2, 19),
            DateCalc.shift(leapDay, DateShiftOp.SUBTRACT, 10, DateUnit.DAYS).resultDate,
        )
    }
}
