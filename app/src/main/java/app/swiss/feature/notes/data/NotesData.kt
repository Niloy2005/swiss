package app.swiss.feature.notes.data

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
import app.swiss.feature.home.ToolId
import kotlinx.coroutines.flow.Flow

enum class NoteType(val code: String, val label: String) {
    NOTE("note", "Note"),
    CHECKLIST("checklist", "Checklist");

    companion object {
        fun fromCode(code: String?): NoteType =
            entries.firstOrNull { it.code == code } ?: NOTE
    }
}

enum class NoteTint(val code: String, val label: String) {
    NONE("none", "Default"),
    SAND("sand", "Sand"),
    SAGE("sage", "Sage"),
    SKY("sky", "Sky"),
    ROSE("rose", "Rose");

    companion object {
        fun fromCode(code: String?): NoteTint =
            entries.firstOrNull { it.code == code } ?: NONE
    }
}

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String = "",
    val body: String = "",
    val typeCode: String = NoteType.NOTE.code,
    val tintCode: String = NoteTint.NONE.code,
    val pinned: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "checklist_items",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("noteId")],
)
data class ChecklistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val noteId: Long,
    val text: String,
    val checked: Boolean = false,
    val sortOrder: Int = 0,
)

@Dao
interface NotesDao {
    @Query("SELECT * FROM notes ORDER BY pinned DESC, updatedAt DESC")
    fun observeAllNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes")
    suspend fun getAllNotes(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getNoteById(id: Long): NoteEntity?

    @Query("SELECT * FROM checklist_items ORDER BY sortOrder ASC, id ASC")
    fun observeAllChecklistItems(): Flow<List<ChecklistItemEntity>>

    @Query("SELECT * FROM checklist_items WHERE noteId = :noteId ORDER BY sortOrder ASC, id ASC")
    fun observeChecklistItems(noteId: Long): Flow<List<ChecklistItemEntity>>

    @Query("SELECT * FROM checklist_items WHERE noteId = :noteId ORDER BY sortOrder ASC, id ASC")
    suspend fun getChecklistItems(noteId: Long): List<ChecklistItemEntity>

    @Query("SELECT * FROM checklist_items")
    suspend fun getAllChecklistItems(): List<ChecklistItemEntity>

    @Query("SELECT * FROM notes WHERE title LIKE :pattern ESCAPE '\\' OR body LIKE :pattern ESCAPE '\\' ORDER BY updatedAt DESC LIMIT :limit")
    suspend fun searchNotes(pattern: String, limit: Int): List<NoteEntity>

    @Query("SELECT DISTINCT n.* FROM notes n INNER JOIN checklist_items c ON n.id = c.noteId WHERE c.text LIKE :pattern ESCAPE '\\' LIMIT :limit")
    suspend fun searchByChecklist(pattern: String, limit: Int): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(entity: NoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotes(entities: List<NoteEntity>)

    @Update
    suspend fun updateNote(entity: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistItems(items: List<ChecklistItemEntity>)

    @Query("DELETE FROM checklist_items WHERE noteId = :noteId")
    suspend fun deleteChecklistItemsForNote(noteId: Long)

    @Query("DELETE FROM checklist_items")
    suspend fun deleteAllChecklistItems()

    @Query("DELETE FROM notes")
    suspend fun deleteAllNotes()
}

class NotesRepository(
    private val dao: NotesDao,
) : SearchProvider {

    fun observeAllNotes(): Flow<List<NoteEntity>> = dao.observeAllNotes()
    fun observeAllChecklistItems(): Flow<List<ChecklistItemEntity>> = dao.observeAllChecklistItems()
    fun observeChecklistItems(noteId: Long): Flow<List<ChecklistItemEntity>> = dao.observeChecklistItems(noteId)

    suspend fun getNoteById(id: Long): NoteEntity? = dao.getNoteById(id)
    suspend fun getChecklistItems(noteId: Long): List<ChecklistItemEntity> = dao.getChecklistItems(noteId)

    suspend fun saveNote(entity: NoteEntity, checklistItems: List<ChecklistItemEntity>? = null): Long {
        val noteId = if (entity.id == 0L) {
            dao.insertNote(entity)
        } else {
            dao.updateNote(entity)
            entity.id
        }
        if (checklistItems != null) {
            dao.deleteChecklistItemsForNote(noteId)
            dao.insertChecklistItems(
                checklistItems.mapIndexed { idx, item ->
                    item.copy(id = 0L, noteId = noteId, sortOrder = idx)
                },
            )
        }
        return noteId
    }

    suspend fun duplicate(noteId: Long, nowMillis: Long): Long? {
        val note = dao.getNoteById(noteId) ?: return null
        val items = dao.getChecklistItems(noteId)
        val newTitle = if (note.title.isNotBlank()) "${note.title} (Copy)" else ""
        return saveNote(
            note.copy(id = 0L, title = newTitle, pinned = false, createdAt = nowMillis, updatedAt = nowMillis),
            items,
        )
    }

    suspend fun delete(noteId: Long) = dao.deleteNoteById(noteId)

    override suspend fun search(query: String, limit: Int): List<SearchHit> {
        val pattern = "%${GlobalSearch.escapeLike(query)}%"
        val direct = dao.searchNotes(pattern, limit)
        val byItem = dao.searchByChecklist(pattern, limit)
        val merged = (direct + byItem).distinctBy { it.id }.take(limit)
        return merged.map { n ->
            SearchHit(
                tool = ToolId.NOTES,
                title = n.title.ifBlank { n.body.lineSequence().firstOrNull().orEmpty().ifBlank { "Untitled note" } },
                subtitle = NoteType.fromCode(n.typeCode).label,
                route = Route.NoteEdit(n.id, NoteType.fromCode(n.typeCode) == NoteType.CHECKLIST),
            )
        }
    }
}
