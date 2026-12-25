package app.swiss.feature.tally.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TallyLogicTest {

    @Test
    fun dailyResetResetsCountOnlyWhenEnabledAndDayAdvanced() {
        val state = TallyResetInput(
            count = 6,
            dailyReset = true,
            lastResetEpochDay = 20_000L,
        )
        val sameDay = TallyReset.resolve(state, todayEpochDay = 20_000L)
        assertEquals(6, sameDay.count)
        assertEquals(20_000L, sameDay.lastResetEpochDay)

        val nextDay = TallyReset.resolve(state, todayEpochDay = 20_001L)
        assertEquals(0, nextDay.count)
        assertEquals(20_001L, nextDay.lastResetEpochDay)

        val disabled = state.copy(dailyReset = false)
        val nextDayDisabled = TallyReset.resolve(disabled, todayEpochDay = 20_005L)
        assertEquals(6, nextDayDisabled.count)
        assertEquals(20_000L, nextDayDisabled.lastResetEpochDay)
    }

    @Test
    fun stepIncrementsDecrementsAndTargetProgress() {
        assertEquals(5, TallyMath.increment(2, step = 3))
        assertEquals(1, TallyMath.increment(0, step = 0)) // step coerced to >= 1
        assertEquals(2, TallyMath.decrement(5, step = 3))
        assertEquals(0, TallyMath.decrement(2, step = 5)) // clamps at 0

        assertNull(TallyMath.progress(5, null))
        assertNull(TallyMath.progress(5, 0))
        assertEquals(0.625f, TallyMath.progress(5, 8)!!, 0.0001f)
        assertEquals(1.0f, TallyMath.progress(12, 8)!!, 0.0001f)
    }
}
