package app.swiss.feature.habits.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StreaksTest {
    private val today = LocalDate.of(2027, 1, 10) // Sunday

    @Test
    fun consecutiveDoneDaysAndUncheckedToday() {
        val checks = mapOf(
            LocalDate.of(2027, 1, 8) to CheckKind.DONE,
            LocalDate.of(2027, 1, 9) to CheckKind.DONE,
            LocalDate.of(2027, 1, 10) to CheckKind.DONE,
        )
        val stats = Streaks.compute(checks, today)
        assertEquals(3, stats.current)
        assertEquals(3, stats.best)

        val uncheckedToday = checks - today
        assertEquals(2, Streaks.compute(uncheckedToday, today).current)
    }

    @Test
    fun freezeBridgesGapWithoutAddingToLengthAndIsLimitedPerIsoWeek() {
        val withFreeze = mapOf(
            LocalDate.of(2027, 1, 7) to CheckKind.DONE,
            LocalDate.of(2027, 1, 8) to CheckKind.FREEZE,
            LocalDate.of(2027, 1, 9) to CheckKind.DONE,
            LocalDate.of(2027, 1, 10) to CheckKind.DONE,
        )
        val stats = Streaks.compute(withFreeze, today)
        assertEquals(3, stats.current)
        assertTrue(stats.freezeUsedThisWeek)
        assertFalse(Streaks.canApplyFreeze(withFreeze, LocalDate.of(2027, 1, 6), today))

        val noFreeze = mapOf(
            LocalDate.of(2027, 1, 6) to CheckKind.DONE,
            LocalDate.of(2027, 1, 7) to CheckKind.DONE,
            LocalDate.of(2027, 1, 9) to CheckKind.DONE,
            LocalDate.of(2027, 1, 10) to CheckKind.DONE,
        )
        val broken = Streaks.compute(noFreeze, today)
        assertEquals(2, broken.current)
        assertEquals(2, broken.best)
        assertTrue(Streaks.canApplyFreeze(noFreeze, LocalDate.of(2027, 1, 8), today))
    }

    @Test
    fun weeklyCompletionRateCountsDoneOnly() {
        val checks = mapOf(
            LocalDate.of(2027, 1, 4) to CheckKind.DONE,
            LocalDate.of(2027, 1, 5) to CheckKind.DONE,
            LocalDate.of(2027, 1, 6) to CheckKind.DONE,
            LocalDate.of(2027, 1, 7) to CheckKind.DONE,
            LocalDate.of(2027, 1, 8) to CheckKind.DONE,
            LocalDate.of(2027, 1, 9) to CheckKind.FREEZE,
        )
        assertEquals(71, Streaks.compute(checks, today).weeklyRatePercent)
    }
}
