package app.swiss.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import app.swiss.core.designsystem.components.EmptyState
import app.swiss.core.designsystem.components.InkScaffold

@Composable
fun PlaceholderToolScreen(
    title: String,
    icon: ImageVector,
    message: String,
    onBack: () -> Unit,
) {
    InkScaffold(
        title = title,
        onBack = onBack,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center,
        ) {
            EmptyState(
                icon = icon,
                title = title,
                subtitle = message,
            )
        }
    }
}
