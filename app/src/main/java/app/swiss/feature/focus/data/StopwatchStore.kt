package app.swiss.feature.focus.data

import android.content.Context
import app.swiss.feature.focus.domain.StopwatchMath
import java.time.Clock

data class StopwatchState(
    val running: Boolean = false,
    val startedAtWallMs: Long = 0L,
    val accumulatedMs: Long = 0L,
    val lapTotalsMs: List<Long> = emptyList(),
) {
    fun elapsedAt(nowWallMs: Long): Long =
        if (running) {
            accumulatedMs + (nowWallMs - startedAtWallMs).coerceAtLeast(0L)
        } else {
            accumulatedMs
        }
}

class StopwatchStore(
    context: Context,
    private val clock: Clock,
) {
    private val prefs = context.getSharedPreferences("swiss_stopwatch", Context.MODE_PRIVATE)

    fun read(): StopwatchState = StopwatchState(
        running = prefs.getBoolean("running", false),
        startedAtWallMs = prefs.getLong("startedAtWallMs", 0L),
        accumulatedMs = prefs.getLong("accumulatedMs", 0L),
        lapTotalsMs = StopwatchMath.decodeLaps(prefs.getString("laps", null)),
    )

    fun startOrResume(): StopwatchState {
        val current = read()
        if (current.running) return current
        val next = current.copy(
            running = true,
            startedAtWallMs = clock.millis(),
        )
        write(next)
        return next
    }

    fun pause(): StopwatchState {
        val current = read()
        if (!current.running) return current
        val elapsed = current.elapsedAt(clock.millis())
        val next = current.copy(
            running = false,
            startedAtWallMs = 0L,
            accumulatedMs = elapsed,
        )
        write(next)
        return next
    }

    fun recordLap(): StopwatchState {
        val current = read()
        if (!current.running) return current
        val elapsed = current.elapsedAt(clock.millis())
        val next = current.copy(lapTotalsMs = current.lapTotalsMs + elapsed)
        write(next)
        return next
    }

    fun reset(): StopwatchState {
        val cleared = StopwatchState()
        write(cleared)
        return cleared
    }

    private fun write(state: StopwatchState) {
        prefs.edit()
            .putBoolean("running", state.running)
            .putLong("startedAtWallMs", state.startedAtWallMs)
            .putLong("accumulatedMs", state.accumulatedMs)
            .putString("laps", StopwatchMath.encodeLaps(state.lapTotalsMs))
            .apply()
    }
}
