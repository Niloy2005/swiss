package app.swiss.core.time

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class RecurrenceTest {

    @Test
    fun monthlyAnchor31ClampsWithoutDrift() {
        val anchor = LocalDate.of(2027, 1, 31)
        val feb = Recurrence.nextDue(anchor, Cadence.MONTHLY, 1, anchor)
        assertEquals(LocalDate.of(2027, 2, 28), feb)
        val mar = Recurrence.nextDue(anchor, Cadence.MONTHLY, 1, feb)
        assertEquals(LocalDate.of(2027, 3, 31), mar)
        val apr = Recurrence.nextDue(anchor, Cadence.MONTHLY, 1, mar)
        assertEquals(LocalDate.of(2027, 4, 30), apr)

        val leapAnchor = LocalDate.of(2028, 1, 31)
        assertEquals(LocalDate.of(2028, 2, 29), Recurrence.nextDue(leapAnchor, Cadence.MONTHLY, 1, leapAnchor))
    }

    @Test
    fun multiMonthYearlyAndWeeklyIntervals() {
        val anchor = LocalDate.of(2027, 1, 15)
        val q2 = Recurrence.nextDue(anchor, Cadence.MONTHLY, 3, anchor)
        assertEquals(LocalDate.of(2027, 4, 15), q2)
        assertEquals(LocalDate.of(2027, 7, 15), Recurrence.nextDue(anchor, Cadence.MONTHLY, 3, q2))

        val leapYear = LocalDate.of(2024, 2, 29)
        val y2025 = Recurrence.nextDue(leapYear, Cadence.YEARLY, 1, leapYear)
        assertEquals(LocalDate.of(2025, 2, 28), y2025)
        val y2026 = Recurrence.nextDue(leapYear, Cadence.YEARLY, 1, y2025)
        assertEquals(LocalDate.of(2026, 2, 28), y2026)
        val y2027 = Recurrence.nextDue(leapYear, Cadence.YEARLY, 1, y2026)
        assertEquals(LocalDate.of(2027, 2, 28), y2027)
        assertEquals(LocalDate.of(2028, 2, 29), Recurrence.nextDue(leapYear, Cadence.YEARLY, 1, y2027))

        val fri = LocalDate.of(2027, 1, 1)
        assertEquals(LocalDate.of(2027, 1, 15), Recurrence.nextDue(fri, Cadence.WEEKLY, 2, fri))
    }

    @Test
    fun yearlyCountdownAndMonthlyEquivalents() {
        assertEquals(
            LocalDate.of(2027, 3, 10),
            Recurrence.nextYearly(LocalDate.of(2000, 3, 10), LocalDate.of(2027, 3, 10)),
        )
        assertEquals(
            LocalDate.of(2028, 3, 10),
            Recurrence.nextYearly(LocalDate.of(2000, 3, 10), LocalDate.of(2027, 3, 11)),
        )
        assertEquals(
            LocalDate.of(2027, 2, 28),
            Recurrence.nextYearly(LocalDate.of(2000, 2, 29), LocalDate.of(2027, 1, 1)),
        )

        assertEquals(4333L, Recurrence.monthlyEquivalentMinor(1000L, Cadence.WEEKLY))
        assertEquals(1000L, Recurrence.monthlyEquivalentMinor(12000L, Cadence.YEARLY))
    }
}
