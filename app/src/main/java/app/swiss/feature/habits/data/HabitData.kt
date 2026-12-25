package app.swiss.feature.habits.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import app.swiss.core.navigation.Route
import app.swiss.core.search.GlobalSearch
import app.swiss.core.search.SearchHit
import app.swiss.core.search.SearchProvider
import app.swiss.feature.habits.domain.CheckKind
import app.swiss.feature.habits.domain.Streaks
import app.swiss.feature.home.ToolId
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.LocalDate

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long,
    val archived: Boolean = false,
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "habit_checks",
    primaryKeys = ["habitId", "epochDay"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("habitId")],
)
data class HabitCheckEntity(
    val habitId: Long,
    val epochDay: Long,
    val kindCode: String = CheckKind.DONE.code,
)

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE archived = 0 ORDER BY sortOrder ASC, createdAt ASC")
    fun observeActive(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits")
    suspend fun getAllHabits(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun getById(id: Long): HabitEntity?

    @Query("SELECT * FROM habit_checks")
    fun observeAllChecks(): Flow<List<HabitCheckEntity>>

    @Query("SELECT * FROM habit_checks")
    suspend fun getAllChecks(): List<HabitCheckEntity>

    @Query("SELECT * FROM habit_checks WHERE habitId = :habitId")
    suspend fun getChecksForHabit(habitId: Long): List<HabitCheckEntity>

    @Query("SELECT * FROM habits WHERE archived = 0 AND name LIKE :pattern ESCAPE '\\' LIMIT :limit")
    suspend fun search(pattern: String, limit: Int): List<HabitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(entity: HabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(entities: List<HabitEntity>)

    @Update
    suspend fun updateHabit(entity: HabitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheck(entity: HabitCheckEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecks(entities: List<HabitCheckEntity>)

    @Query("DELETE FROM habit_checks WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun deleteCheck(habitId: Long, epochDay: Long)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabitById(id: Long)

    @Query("DELETE FROM habit_checks")
    suspend fun deleteAllChecks()

    @Query("DELETE FROM habits")
    suspend fun deleteAllHabits()
}

class HabitRepository(
    private val dao: HabitDao,
    private val clock: Clock,
) : SearchProvider {

    fun observeActive(): Flow<List<HabitEntity>> = dao.observeActive()
    fun observeAllChecks(): Flow<List<HabitCheckEntity>> = dao.observeAllChecks()

    suspend fun getById(id: Long): HabitEntity? = dao.getById(id)

    suspend fun save(entity: HabitEntity): Long =
        if (entity.id == 0L) dao.insertHabit(entity) else {
            dao.updateHabit(entity)
            entity.id
        }

    suspend fun toggleDone(habitId: Long, day: LocalDate) {
        val existing = dao.getChecksForHabit(habitId).firstOrNull { it.epochDay == day.toEpochDay() }
        if (existing != null && existing.kindCode == CheckKind.DONE.code) {
            dao.deleteCheck(habitId, day.toEpochDay())
        } else {
            dao.upsertCheck(HabitCheckEntity(habitId, day.toEpochDay(), CheckKind.DONE.code))
        }
    }

    suspend fun applyFreeze(habitId: Long, day: LocalDate): Boolean {
        val checks = dao.getChecksForHabit(habitId).associate {
            LocalDate.ofEpochDay(it.epochDay) to CheckKind.fromCode(it.kindCode)
        }
        val today = LocalDate.now(clock)
        if (!Streaks.canApplyFreeze(checks, day, today)) return false
        dao.upsertCheck(HabitCheckEntity(habitId, day.toEpochDay(), CheckKind.FREEZE.code))
        return true
    }

    suspend fun archive(id: Long) {
        val h = dao.getById(id) ?: return
        dao.updateHabit(h.copy(archived = true))
    }

    suspend fun delete(id: Long) = dao.deleteHabitById(id)

    override suspend fun search(query: String, limit: Int): List<SearchHit> {
        val pattern = "%${GlobalSearch.escapeLike(query)}%"
        return dao.search(pattern, limit).map { h ->
            SearchHit(ToolId.HABITS, h.name, "Habit", Route.Habits)
        }
    }
}
