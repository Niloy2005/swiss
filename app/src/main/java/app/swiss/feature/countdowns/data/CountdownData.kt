package app.swiss.feature.countdowns.data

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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "countdowns")
data class CountdownEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val epochDay: Long,
    val repeatYearly: Boolean = false,
    val pinned: Boolean = false,
    val createdAt: Long,
)

@Dao
interface CountdownDao {
    @Query("SELECT * FROM countdowns ORDER BY pinned DESC, epochDay ASC")
    fun observeAll(): Flow<List<CountdownEntity>>

    @Query("SELECT * FROM countdowns")
    suspend fun getAll(): List<CountdownEntity>

    @Query("SELECT * FROM countdowns WHERE id = :id")
    suspend fun getById(id: Long): CountdownEntity?

    @Query("SELECT * FROM countdowns WHERE title LIKE :pattern ESCAPE '\\' LIMIT :limit")
    suspend fun search(pattern: String, limit: Int): List<CountdownEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CountdownEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<CountdownEntity>)

    @Update
    suspend fun update(entity: CountdownEntity)

    @Query("DELETE FROM countdowns WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM countdowns")
    suspend fun deleteAll()
}

class CountdownRepository(
    private val dao: CountdownDao,
) : SearchProvider {

    fun observeAll(): Flow<List<CountdownEntity>> = dao.observeAll()
    suspend fun getById(id: Long): CountdownEntity? = dao.getById(id)

    suspend fun save(entity: CountdownEntity): Long =
        if (entity.id == 0L) dao.insert(entity) else {
            dao.update(entity)
            entity.id
        }

    suspend fun togglePin(id: Long) {
        val c = dao.getById(id) ?: return
        dao.update(c.copy(pinned = !c.pinned))
    }

    suspend fun delete(id: Long) = dao.deleteById(id)

    override suspend fun search(query: String, limit: Int): List<SearchHit> {
        val pattern = "%${GlobalSearch.escapeLike(query)}%"
        return dao.search(pattern, limit).map { c ->
            SearchHit(ToolId.COUNTDOWNS, c.title, if (c.repeatYearly) "Repeats yearly" else "Event", Route.CountdownEdit(c.id))
        }
    }
}
