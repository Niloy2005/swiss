package app.swiss.core.search

import app.swiss.core.navigation.Route
import app.swiss.feature.home.ToolId

data class SearchHit(
    val tool: ToolId,
    val title: String,
    val subtitle: String?,
    val route: Route,
)

interface SearchProvider {
    suspend fun search(query: String, limit: Int = 5): List<SearchHit>
}

class GlobalSearch(
    private val providers: () -> List<SearchProvider>,
) {
    suspend fun search(rawQuery: String, perToolLimit: Int = 5): List<SearchHit> {
        val trimmed = rawQuery.trim()
        if (trimmed.length < 2) return emptyList()
        val results = mutableListOf<SearchHit>()
        for (provider in providers()) {
            results += provider.search(trimmed, perToolLimit)
        }
        return results
    }

    companion object {
        fun escapeLike(query: String): String =
            query.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")
    }
}
