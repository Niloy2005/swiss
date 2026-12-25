package app.swiss.feature.vault.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import app.swiss.core.security.Crypto
import app.swiss.core.security.EncryptedBlob
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject

@Entity(tableName = "vault_entries")
data class VaultEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val username: String? = null,
    val secretCipher: String,
    val iv: String,
    val tags: String = "",
    val createdAt: Long,
    val updatedAt: Long,
)

data class VaultSecret(
    val password: String = "",
    val url: String = "",
    val notes: String = "",
)

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_entries ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<VaultEntryEntity>>

    @Query("SELECT * FROM vault_entries WHERE id = :id")
    suspend fun getById(id: Long): VaultEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: VaultEntryEntity): Long

    @Update
    suspend fun update(entity: VaultEntryEntity)

    @Query("DELETE FROM vault_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}

/**
 * Intentionally does NOT implement SearchProvider and is excluded from JSON Backup.
 */
class VaultRepository(
    private val dao: VaultDao,
) {
    fun observeAll(): Flow<List<VaultEntryEntity>> = dao.observeAll()
    suspend fun getById(id: Long): VaultEntryEntity? = dao.getById(id)

    suspend fun save(
        id: Long?,
        title: String,
        username: String?,
        secret: VaultSecret,
        tags: List<String>,
        nowMillis: Long,
    ): Long {
        val json = JSONObject()
            .put("password", secret.password)
            .put("url", secret.url)
            .put("notes", secret.notes)
            .toString()
        val encrypted = Crypto.encrypt(json)
        val cleanTags = tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(",")
        val existing = if (id != null) dao.getById(id) else null
        val entity = VaultEntryEntity(
            id = id ?: 0L,
            title = title.trim(),
            username = username?.trim()?.takeIf { it.isNotEmpty() },
            secretCipher = encrypted.cipherBase64,
            iv = encrypted.ivBase64,
            tags = cleanTags,
            createdAt = existing?.createdAt ?: nowMillis,
            updatedAt = nowMillis,
        )
        return if (entity.id == 0L) dao.insert(entity) else {
            dao.update(entity)
            entity.id
        }
    }

    fun decryptSecret(entity: VaultEntryEntity): Result<VaultSecret> = runCatching {
        val plain = Crypto.decrypt(EncryptedBlob(entity.secretCipher, entity.iv))
        val obj = JSONObject(plain)
        VaultSecret(
            password = obj.optString("password", ""),
            url = obj.optString("url", ""),
            notes = obj.optString("notes", ""),
        )
    }

    suspend fun delete(id: Long) = dao.deleteById(id)
}
