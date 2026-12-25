package app.swiss.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.components.EmptyState
import app.swiss.core.designsystem.components.InkCard
import app.swiss.core.designsystem.components.InkScaffold
import app.swiss.core.designsystem.components.InkTextField
import app.swiss.core.designsystem.components.SectionHeader
import app.swiss.core.designsystem.icons.SwissIcons
import app.swiss.core.navigation.Route
import app.swiss.core.search.GlobalSearch
import app.swiss.core.search.SearchHit
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    globalSearch: GlobalSearch,
    onNavigate: (Route) -> Unit,
    onBack: () -> Unit,
) {
    val colors = SwissTheme.colors
    var query by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<SearchHit>>(emptyList()) }

    LaunchedEffect(query) {
        if (query.trim().length < 2) {
            hits = emptyList()
            return@LaunchedEffect
        }
        delay(150L)
        hits = globalSearch.search(query)
    }

    val grouped = remember(hits) { hits.groupBy { it.tool } }

    InkScaffold(
        title = "Search",
        subtitle = "Searches all tools · Secure Vault excluded",
        onBack = onBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
        ) {
            InkTextField(
                value = query,
                onValueChange = { query = it },
                label = "Query",
                placeholder = "Type at least 2 characters…",
            )
            Spacer(Modifier.height(14.dp))

            if (query.trim().length < 2) {
                EmptyState(
                    icon = SwissIcons.Search,
                    title = "Cross-tool search",
                    subtitle = "Find tasks, notes, spend, splits, subscriptions, habits, countdowns, and QR history.",
                )
            } else if (hits.isEmpty()) {
                EmptyState(
                    icon = SwissIcons.Search,
                    title = "No matches",
                    subtitle = "Try a shorter keyword.",
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    grouped.forEach { (tool, toolHits) ->
                        item(key = "hdr_${tool.code}") {
                            SectionHeader(title = tool.title)
                        }
                        items(toolHits) { hit ->
                            InkCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onNavigate(hit.route) },
                            ) {
                                Text(hit.title, style = SwissTheme.typography.title, color = colors.ink)
                                if (!hit.subtitle.isNullOrBlank()) {
                                    Text(hit.subtitle, style = SwissTheme.typography.bodySmall, color = colors.inkMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
