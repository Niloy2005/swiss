package app.swiss.feature.tasks.ui

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.components.EmptyState
import app.swiss.core.designsystem.components.InkButton
import app.swiss.core.designsystem.components.InkButtonStyle
import app.swiss.core.designsystem.components.InkCard
import app.swiss.core.designsystem.components.InkChip
import app.swiss.core.designsystem.components.InkDateTimePickerDialog
import app.swiss.core.designsystem.components.InkScaffold
import app.swiss.core.designsystem.components.InkTextField
import app.swiss.core.designsystem.components.ReminderModePicker
import app.swiss.core.designsystem.components.SegmentedToggle
import app.swiss.core.designsystem.components.SwipeToDeleteRow
import app.swiss.core.designsystem.icons.SwissIcons
import app.swiss.core.notify.ReminderMode
import app.swiss.core.notify.ReminderPermissions
import app.swiss.core.settings.AppSettingsSnapshot
import app.swiss.core.time.DeadlinePresets
import app.swiss.feature.tasks.data.TaskEntity
import app.swiss.feature.tasks.data.TaskRepository
import app.swiss.feature.tasks.domain.TaskBucket
import app.swiss.feature.tasks.domain.TaskBucketInput
import app.swiss.feature.tasks.domain.TaskBuckets
import app.swiss.feature.tasks.domain.TaskPriority
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TasksScreen(
    repository: TaskRepository,
    clock: Clock,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val tasks by repository.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    val now = Instant.now(clock)
    val zone = ZoneId.systemDefault()

    val bucketed = remember(tasks, now) {
        tasks.groupBy {
            TaskBuckets.bucketOf(TaskBucketInput(it.done, it.dueAt), now, zone)
        }
    }

    var selectedBucket by remember { mutableStateOf(TaskBucket.TODAY) }
    var initializedBucket by remember { mutableStateOf(false) }
    LaunchedEffect(bucketed) {
        if (!initializedBucket && tasks.isNotEmpty()) {
            selectedBucket = if ((bucketed[TaskBucket.TODAY]?.size ?: 0) > 0) {
                TaskBucket.TODAY
            } else {
                TaskBucket.UPCOMING
            }
            initializedBucket = true
        }
    }

    val visibleTasks = remember(bucketed, selectedBucket) {
        bucketed[selectedBucket].orEmpty().sortedWith(
            compareByDescending<TaskEntity> { TaskPriority.fromCode(it.priorityCode).rank }
                .thenBy { it.dueAt ?: Long.MAX_VALUE }
                .thenBy { it.createdAt },
        )
    }

    InkScaffold(
        title = "Tasks",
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
            ) {
                SegmentedToggle(
                    options = TaskBucket.entries,
                    selected = selectedBucket,
                    labelOf = { b ->
                        val count = bucketed[b]?.size ?: 0
                        if (count > 0) "${b.label} ($count)" else b.label
                    },
                    onSelect = { selectedBucket = it },
                )
                Spacer(Modifier.height(14.dp))

                if (visibleTasks.isEmpty()) {
                    EmptyState(
                        icon = SwissIcons.Tasks,
                        title = "No ${selectedBucket.label.lowercase(Locale.US)} tasks",
                        subtitle = "Tap + Add to create a task with optional notification or alarm.",
                        actionLabel = "Add task",
                        onAction = onAdd,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(visibleTasks, key = { it.id }) { task ->
                            SwipeToDeleteRow(
                                onDelete = {
                                    scope.launch {
                                        repository.delete(task.id)
                                        val res = snackbarHostState.showSnackbar(
                                            message = "Deleted \"${task.title}\"",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short,
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            repository.save(task)
                                        }
                                    }
                                },
                            ) {
                                TaskRowCard(
                                    task = task,
                                    zone = zone,
                                    onToggleDone = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scope.launch { repository.setDone(task.id, !task.done) }
                                    },
                                    onClick = { onEdit(task.id) },
                                )
                            }
                        }
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun TaskRowCard(
    task: TaskEntity,
    zone: ZoneId,
    onToggleDone: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = SwissTheme.colors
    val priority = TaskPriority.fromCode(task.priorityCode)
    val boxFill by animateColorAsState(
        targetValue = if (task.done) colors.inverseBg else colors.surface,
        animationSpec = tween(120),
        label = "taskCheck",
    )

    InkCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(boxFill)
                    .border(1.5.dp, colors.ink, RoundedCornerShape(6.dp))
                    .clickable(onClick = onToggleDone),
                contentAlignment = Alignment.Center,
            ) {
                if (task.done) {
                    Icon(
                        imageVector = SwissIcons.Check,
                        contentDescription = "Done",
                        tint = colors.inverseInk,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = SwissTheme.typography.title.copy(
                        textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = if (task.done) colors.inkMuted else colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val due = task.dueAt
                if (due != null) {
                    val fmt = DateTimeFormatter.ofPattern("d MMM · HH:mm", Locale.US)
                    val dueText = Instant.ofEpochMilli(due).atZone(zone).format(fmt)
                    val mode = ReminderMode.fromCode(task.reminderModeCode)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (mode == ReminderMode.ALARM) "$dueText · Alarm" else dueText,
                        style = SwissTheme.typography.numeral,
                        color = colors.inkMuted,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(priority.rank) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(12.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (task.done) colors.hairline else colors.ink),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskEditScreen(
    taskId: Long?,
    repository: TaskRepository,
    settings: AppSettingsSnapshot,
    clock: Clock,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val zone = ZoneId.systemDefault()

    var loaded by remember { mutableStateOf(taskId == null) }
    var existing by remember { mutableStateOf<TaskEntity?>(null) }
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var dueAtMillis by remember { mutableStateOf<Long?>(null) }
    var reminderMode by remember { mutableStateOf(settings.defaultReminderMode) }
    var showDateTimePicker by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    LaunchedEffect(taskId) {
        if (taskId != null) {
            val found = repository.getById(taskId)
            existing = found
            if (found != null) {
                title = found.title
                notes = found.notes.orEmpty()
                priority = TaskPriority.fromCode(found.priorityCode)
                dueAtMillis = found.dueAt
                reminderMode = ReminderMode.fromCode(found.reminderModeCode)
            }
            loaded = true
        }
    }

    InkScaffold(
        title = if (taskId == null) "New Task" else "Edit Task",
        onBack = onBack,
    ) { innerPadding ->
        if (!loaded) return@InkScaffold
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            InkTextField(
                value = title,
                onValueChange = { title = it },
                label = "Title",
                placeholder = "What needs to be done?",
            )
            InkTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes",
                placeholder = "Optional details",
                singleLine = false,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "PRIORITY",
                    style = SwissTheme.typography.label,
                    color = SwissTheme.colors.inkMuted,
                )
                SegmentedToggle(
                    options = TaskPriority.entries,
                    selected = priority,
                    labelOf = { it.label },
                    onSelect = { priority = it },
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "DEADLINE",
                    style = SwissTheme.typography.label,
                    color = SwissTheme.colors.inkMuted,
                )
                val now = Instant.now(clock)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    InkChip("+1h", selected = false, onClick = {
                        dueAtMillis = DeadlinePresets.plusOneHour(now, zone).toEpochMilli()
                    })
                    InkChip("Tonight", selected = false, onClick = {
                        dueAtMillis = DeadlinePresets.tonight(now, zone).toEpochMilli()
                    })
                    InkChip("Tomorrow", selected = false, onClick = {
                        dueAtMillis = DeadlinePresets.tomorrowMorning(now, zone).toEpochMilli()
                    })
                    InkChip("Pick date & time", selected = false, onClick = {
                        showDateTimePicker = true
                    })
                    if (dueAtMillis != null) {
                        InkChip("Clear", selected = false, onClick = { dueAtMillis = null })
                    }
                }
                if (dueAtMillis != null) {
                    val fmt = DateTimeFormatter.ofPattern("EEE, d MMM · HH:mm", Locale.US)
                    Text(
                        text = "Due: ${Instant.ofEpochMilli(dueAtMillis!!).atZone(zone).format(fmt)}",
                        style = SwissTheme.typography.numeral,
                        color = SwissTheme.colors.ink,
                    )
                }
            }

            if (showDateTimePicker) {
                val initZdt = dueAtMillis?.let { Instant.ofEpochMilli(it).atZone(zone) }
                val defaultFutureTime = LocalTime.now(clock).plusMinutes(5).withSecond(0).withNano(0)
                InkDateTimePickerDialog(
                    initialDate = initZdt?.toLocalDate() ?: LocalDate.now(clock),
                    initialTime = initZdt?.toLocalTime() ?: defaultFutureTime,
                    onConfirm = { date, time ->
                        dueAtMillis = date.atTime(time).atZone(zone).toInstant().toEpochMilli()
                        showDateTimePicker = false
                    },
                    onDismiss = { showDateTimePicker = false },
                )
            }

            if (dueAtMillis != null) {
                ReminderModePicker(
                    selected = reminderMode,
                    onSelect = { mode ->
                        reminderMode = mode
                        if (mode != ReminderMode.NONE &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !ReminderPermissions.hasNotificationPermission(context)
                        ) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                )
                if (reminderMode != ReminderMode.NONE) {
                    val isFuture = dueAtMillis!! > clock.millis()
                    val previewFmt = remember { DateTimeFormatter.ofPattern("EEE, d MMM · hh:mm a", Locale.US) }
                    Text(
                        text = if (isFuture) {
                            "${reminderMode.label} will fire: ${Instant.ofEpochMilli(dueAtMillis!!).atZone(zone).format(previewFmt)}"
                        } else {
                            "Deadline is in the past — pick a future time for ${reminderMode.label.lowercase(Locale.US)}"
                        },
                        style = SwissTheme.typography.bodySmall,
                        color = if (isFuture) SwissTheme.colors.inkMuted else SwissTheme.colors.ink,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            InkButton(
                text = "Save task",
                enabled = title.isNotBlank(),
                onClick = {
                    if (dueAtMillis != null &&
                        reminderMode != ReminderMode.NONE &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !ReminderPermissions.hasNotificationPermission(context)
                    ) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    scope.launch {
                        val base = existing ?: TaskEntity(title = "", createdAt = clock.millis())
                        val dueChanged = base.dueAt != dueAtMillis
                        repository.save(
                            base.copy(
                                title = title.trim(),
                                notes = notes.trim().takeIf { it.isNotEmpty() },
                                priorityCode = priority.code,
                                dueAt = dueAtMillis,
                                snoozedUntil = if (dueChanged) null else base.snoozedUntil,
                                reminderModeCode = if (dueAtMillis != null) reminderMode.code else ReminderMode.NONE.code,
                            ),
                        )
                        val due = dueAtMillis
                        if (due != null && reminderMode != ReminderMode.NONE) {
                            val msg = if (due > clock.millis()) {
                                val fmt = DateTimeFormatter.ofPattern("d MMM · hh:mm a", Locale.US)
                                "${reminderMode.label} set for ${Instant.ofEpochMilli(due).atZone(zone).format(fmt)}"
                            } else {
                                "Saved · Deadline is in the past"
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
