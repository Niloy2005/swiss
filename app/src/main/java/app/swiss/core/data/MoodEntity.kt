package app.swiss.core.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class Mood(val code: String, val label: String) {
    LOCKED_IN("locked_in", "Locked in"),
    CHILL("chill", "Chill"),
    TIRED("tired", "Tired"),
    STRESSED("stressed", "Stressed");

    companion object {
        fun fromCode(code: String): Mood =
            entries.firstOrNull { it.code == code } ?: CHILL
    }
}

@Entity(tableName = "moods")
data class MoodEntity(
    @PrimaryKey val epochDay: Long,
    val moodCode: String,
    val updatedAt: Long,
)
