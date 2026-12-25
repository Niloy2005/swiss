package app.swiss.feature.habits.ui

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.swiss.core.cards.StoryCardRenderer
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.components.EmptyState
import app.swiss.core.designsystem.components.InkButton
import app.swiss.core.designsystem.components.InkButtonStyle
import app.swiss.core.designsystem.components.InkCard
import app.swiss.core.designsystem.components.InkScaffold
import app.swiss.core.designsystem.components.InkTextField
import app.swiss.core.designsystem.components.SwipeToDeleteRow
import app.swiss.core.designsystem.icons.SwissIcons
import app.swiss.feature.habits.data.HabitEntity
import app.swiss.feature.habits.data.HabitRepository
import app.swiss.feature.habits.domain.CheckKind
import app.swiss.feature.habits.domain.Streaks
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HabitsScreen(
    repository: HabitRepository,
    clock: Clock,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val habits by repository.observeActive().collectAsStateWithLifecycle(initialValue = emptyList())
    val allChecks by repository.observeAllChecks().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    val today = remember(clock) { LocalDate.now(clock) }
    val last7Days = remember(today) { (6L downTo 0L).map { today.minusDays(it) } }
    val checksByHabit = remember(allChecks) {
        allChecks.groupBy { it.habitId }.mapValues { (_, list) ->
            list.associate { LocalDate.ofEpochDay(it.epochDay) to CheckKind.fromCode(it.kindCode) }
        }
    }

    InkScaffold(
        title = "Habits",
        subtitle = "Tap dot to check · Long-press missed day to freeze (1/week)",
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
            if (habits.isEmpty()) {
                EmptyState(
                    icon = SwissIcons.Habits,
                    title = "No habits yet",
                    subtitle = "Build daily consistency with streaks and 1 weekly streak freeze.",
                    actionLabel = "Add habit",
                    onAction = onAdd,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(habits, key = { it.id }) { habit ->
                        val map = checksByHabit[habit.id].orEmpty()
                        val stats = remember(map, today) { Streaks.compute(map, today) }

                        SwipeToDeleteRow(onDelete = { scope.launch { repository.delete(habit.id) } }) {
                            InkCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onEdit(habit.id) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = habit.name,
                                            style = SwissTheme.typography.title,
                                            color = SwissTheme.colors.ink,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "${stats.current}-day streak · Best ${stats.best} · ${stats.weeklyRatePercent}% week",
                                            style = SwissTheme.typography.numeral,
                                            color = SwissTheme.colors.inkMuted,
                                        )
                                    }
                                    val cardColors = SwissTheme.colors
                                    Row {
                                        InkButton(
                                            text = "Card",
                                            style = InkButtonStyle.TEXT,
                                            onClick = {
                                                StoryCardRenderer.shareHabitStreak(
                                                    context = context,
                                                    colors = cardColors,
                                                    habitName = habit.name,
                                                    currentStreak = stats.current,
                                                    bestStreak = stats.best,
                                                    weeklyRatePercent = stats.weeklyRatePercent,
                                                    last7Kinds = last7Days.map { map[it] },
                                                )
                                            },
                                        )
                                        InkButton(
                                            text = "Text",
                                            style = InkButtonStyle.TEXT,
                                            onClick = {
                                                val shareText = "${habit.name} — ${stats.current}-day streak, best ${stats.best}. Tracked offline with Swiss."
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                                }
                                                context.startActivity(Intent.createChooser(intent, "Share streak"))
                                            },
                                        )
                                    }
                                }

                                Spacer(Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    last7Days.forEach { day ->
                                        val kind = map[day]
                                        val colors = SwissTheme.colors
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.US),
                                                style = SwissTheme.typography.label,
                                                color = if (day == today) colors.ink else colors.inkMuted,
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when (kind) {
                                                            CheckKind.DONE -> colors.inverseBg
                                                            CheckKind.FREEZE -> colors.hairline
                                                            null -> colors.surface
                                                        },
                                                    )
                                                    .border(
                                                        width = if (day == today) 1.5.dp else 1.dp,
                                                        color = if (kind != null || day == today) colors.ink else colors.hairline,
                                                        shape = CircleShape,
                                                    )
                                                    .combinedClickable(
                                                        onClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            scope.launch { repository.toggleDone(habit.id, day) }
                                                        },
                                                        onLongClick = {
                                                            scope.launch {
                                                                val ok = repository.applyFreeze(habit.id, day)
                                                                snackbarHostState.showSnackbar(
                                                                    if (ok) "Streak freeze applied" else "Freeze unavailable for this day",
                                                                )
                                                            }
                                                        },
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (kind == CheckKind.FREEZE) {
                                                    Text("F", style = SwissTheme.typography.label, color = colors.ink)
                                                }
                                            }
                                        }
                                    }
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
fun HabitEditScreen(
    habitId: Long?,
    repository: HabitRepository,
    clock: Clock,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var existing by remember { mutableStateOf<HabitEntity?>(null) }

    LaunchedEffect(habitId) {
        if (habitId != null) {
            existing = repository.getById(habitId)
            name = existing?.name.orEmpty()
        }
    }

    InkScaffold(
        title = if (habitId == null) "New Habit" else "Edit Habit",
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
                value = name,
                onValueChange = { name = it },
                label = "Habit name",
                placeholder = "e.g. Read 20 pages",
            )
            InkButton(
                text = "Save habit",
                enabled = name.isNotBlank(),
                onClick = {
                    scope.launch {
                        val base = existing ?: HabitEntity(name = "", createdAt = clock.millis())
                        repository.save(base.copy(name = name.trim()))
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
