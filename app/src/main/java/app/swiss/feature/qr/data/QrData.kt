package app.swiss.feature.qr.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import app.swiss.core.navigation.Route
import app.swiss.core.search.GlobalSearch
import app.swiss.core.search.SearchHit
import app.swiss.core.search.SearchProvider
import app.swiss.feature.home.ToolId
import app.swiss.feature.qr.domain.QrType
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "qr_history")
data class QrHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val typeCode: String,
    val payload: String,
    val label: String? = null,
    val createdAt: Long,
)

@Dao
interface QrDao {
    @Query("SELECT * FROM qr_history ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<QrHistoryEntity>>

    @Query("SELECT * FROM qr_history")
    suspend fun getAll(): List<QrHistoryEntity>

    @Query("SELECT * FROM qr_history WHERE payload LIKE :pattern ESCAPE '\\' OR label LIKE :pattern ESCAPE '\\' ORDER BY createdAt DESC LIMIT :limit")
    suspend fun search(pattern: String, limit: Int): List<QrHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: QrHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<QrHistoryEntity>)

    @Query("DELETE FROM qr_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM qr_history")
    suspend fun deleteAll()
}

class QrRepository(
    private val dao: QrDao,
) : SearchProvider {

    fun observeAll(): Flow<List<QrHistoryEntity>> = dao.observeAll()

    suspend fun save(type: QrType, payload: String, label: String?, nowMillis: Long): Long =
        dao.insert(
            QrHistoryEntity(
                typeCode = type.code,
                payload = payload,
                label = label?.takeIf { it.isNotBlank() },
                createdAt = nowMillis,
            ),
        )

    suspend fun delete(id: Long) = dao.deleteById(id)

    override suspend fun search(query: String, limit: Int): List<SearchHit> {
        val pattern = "%${GlobalSearch.escapeLike(query)}%"
        return dao.search(pattern, limit).map { q ->
            SearchHit(
                tool = ToolId.QR,
                title = q.label ?: q.payload,
                subtitle = QrType.fromCode(q.typeCode).label,
                route = Route.Qr,
            )
        }
    }
}
