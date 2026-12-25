package app.swiss.core.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MoodDao {
    @Query("SELECT * FROM moods WHERE epochDay BETWEEN :startDay AND :endDay ORDER BY epochDay ASC")
    fun observeRange(startDay: Long, endDay: Long): Flow<List<MoodEntity>>

    @Query("SELECT * FROM moods WHERE epochDay = :epochDay LIMIT 1")
    suspend fun getByDay(epochDay: Long): MoodEntity?

    @Query("SELECT * FROM moods ORDER BY epochDay DESC")
    suspend fun getAll(): List<MoodEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MoodEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<MoodEntity>)

    @Query("DELETE FROM moods WHERE epochDay = :epochDay")
    suspend fun deleteByDay(epochDay: Long)

    @Query("DELETE FROM moods")
    suspend fun deleteAll()
}
