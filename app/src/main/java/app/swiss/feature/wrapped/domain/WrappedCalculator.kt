package app.swiss.feature.wrapped.domain

import app.swiss.core.data.Mood
import app.swiss.feature.spend.domain.SpendSummary
import app.swiss.feature.spend.domain.SpendTxnInput
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class WrappedMoodInput(val date: LocalDate, val mood: Mood)
data class WrappedFocusInput(val startedAtMillis: Long, val actualSeconds: Int, val completed: Boolean)
data class WrappedHabitCheckInput(val habitName: String, val date: LocalDate)

data class MonthlyWrappedStats(
    val month: YearMonth,
    // Slide 1: Pulse
    val moodDaysLogged: Int,
    val topMood: Mood?,
    val moodBreakdown: Map<Mood, Int>,
    // Slide 2: Money
    val spentMinor: Long,
    val incomeMinor: Long,
    val netMinor: Long,
    val biggestCategory: String?,
    val highestSpendDay: LocalDate?,
    val highestSpendDayMinor: Long,
    // Slide 3: Discipline
    val totalFocusMinutes: Int,
    val completedFocusSessions: Int,
    val topHabitName: String?,
    val longestHabitStreakInMonth: Int,
    val totalHabitCheckIns: Int,
    // Slide 4: Execution
    val tasksCompleted: Int,
    val countdownsHit: Int,
    val notesWritten: Int,
    val tallyTotalCount: Int,
)

object WrappedCalculator {

    fun compute(
        month: YearMonth,
        zone: ZoneId,
        moods: List<WrappedMoodInput>,
        transactions: List<SpendTxnInput>,
        focusSessions: List<WrappedFocusInput>,
        habitChecks: List<WrappedHabitCheckInput>,
        tasksCompletedAtMillis: List<Long>,
        countdownDays: List<LocalDate>,
        notesCreatedAtMillis: List<Long>,
        tallyTotalCount: Int,
    ): MonthlyWrappedStats {
        // Slide 1: Pulse
        val monthMoods = moods.filter { YearMonth.from(it.date) == month }
        val moodBreakdown = monthMoods.groupingBy { it.mood }.eachCount()
        val topMood = moodBreakdown.entries
            .sortedWith(compareByDescending<Map.Entry<Mood, Int>> { it.value }.thenBy { it.key.ordinal })
            .firstOrNull()?.key

        // Slide 2: Money
        val spendSummary = SpendSummary.compute(transactions, month, zone)
        val biggestCategory = spendSummary.topCategories.firstOrNull()?.name
        val peakDayEntry = spendSummary.dailyExpenses.entries.maxByOrNull { it.value }

        // Slide 3: Discipline
        val monthFocus = focusSessions.filter {
            YearMonth.from(Instant.ofEpochMilli(it.startedAtMillis).atZone(zone).toLocalDate()) == month
        }
        val totalFocusMinutes = monthFocus.sumOf { it.actualSeconds } / 60
        val completedFocusSessions = monthFocus.count { it.completed }

        val monthChecks = habitChecks.filter { YearMonth.from(it.date) == month }
        val byHabit = monthChecks.groupBy { it.habitName }
        val topHabitEntry = byHabit.maxByOrNull { it.value.size }
        val longestStreak = byHabit.values.maxOfOrNull { list ->
            val days = list.map { it.date }.distinct().sorted()
            var best = 0
            var run = 0
            var prev: LocalDate? = null
            for (d in days) {
                run = if (prev != null && d == prev.plusDays(1)) run + 1 else 1
                if (run > best) best = run
                prev = d
            }
            best
        } ?: 0

        // Slide 4: Execution
        val tasksCompleted = tasksCompletedAtMillis.count {
            YearMonth.from(Instant.ofEpochMilli(it).atZone(zone).toLocalDate()) == month
        }
        val countdownsHit = countdownDays.count { YearMonth.from(it) == month }
        val notesWritten = notesCreatedAtMillis.count {
            YearMonth.from(Instant.ofEpochMilli(it).atZone(zone).toLocalDate()) == month
        }

        return MonthlyWrappedStats(
            month = month,
            moodDaysLogged = monthMoods.size,
            topMood = topMood,
            moodBreakdown = moodBreakdown,
            spentMinor = spendSummary.spentMinor,
            incomeMinor = spendSummary.incomeMinor,
            netMinor = spendSummary.netMinor,
            biggestCategory = biggestCategory,
            highestSpendDay = peakDayEntry?.key,
            highestSpendDayMinor = peakDayEntry?.value ?: 0L,
            totalFocusMinutes = totalFocusMinutes,
            completedFocusSessions = completedFocusSessions,
            topHabitName = topHabitEntry?.key,
            longestHabitStreakInMonth = longestStreak,
            totalHabitCheckIns = monthChecks.size,
            tasksCompleted = tasksCompleted,
            countdownsHit = countdownsHit,
            notesWritten = notesWritten,
            tallyTotalCount = tallyTotalCount,
        )
    }
}
