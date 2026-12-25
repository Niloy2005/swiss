package app.swiss.feature.tally.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import app.swiss.core.navigation.Route
import app.swiss.core.search.GlobalSearch
import app.swiss.core.search.SearchHit
import app.swiss.core.search.SearchProvider
import app.swiss.feature.home.ToolId
import app.swiss.feature.tally.domain.TallyMath
import app.swiss.feature.tally.domain.TallyReset
import app.swiss.feature.tally.domain.TallyResetInput
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.LocalDate

@Entity(tableName = "tallies")
data class TallyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val count: Int = 0,
    val step: Int = 1,
    val target: Int? = null,
    val dailyReset: Boolean = false,
    val lastResetEpochDay: Long,
    val sortOrder: Int = 0,
    val createdAt: Long,
)

@Dao
interface TallyDao {
    @Query("SELECT * FROM tallies ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAll(): Flow<List<TallyEntity>>

    @Query("SELECT * FROM tallies")
    suspend fun getAll(): List<TallyEntity>

    @Query("SELECT * FROM tallies WHERE id = :id")
    suspend fun getById(id: Long): TallyEntity?

    @Query("SELECT * FROM tallies WHERE name LIKE :pattern ESCAPE '\\' ORDER BY sortOrder ASC LIMIT :limit")
    suspend fun search(pattern: String, limit: Int): List<TallyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TallyEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TallyEntity>)

    @Update
    suspend fun update(entity: TallyEntity)

    @Query("DELETE FROM tallies WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM tallies")
    suspend fun deleteAll()
}

class TallyRepository(
    private val dao: TallyDao,
    private val clock: Clock,
) : SearchProvider {

    fun observeAll(): Flow<List<TallyEntity>> = dao.observeAll()

    suspend fun getById(id: Long): TallyEntity? = dao.getById(id)

    suspend fun resolveDailyResets() {
        val today = LocalDate.now(clock).toEpochDay()
        for (entity in dao.getAll()) {
            val resolved = TallyReset.resolve(
                TallyResetInput(entity.count, entity.dailyReset, entity.lastResetEpochDay),
                today,
            )
            if (resolved.count != entity.count || resolved.lastResetEpochDay != entity.lastResetEpochDay) {
                dao.update(entity.copy(count = resolved.count, lastResetEpochDay = resolved.lastResetEpochDay))
            }
        }
    }

    suspend fun save(entity: TallyEntity): Long =
        if (entity.id == 0L) dao.insert(entity) else {
            dao.update(entity)
            entity.id
        }

    suspend fun increment(id: Long) {
        val e = dao.getById(id) ?: return
        val today = LocalDate.now(clock).toEpochDay()
        val resolved = TallyReset.resolve(TallyResetInput(e.count, e.dailyReset, e.lastResetEpochDay), today)
        val nextCount = TallyMath.increment(resolved.count, e.step)
        dao.update(e.copy(count = nextCount, lastResetEpochDay = resolved.lastResetEpochDay))
    }

    suspend fun decrement(id: Long) {
        val e = dao.getById(id) ?: return
        val today = LocalDate.now(clock).toEpochDay()
        val resolved = TallyReset.resolve(TallyResetInput(e.count, e.dailyReset, e.lastResetEpochDay), today)
        val nextCount = TallyMath.decrement(resolved.count, e.step)
        dao.update(e.copy(count = nextCount, lastResetEpochDay = resolved.lastResetEpochDay))
    }

    suspend fun resetCount(id: Long) {
        val e = dao.getById(id) ?: return
        dao.update(e.copy(count = 0, lastResetEpochDay = LocalDate.now(clock).toEpochDay()))
    }

    suspend fun delete(id: Long) = dao.deleteById(id)

    override suspend fun search(query: String, limit: Int): List<SearchHit> {
        val pattern = "%${GlobalSearch.escapeLike(query)}%"
        return dao.search(pattern, limit).map { t ->
            val sub = if (t.target != null && t.target > 0) "${t.count}/${t.target}" else "${t.count}"
            SearchHit(ToolId.TALLY, t.name, sub, Route.TallyEdit(t.id))
        }
    }
}
