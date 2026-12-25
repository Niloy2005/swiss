package app.swiss.feature.tally.domain

data class TallyResetInput(
    val count: Int,
    val dailyReset: Boolean,
    val lastResetEpochDay: Long,
)

object TallyReset {
    fun resolve(state: TallyResetInput, todayEpochDay: Long): TallyResetInput =
        if (state.dailyReset && state.lastResetEpochDay < todayEpochDay) {
            state.copy(count = 0, lastResetEpochDay = todayEpochDay)
        } else {
            state
        }
}

object TallyMath {
    fun increment(count: Int, step: Int): Int =
        count + step.coerceAtLeast(1)

    fun decrement(count: Int, step: Int): Int =
        (count - step.coerceAtLeast(1)).coerceAtLeast(0)

    fun progress(count: Int, target: Int?): Float? {
        if (target == null || target <= 0) return null
        return (count.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    }
}
