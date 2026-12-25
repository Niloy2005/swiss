package app.swiss.feature.habits.domain

import java.time.LocalDate
import java.time.temporal.WeekFields

enum class CheckKind(val code: String) {
    DONE("done"),
    FREEZE("freeze");

    companion object {
        fun fromCode(code: String?): CheckKind =
            entries.firstOrNull { it.code == code } ?: DONE
    }
}

data class StreakStats(
    val current: Int,
    val best: Int,
    val weeklyDoneCount: Int,
    val weeklyRatePercent: Int,
    val freezeUsedThisWeek: Boolean,
)

object Streaks {

    fun compute(
        checks: Map<LocalDate, CheckKind>,
        today: LocalDate,
    ): StreakStats {
        val current = computeCurrent(checks, today)
        val best = computeBest(checks)
        val weekStart = today.minusDays(6)
        var weeklyDone = 0
        var d = weekStart
        while (!d.isAfter(today)) {
            if (checks[d] == CheckKind.DONE) weeklyDone++
            d = d.plusDays(1)
        }
        val weeklyRate = ((weeklyDone * 100.0) / 7.0).toInt()
        val freezeUsed = hasFreezeInIsoWeek(checks, today)

        return StreakStats(
            current = current,
            best = best,
            weeklyDoneCount = weeklyDone,
            weeklyRatePercent = weeklyRate,
            freezeUsedThisWeek = freezeUsed,
        )
    }

    /**
     * A freeze may only be applied to a past missed day in the current ISO week (Mon-Sun),
     * and at most 1 freeze per ISO week per habit.
     */
    fun canApplyFreeze(
        checks: Map<LocalDate, CheckKind>,
        targetDay: LocalDate,
        today: LocalDate,
    ): Boolean {
        if (!targetDay.isBefore(today)) return false
        if (checks.containsKey(targetDay)) return false
        if (!sameIsoWeek(targetDay, today)) return false
        return !hasFreezeInIsoWeek(checks, today)
    }

    private fun computeCurrent(checks: Map<LocalDate, CheckKind>, today: LocalDate): Int {
        var cursor = if (checks.containsKey(today)) today else today.minusDays(1)
        var count = 0
        while (true) {
            val kind = checks[cursor] ?: break
            if (kind == CheckKind.DONE) count++
            cursor = cursor.minusDays(1)
        }
        return count
    }

    private fun computeBest(checks: Map<LocalDate, CheckKind>): Int {
        if (checks.isEmpty()) return 0
        val sortedDays = checks.keys.sorted()
        var best = 0
        var run = 0
        var prev: LocalDate? = null
        for (day in sortedDays) {
            if (prev != null && day != prev.plusDays(1)) {
                run = 0
            }
            if (checks[day] == CheckKind.DONE) {
                run++
                if (run > best) best = run
            }
            prev = day
        }
        return best
    }

    private fun hasFreezeInIsoWeek(checks: Map<LocalDate, CheckKind>, referenceDay: LocalDate): Boolean =
        checks.any { (day, kind) -> kind == CheckKind.FREEZE && sameIsoWeek(day, referenceDay) }

    private fun sameIsoWeek(a: LocalDate, b: LocalDate): Boolean {
        val wf = WeekFields.ISO
        return a.get(wf.weekBasedYear()) == b.get(wf.weekBasedYear()) &&
            a.get(wf.weekOfWeekBasedYear()) == b.get(wf.weekOfWeekBasedYear())
    }
}
