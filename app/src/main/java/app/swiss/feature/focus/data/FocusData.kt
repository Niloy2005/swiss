package app.swiss.feature.focus.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import app.swiss.core.notify.ReminderAction
import app.swiss.core.notify.ReminderKey
import app.swiss.core.notify.ReminderMode
import app.swiss.core.notify.ReminderScheduler
import app.swiss.core.notify.ReminderSource
import app.swiss.core.notify.ReminderSourceHandler
import app.swiss.core.notify.ScheduledReminder
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.Instant

enum class FocusKind(val code: String, val label: String) {
    FOCUS("focus", "Focus"),
    BREAK("break", "Break");

    companion object {
        fun fromCode(code: String?): FocusKind =
            entries.firstOrNull { it.code == code } ?: FOCUS
    }
}

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String? = null,
    val startedAt: Long,
    val plannedMinutes: Int,
    val actualSeconds: Int,
    val completed: Boolean,
    val kindCode: String = FocusKind.FOCUS.code,
)

@Dao
interface FocusDao {
    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions")
    suspend fun getAll(): List<FocusSessionEntity>

    @Query("SELECT COALESCE(SUM(actualSeconds), 0) FROM focus_sessions WHERE kindCode = 'focus' AND startedAt >= :dayStartMillis")
    fun observeTodayFocusSeconds(dayStartMillis: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FocusSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<FocusSessionEntity>)

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAll()
}

data class FocusTimerState(
    val running: Boolean = false,
    val endAtMillis: Long = 0L,
    val startedAtMillis: Long = 0L,
    val plannedMinutes: Int = 25,
    val pausedRemainingMs: Long = 0L,
    val label: String = "",
    val kind: FocusKind = FocusKind.FOCUS,
)

class FocusRepository(
    context: Context,
    private val dao: FocusDao,
    private val scheduler: ReminderScheduler,
    private val clock: Clock,
) : ReminderSourceHandler {

    override val source: ReminderSource = ReminderSource.FOCUS

    private val prefs = context.getSharedPreferences("swiss_focus_timer", Context.MODE_PRIVATE)
    private val reminderKey = ReminderKey(ReminderSource.FOCUS, 1L)

    fun observeAll(): Flow<List<FocusSessionEntity>> = dao.observeAll()

    fun observeTodayFocusSeconds(dayStartMillis: Long): Flow<Int> =
        dao.observeTodayFocusSeconds(dayStartMillis)

    fun readState(): FocusTimerState = FocusTimerState(
        running = prefs.getBoolean("running", false),
        endAtMillis = prefs.getLong("endAtMillis", 0L),
        startedAtMillis = prefs.getLong("startedAtMillis", 0L),
        plannedMinutes = prefs.getInt("plannedMinutes", 25),
        pausedRemainingMs = prefs.getLong("pausedRemainingMs", 0L),
        label = prefs.getString("label", "").orEmpty(),
        kind = FocusKind.fromCode(prefs.getString("kind", null)),
    )

    fun start(
        plannedMinutes: Int,
        label: String,
        kind: FocusKind,
        mode: ReminderMode,
    ): FocusTimerState {
        val now = clock.millis()
        val endAt = now + plannedMinutes * 60_000L
        val state = FocusTimerState(
            running = true,
            endAtMillis = endAt,
            startedAtMillis = now,
            plannedMinutes = plannedMinutes,
            pausedRemainingMs = 0L,
            label = label,
            kind = kind,
        )
        writeState(state)
        scheduleCompletion(state, mode)
        return state
    }

    fun pause(): FocusTimerState {
        val current = readState()
        if (!current.running) return current
        val rem = (current.endAtMillis - clock.millis()).coerceAtLeast(0L)
        val paused = current.copy(running = false, pausedRemainingMs = rem, endAtMillis = 0L)
        writeState(paused)
        scheduler.cancel(reminderKey)
        return paused
    }

    fun resume(mode: ReminderMode): FocusTimerState {
        val current = readState()
        if (current.running || current.pausedRemainingMs <= 0L) return current
        val endAt = clock.millis() + current.pausedRemainingMs
        val resumed = current.copy(running = true, endAtMillis = endAt, pausedRemainingMs = 0L)
        writeState(resumed)
        scheduleCompletion(resumed, mode)
        return resumed
    }

    suspend fun reset(): FocusTimerState {
        val current = readState()
        scheduler.cancel(reminderKey)
        val totalMs = current.plannedMinutes * 60_000L
        val remaining = when {
            current.running -> (current.endAtMillis - clock.millis()).coerceAtLeast(0L)
            current.pausedRemainingMs > 0L -> current.pausedRemainingMs
            else -> totalMs
        }
        val elapsedSec = ((totalMs - remaining) / 1000L).toInt().coerceAtLeast(0)
        if (elapsedSec >= 60 && current.startedAtMillis > 0L) {
            dao.insert(
                FocusSessionEntity(
                    label = current.label.takeIf { it.isNotBlank() },
                    startedAt = current.startedAtMillis,
                    plannedMinutes = current.plannedMinutes,
                    actualSeconds = elapsedSec,
                    completed = false,
                    kindCode = current.kind.code,
                ),
            )
        }
        val cleared = FocusTimerState(plannedMinutes = current.plannedMinutes, label = current.label)
        writeState(cleared)
        return cleared
    }

    suspend fun completeIfFinished(autoBreak: Boolean, mode: ReminderMode): FocusTimerState {
        val current = readState()
        if (!current.running || clock.millis() < current.endAtMillis) return current
        dao.insert(
            FocusSessionEntity(
                label = current.label.takeIf { it.isNotBlank() },
                startedAt = current.startedAtMillis,
                plannedMinutes = current.plannedMinutes,
                actualSeconds = current.plannedMinutes * 60,
                completed = true,
                kindCode = current.kind.code,
            ),
        )
        return if (autoBreak && current.kind == FocusKind.FOCUS) {
            start(plannedMinutes = 5, label = "Break", kind = FocusKind.BREAK, mode = mode)
        } else {
            val idle = FocusTimerState(plannedMinutes = current.plannedMinutes, label = current.label)
            writeState(idle)
            idle
        }
    }

    override suspend fun pendingReminders(): List<ScheduledReminder> {
        val st = readState()
        if (!st.running || st.endAtMillis <= 0L) return emptyList()
        val labelSuffix = if (st.label.isNotBlank()) " · ${st.label}" else ""
        return listOf(
            ScheduledReminder(
                key = reminderKey,
                triggerAtMillis = st.endAtMillis,
                mode = ReminderMode.NOTIFICATION,
                title = "${st.kind.label} complete",
                text = "${st.plannedMinutes}m$labelSuffix",
            ),
        )
    }

    override suspend fun onAction(id: Long, action: ReminderAction, snoozedUntilMillis: Long?) = Unit

    private fun scheduleCompletion(state: FocusTimerState, mode: ReminderMode) {
        val labelSuffix = if (state.label.isNotBlank()) " · ${state.label}" else ""
        scheduler.schedule(
            key = reminderKey,
            at = Instant.ofEpochMilli(state.endAtMillis),
            mode = mode,
            title = "${state.kind.label} complete",
            text = "${state.plannedMinutes}m$labelSuffix",
        )
    }

    private fun writeState(state: FocusTimerState) {
        prefs.edit()
            .putBoolean("running", state.running)
            .putLong("endAtMillis", state.endAtMillis)
            .putLong("startedAtMillis", state.startedAtMillis)
            .putInt("plannedMinutes", state.plannedMinutes)
            .putLong("pausedRemainingMs", state.pausedRemainingMs)
            .putString("label", state.label)
            .putString("kind", state.kind.code)
            .apply()
    }
}
