package app.swiss.core.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.notify.ReminderMode

@Composable
fun ReminderModePicker(
    selected: ReminderMode,
    onSelect: (ReminderMode) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Reminder",
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label.uppercase(),
            style = SwissTheme.typography.label,
            color = SwissTheme.colors.inkMuted,
        )
        Spacer(Modifier.height(8.dp))
        SegmentedToggle(
            options = ReminderMode.entries,
            selected = selected,
            labelOf = { it.label },
            onSelect = onSelect,
        )
    }
}
