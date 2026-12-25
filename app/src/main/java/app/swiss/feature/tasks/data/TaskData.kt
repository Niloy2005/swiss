package app.swiss.feature.tasks.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import app.swiss.core.link.TaskSink
import app.swiss.core.navigation.Route
import app.swiss.core.notify.ReminderAction
import app.swiss.core.notify.ReminderKey
import app.swiss.core.notify.ReminderMode
import app.swiss.core.notify.ReminderScheduler
import app.swiss.core.notify.ReminderSource
import app.swiss.core.notify.ReminderSourceHandler
import app.swiss.core.notify.ScheduledReminder
import app.swiss.core.search.GlobalSearch
import app.swiss.core.search.SearchHit
import app.swiss.core.search.SearchProvider
import app.swiss.core.settings.Settings
import app.swiss.feature.home.ToolId
import app.swiss.feature.tasks.domain.TaskPriority
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.Instant

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val notes: String? = null,
    val priorityCode: String = TaskPriority.MEDIUM.code,
    val dueAt: Long? = null,
    val reminderModeCode: String = ReminderMode.NOTIFICATION.code,
    val done: Boolean = false,
    val doneAt: Long? = null,
    val snoozedUntil: Long? = null,
    val createdAt: Long,
)

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    suspend fun getAll(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE done = 0 AND (dueAt IS NOT NULL OR snoozedUntil IS NOT NULL)")
    suspend fun getPendingWithReminder(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE title LIKE :pattern ESCAPE '\\' OR notes LIKE :pattern ESCAPE '\\' ORDER BY done ASC, dueAt ASC LIMIT :limit")
    suspend fun search(pattern: String, limit: Int): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TaskEntity>)

    @Update
    suspend fun update(entity: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}

class TaskRepository(
    private val dao: TaskDao,
    private val scheduler: ReminderScheduler,
    private val settings: Settings,
    private val clock: Clock,
) : TaskSink, ReminderSourceHandler, SearchProvider {

    override val source: ReminderSource = ReminderSource.TASK

    fun observeAll(): Flow<List<TaskEntity>> = dao.observeAll()

    suspend fun getById(id: Long): TaskEntity? = dao.getById(id)

    suspend fun save(entity: TaskEntity): Long {
        val id = if (entity.id == 0L) dao.insert(entity) else {
            dao.update(entity)
            entity.id
        }
        val saved = entity.copy(id = id)
        syncReminder(saved)
        return id
    }

    suspend fun setDone(id: Long, done: Boolean) {
        val current = dao.getById(id) ?: return
        val updated = current.copy(
            done = done,
            doneAt = if (done) clock.millis() else null,
            snoozedUntil = if (done) null else current.snoozedUntil,
        )
        dao.update(updated)
        if (done) {
            scheduler.cancel(ReminderKey(ReminderSource.TASK, id))
        } else {
            syncReminder(updated)
        }
    }

    suspend fun delete(id: Long) {
        scheduler.cancel(ReminderKey(ReminderSource.TASK, id))
        dao.deleteById(id)
    }

    override suspend fun createTask(title: String, notes: String?, dueAt: Instant?): Long {
        val defaultMode = if (dueAt != null) settings.readSnapshot().defaultReminderMode else ReminderMode.NONE
        return save(
            TaskEntity(
                title = title.trim(),
                notes = notes?.takeIf { it.isNotBlank() },
                priorityCode = TaskPriority.MEDIUM.code,
                dueAt = dueAt?.toEpochMilli(),
                reminderModeCode = defaultMode.code,
                createdAt = clock.millis(),
            ),
        )
    }

    override suspend fun pendingReminders(): List<ScheduledReminder> =
        dao.getPendingWithReminder().mapNotNull { task ->
            val mode = ReminderMode.fromCode(task.reminderModeCode)
            val triggerAt = task.snoozedUntil ?: task.dueAt ?: return@mapNotNull null
            if (mode == ReminderMode.NONE) return@mapNotNull null
            ScheduledReminder(
                key = ReminderKey(ReminderSource.TASK, task.id),
                triggerAtMillis = triggerAt,
                mode = mode,
                title = task.title,
                text = task.notes.orEmpty().ifBlank { "Task reminder" },
            )
        }

    override suspend fun onAction(id: Long, action: ReminderAction, snoozedUntilMillis: Long?) {
        val task = dao.getById(id) ?: return
        when (action) {
            ReminderAction.DONE -> setDone(id, true)
            ReminderAction.SNOOZE -> {
                dao.update(task.copy(snoozedUntil = snoozedUntilMillis))
            }
            ReminderAction.DISMISS, ReminderAction.MISSED, ReminderAction.MARK_PAID -> Unit
        }
    }

    override suspend fun search(query: String, limit: Int): List<SearchHit> {
        val pattern = "%${GlobalSearch.escapeLike(query)}%"
        return dao.search(pattern, limit).map { task ->
            SearchHit(
                tool = ToolId.TASKS,
                title = task.title,
                subtitle = if (task.done) "Done" else task.notes,
                route = Route.TaskEdit(task.id),
            )
        }
    }

    private fun syncReminder(task: TaskEntity) {
        val key = ReminderKey(ReminderSource.TASK, task.id)
        val mode = ReminderMode.fromCode(task.reminderModeCode)
        val triggerAt = task.snoozedUntil ?: task.dueAt
        if (task.done || mode == ReminderMode.NONE || triggerAt == null || triggerAt <= clock.millis()) {
            scheduler.cancel(key)
        } else {
            scheduler.schedule(
                key = key,
                at = Instant.ofEpochMilli(triggerAt),
                mode = mode,
                title = task.title,
                text = task.notes.orEmpty().ifBlank { "Task reminder" },
            )
        }
    }
}
