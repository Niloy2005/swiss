package app.swiss.feature.focus.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StopwatchMathTest {

    @Test
    fun formatsCentisecondsWithLeadingZeros() {
        assertEquals("00:00.00", StopwatchMath.formatCentis(0L))
        assertEquals("00:00.00", StopwatchMath.formatCentis(-50L))
        assertEquals("00:09.07", StopwatchMath.formatCentis(9_075L))
        assertEquals("01:05.43", StopwatchMath.formatCentis(65_430L))
        assertEquals("61:01.05", StopwatchMath.formatCentis(3_661_050L))
    }

    @Test
    fun buildsReverseChronologicalLapsWithFastestAndSlowest() {
        assertEquals(emptyList<StopwatchLap>(), StopwatchMath.buildLaps(emptyList()))

        val single = StopwatchMath.buildLaps(listOf(10_000L))
        assertEquals(1, single.size)
        assertEquals(1, single[0].number)
        assertEquals(10_000L, single[0].splitMs)
        assertEquals(10_000L, single[0].totalMs)
        assertNull(single[0].tag)

        // Splits: Lap 1 = 12s, Lap 2 = 8s (fastest), Lap 3 = 15s (slowest)
        val laps = StopwatchMath.buildLaps(listOf(12_000L, 20_000L, 35_000L))
        assertEquals(listOf(3, 2, 1), laps.map { it.number })
        assertEquals(listOf(15_000L, 8_000L, 12_000L), laps.map { it.splitMs })
        assertEquals(listOf(35_000L, 20_000L, 12_000L), laps.map { it.totalMs })
        assertEquals(LapTag.SLOWEST, laps[0].tag)
        assertEquals(LapTag.FASTEST, laps[1].tag)
        assertNull(laps[2].tag)
    }

    @Test
    fun equalSplitsDoNotTagFastestOrSlowest() {
        val laps = StopwatchMath.buildLaps(listOf(5_000L, 10_000L))
        assertNull(laps[0].tag)
        assertNull(laps[1].tag)
    }

    @Test
    fun encodesAndDecodesLapTotals() {
        val totals = listOf(1_230L, 5_670L, 12_340L)
        assertEquals(totals, StopwatchMath.decodeLaps(StopwatchMath.encodeLaps(totals)))
        assertEquals(emptyList<Long>(), StopwatchMath.decodeLaps(null))
        assertEquals(emptyList<Long>(), StopwatchMath.decodeLaps(""))
    }
}
