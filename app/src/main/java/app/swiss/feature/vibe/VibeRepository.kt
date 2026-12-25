package app.swiss.feature.vibe

import app.swiss.core.data.Mood
import app.swiss.core.data.MoodDao
import app.swiss.core.data.MoodEntity
import app.swiss.core.navigation.Route
import app.swiss.core.search.SearchHit
import app.swiss.core.search.SearchProvider
import app.swiss.feature.home.ToolId
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class VibeRepository(
    private val dao: MoodDao,
    private val clock: Clock,
) : SearchProvider {

    fun observeLastSevenDays(): Flow<List<MoodEntity>> {
        val today = LocalDate.now(clock).toEpochDay()
        return dao.observeRange(today - 6L, today)
    }

    suspend fun toggleToday(mood: Mood) {
        val today = LocalDate.now(clock).toEpochDay()
        val existing = dao.getAll().firstOrNull { it.epochDay == today }
        if (existing?.moodCode == mood.code) {
            dao.deleteByDay(today)
        } else {
            dao.upsert(MoodEntity(epochDay = today, moodCode = mood.code, updatedAt = clock.millis()))
        }
    }

    override suspend fun search(query: String, limit: Int): List<SearchHit> {
        val q = query.lowercase(Locale.US)
        val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.US)
        return dao.getAll()
            .filter { entity ->
                val label = Mood.fromCode(entity.moodCode).label.lowercase(Locale.US)
                label.contains(q) || "mood".contains(q)
            }
            .take(limit)
            .map { entity ->
                val dateStr = LocalDate.ofEpochDay(entity.epochDay).format(fmt)
                SearchHit(
                    tool = ToolId.HABITS,
                    title = "Mood · ${Mood.fromCode(entity.moodCode).label} · $dateStr",
                    subtitle = "Daily Vibe",
                    route = Route.Home,
                )
            }
    }
}
