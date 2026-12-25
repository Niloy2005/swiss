package app.swiss.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.components.InkCard
import app.swiss.core.designsystem.components.InkIconButton
import app.swiss.core.designsystem.components.InkScaffold
import app.swiss.core.designsystem.icons.SwissIcons
import app.swiss.core.settings.HomeLayout

@Composable
fun CustomizeHomeScreen(
    layout: HomeLayout,
    onLayoutChange: (HomeLayout) -> Unit,
    onBack: () -> Unit,
) {
    val colors = SwissTheme.colors
    var notice by remember { mutableStateOf<String?>(null) }

    InkScaffold(
        title = "Customize Home",
        subtitle = "Pin up to ${HomeLayout.MAX_PINNED} · Reorder · Hide",
        onBack = onBack,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (notice != null) {
                item(key = "notice") {
                    Text(
                        text = notice!!,
                        style = SwissTheme.typography.bodySmall,
                        color = colors.ink,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
            }

            itemsIndexed(
                items = layout.order,
                key = { _, id -> id.code },
            ) { index, toolId ->
                val descriptor = ToolRegistry.descriptorFor(toolId)
                val isPinned = toolId in layout.pinned
                val isHidden = toolId in layout.hidden

                InkCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = descriptor.icon,
                            contentDescription = null,
                            tint = if (isHidden) colors.inkMuted else colors.ink,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = descriptor.title,
                                style = SwissTheme.typography.title,
                                color = if (isHidden) colors.inkMuted else colors.ink,
                            )
                            Text(
                                text = when {
                                    isPinned -> "Pinned"
                                    isHidden -> "Hidden"
                                    else -> "Grid"
                                },
                                style = SwissTheme.typography.bodySmall,
                                color = colors.inkMuted,
                            )
                        }
                        InkIconButton(
                            icon = SwissIcons.Pin,
                            contentDescription = if (isPinned) "Unpin" else "Pin",
                            onClick = {
                                val (updated, ok) = layout.togglePin(toolId)
                                if (ok) {
                                    notice = null
                                    onLayoutChange(updated)
                                } else {
                                    notice = "Unpin one tool first (max ${HomeLayout.MAX_PINNED})."
                                }
                            },
                        )
                        InkIconButton(
                            icon = if (isHidden) SwissIcons.EyeOff else SwissIcons.Eye,
                            contentDescription = if (isHidden) "Show" else "Hide",
                            onClick = {
                                notice = null
                                onLayoutChange(layout.toggleHidden(toolId))
                            },
                        )
                        if (index > 0) {
                            InkIconButton(
                                icon = SwissIcons.ArrowUp,
                                contentDescription = "Move up",
                                onClick = { onLayoutChange(layout.move(toolId, -1)) },
                            )
                        }
                        if (index < layout.order.lastIndex) {
                            InkIconButton(
                                icon = SwissIcons.ArrowDown,
                                contentDescription = "Move down",
                                onClick = { onLayoutChange(layout.move(toolId, 1)) },
                            )
                        }
                    }
                }
            }
        }
    }
}
