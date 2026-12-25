package app.swiss.feature.wrapped.domain

import app.swiss.core.data.Mood
import app.swiss.feature.spend.domain.SpendKind
import app.swiss.feature.spend.domain.SpendTxnInput
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneOffset

class WrappedCalculatorTest {
    private val zone = ZoneOffset.ofHours(6)
    private val jan2027 = YearMonth.of(2027, 1)

    @Test
    fun aggregatesAllFourSlidesForSelectedMonth() {
        val moods = listOf(
            WrappedMoodInput(LocalDate.of(2027, 1, 2), Mood.LOCKED_IN),
            WrappedMoodInput(LocalDate.of(2027, 1, 3), Mood.LOCKED_IN),
            WrappedMoodInput(LocalDate.of(2027, 1, 4), Mood.CHILL),
            WrappedMoodInput(LocalDate.of(2026, 12, 31), Mood.TIRED), // other month ignored
        )
        val txns = listOf(
            SpendTxnInput(15000L, SpendKind.EXPENSE, "Food", "Cash", LocalDateTime.of(2027, 1, 5, 12, 0).toInstant(zone).toEpochMilli()),
            SpendTxnInput(25000L, SpendKind.EXPENSE, "Food", "Cash", LocalDateTime.of(2027, 1, 5, 19, 0).toInstant(zone).toEpochMilli()),
            SpendTxnInput(10000L, SpendKind.EXPENSE, "Transport", "Cash", LocalDateTime.of(2027, 1, 8, 9, 0).toInstant(zone).toEpochMilli()),
            SpendTxnInput(80000L, SpendKind.INCOME, "Salary", "Bank", LocalDateTime.of(2027, 1, 1, 10, 0).toInstant(zone).toEpochMilli()),
        )
        val focus = listOf(
            WrappedFocusInput(LocalDateTime.of(2027, 1, 2, 10, 0).toInstant(zone).toEpochMilli(), 1500, true),
            WrappedFocusInput(LocalDateTime.of(2027, 1, 3, 10, 0).toInstant(zone).toEpochMilli(), 900, false),
        )
        val habitChecks = listOf(
            WrappedHabitCheckInput("Read", LocalDate.of(2027, 1, 1)),
            WrappedHabitCheckInput("Read", LocalDate.of(2027, 1, 2)),
            WrappedHabitCheckInput("Read", LocalDate.of(2027, 1, 3)),
            WrappedHabitCheckInput("Walk", LocalDate.of(2027, 1, 2)),
        )

        val stats = WrappedCalculator.compute(
            month = jan2027,
            zone = zone,
            moods = moods,
            transactions = txns,
            focusSessions = focus,
            habitChecks = habitChecks,
            tasksCompletedAtMillis = listOf(LocalDateTime.of(2027, 1, 4, 15, 0).toInstant(zone).toEpochMilli()),
            countdownDays = listOf(LocalDate.of(2027, 1, 20)),
            notesCreatedAtMillis = listOf(
                LocalDateTime.of(2027, 1, 6, 8, 0).toInstant(zone).toEpochMilli(),
                LocalDateTime.of(2027, 1, 7, 8, 0).toInstant(zone).toEpochMilli(),
            ),
            tallyTotalCount = 42,
        )

        assertEquals(3, stats.moodDaysLogged)
        assertEquals(Mood.LOCKED_IN, stats.topMood)
        assertEquals(50000L, stats.spentMinor)
        assertEquals(80000L, stats.incomeMinor)
        assertEquals(30000L, stats.netMinor)
        assertEquals("Food", stats.biggestCategory)
        assertEquals(LocalDate.of(2027, 1, 5), stats.highestSpendDay)
        assertEquals(40000L, stats.highestSpendDayMinor)
        assertEquals(40, stats.totalFocusMinutes)
        assertEquals(1, stats.completedFocusSessions)
        assertEquals("Read", stats.topHabitName)
        assertEquals(3, stats.longestHabitStreakInMonth)
        assertEquals(4, stats.totalHabitCheckIns)
        assertEquals(1, stats.tasksCompleted)
        assertEquals(1, stats.countdownsHit)
        assertEquals(2, stats.notesWritten)
        assertEquals(42, stats.tallyTotalCount)
    }
}
