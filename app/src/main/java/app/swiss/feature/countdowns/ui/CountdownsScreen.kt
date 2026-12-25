package app.swiss.feature.countdowns.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.components.EmptyState
import app.swiss.core.designsystem.components.InkButton
import app.swiss.core.designsystem.components.InkButtonStyle
import app.swiss.core.designsystem.components.InkCard
import app.swiss.core.designsystem.components.InkIconButton
import app.swiss.core.designsystem.components.InkScaffold
import app.swiss.core.designsystem.components.InkTextField
import app.swiss.core.designsystem.components.SwipeToDeleteRow
import app.swiss.core.designsystem.icons.SwissIcons
import app.swiss.core.link.TaskSink
import app.swiss.core.time.Recurrence
import app.swiss.feature.countdowns.data.CountdownEntity
import app.swiss.feature.countdowns.data.CountdownRepository
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun CountdownsScreen(
    repository: CountdownRepository,
    taskSink: TaskSink,
    clock: Clock,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val items by repository.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val today = remember(clock) { LocalDate.now(clock) }
    val fmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US) }

    val sorted = remember(items, today) {
        items.sortedWith(
            compareByDescending<CountdownEntity> { it.pinned }
                .thenBy { entity ->
                    val anchor = LocalDate.ofEpochDay(entity.epochDay)
                    val target = if (entity.repeatYearly) Recurrence.nextYearly(anchor, today) else anchor
                    target.toEpochDay()
                },
        )
    }

    InkScaffold(
        title = "Countdowns",
        onBack = onBack,
        floatingAction = {
            InkButton(text = "+ Add", onClick = onAdd, style = InkButtonStyle.FILLED)
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (sorted.isEmpty()) {
                EmptyState(
                    icon = SwissIcons.Countdowns,
                    title = "No countdowns",
                    subtitle = "Track days until trips, exams, or birthdays with leap-year safe repeats.",
                    actionLabel = "Add countdown",
                    onAction = onAdd,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(sorted, key = { it.id }) { entity ->
                        val anchor = LocalDate.ofEpochDay(entity.epochDay)
                        val target = if (entity.repeatYearly) Recurrence.nextYearly(anchor, today) else anchor
                        val days = ChronoUnit.DAYS.between(today, target)
                        val daysLabel = when {
                            days == 0L -> "Today"
                            days == 1L -> "Tomorrow"
                            days > 1L -> "$days days"
                            else -> "${-days}d ago"
                        }

                        SwipeToDeleteRow(onDelete = { scope.launch { repository.delete(entity.id) } }) {
                            InkCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onEdit(entity.id) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entity.title,
                                            style = SwissTheme.typography.title,
                                            color = SwissTheme.colors.ink,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "${target.format(fmt)}${if (entity.repeatYearly) " · Yearly" else ""}",
                                            style = SwissTheme.typography.bodySmall,
                                            color = SwissTheme.colors.inkMuted,
                                        )
                                    }
                                    Text(
                                        text = daysLabel,
                                        style = SwissTheme.typography.headline,
                                        color = SwissTheme.colors.ink,
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    InkIconButton(
                                        icon = SwissIcons.Pin,
                                        contentDescription = if (entity.pinned) "Unpin" else "Pin",
                                        onClick = { scope.launch { repository.togglePin(entity.id) } },
                                    )
                                    InkButton(
                                        text = "Share",
                                        style = InkButtonStyle.TEXT,
                                        onClick = {
                                            val text = "$daysLabel until ${entity.title} (${target.format(fmt)})"
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, text)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Share countdown"))
                                        },
                                    )
                                    InkButton(
                                        text = "Send to Tasks",
                                        style = InkButtonStyle.TEXT,
                                        onClick = {
                                            scope.launch {
                                                val due = target.atTime(LocalTime.of(9, 0))
                                                    .atZone(ZoneId.systemDefault())
                                                    .toInstant()
                                                taskSink.createTask(entity.title, null, due)
                                                snackbarHostState.showSnackbar("Added to Tasks")
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
fun CountdownEditScreen(
    countdownId: Long?,
    repository: CountdownRepository,
    clock: Clock,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val colors = SwissTheme.colors
    var existing by remember { mutableStateOf<CountdownEntity?>(null) }
    var title by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(LocalDate.now(clock).plusDays(7).toString()) }
    var repeatYearly by remember { mutableStateOf(false) }

    LaunchedEffect(countdownId) {
        if (countdownId != null) {
            existing = repository.getById(countdownId)
            existing?.let {
                title = it.title
                dateText = LocalDate.ofEpochDay(it.epochDay).toString()
                repeatYearly = it.repeatYearly
            }
        }
    }

    val parsedDate = remember(dateText) { runCatching { LocalDate.parse(dateText.trim()) }.getOrNull() }

    InkScaffold(
        title = if (countdownId == null) "New Countdown" else "Edit Countdown",
        onBack = onBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            InkTextField(
                value = title,
                onValueChange = { title = it },
                label = "Event title",
                placeholder = "e.g. Trip, Birthday, Exam",
            )
            InkTextField(
                value = dateText,
                onValueChange = { dateText = it },
                label = "Date (YYYY-MM-DD)",
                placeholder = "2027-03-10",
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Repeat yearly", style = SwissTheme.typography.title, color = colors.ink)
                    Text("Feb 29 clamps safely to Feb 28 in non-leap years", style = SwissTheme.typography.bodySmall, color = colors.inkMuted)
                }
                Switch(
                    checked = repeatYearly,
                    onCheckedChange = { repeatYearly = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.inverseInk,
                        checkedTrackColor = colors.inverseBg,
                        uncheckedThumbColor = colors.inkMuted,
                        uncheckedTrackColor = colors.background,
                        uncheckedBorderColor = colors.hairline,
                    ),
                )
            }
            InkButton(
                text = "Save countdown",
                enabled = title.isNotBlank() && parsedDate != null,
                onClick = {
                    val date = parsedDate ?: return@InkButton
                    scope.launch {
                        val base = existing ?: CountdownEntity(
                            title = "",
                            epochDay = date.toEpochDay(),
                            createdAt = clock.millis(),
                        )
                        repository.save(
                            base.copy(
                                title = title.trim(),
                                epochDay = date.toEpochDay(),
                                repeatYearly = repeatYearly,
                            ),
                        )
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
