package app.swiss.feature.home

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.swiss.AppContainer
import app.swiss.core.cards.StoryCardRenderer
import app.swiss.core.data.Mood
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.components.InkButton
import app.swiss.core.designsystem.components.InkButtonStyle
import app.swiss.core.designsystem.components.InkCard
import app.swiss.core.designsystem.components.InkChip
import app.swiss.core.designsystem.components.InkIconButton
import app.swiss.core.designsystem.components.InkScaffold
import app.swiss.core.designsystem.components.SectionHeader
import app.swiss.core.designsystem.icons.SwissIcons
import app.swiss.core.money.MoneyFormatter
import app.swiss.core.navigation.Route
import app.swiss.core.settings.AppSettingsSnapshot
import app.swiss.core.time.Recurrence
import app.swiss.feature.habits.domain.CheckKind
import app.swiss.feature.spend.domain.SpendKind
import app.swiss.feature.tasks.domain.TaskBucket
import app.swiss.feature.tasks.domain.TaskBucketInput
import app.swiss.feature.tasks.domain.TaskBuckets
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    container: AppContainer,
    settings: AppSettingsSnapshot,
    onNavigate: (Route) -> Unit,
) {
    val colors = SwissTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clock = container.clock
    val zone = ZoneId.systemDefault()
    val today = remember(clock) { LocalDate.now(clock) }
    val todayLabel = remember(today) {
        today.format(DateTimeFormatter.ofPattern("EEEE · d MMM", Locale.US)).uppercase(Locale.US)
    }

    // Live data for Home subtitles + Daily Vibe (remember Flow instances so recompositions don't restart collection)
    val dayStart = remember(today) { today.atStartOfDay(zone).toInstant().toEpochMilli() }
    val moodsFlow = remember(container, today) { container.vibeRepository.observeLastSevenDays() }
    val tasksFlow = remember(container) { container.taskRepository.observeAll() }
    val habitsFlow = remember(container) { container.habitRepository.observeActive() }
    val habitChecksFlow = remember(container) { container.habitRepository.observeAllChecks() }
    val focusSecFlow = remember(container, dayStart) { container.focusRepository.observeTodayFocusSeconds(dayStart) }
    val countdownsFlow = remember(container) { container.countdownRepository.observeAll() }
    val txnsFlow = remember(container) { container.spendRepository.observeTransactions() }
    val splitGroupsFlow = remember(container) { container.splitRepository.observeGroups() }
    val subsFlow = remember(container) { container.subscriptionRepository.observeAll() }
    val notesFlow = remember(container) { container.notesRepository.observeAllNotes() }
    val talliesFlow = remember(container) { container.tallyRepository.observeAll() }

    val moods by moodsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val tasks by tasksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val habits by habitsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val habitChecks by habitChecksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val focusSec by focusSecFlow.collectAsStateWithLifecycle(initialValue = 0)
    val countdowns by countdownsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val txns by txnsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val splitGroups by splitGroupsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val subs by subsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val notes by notesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val tallies by talliesFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val subtitles = remember(tasks, habits, habitChecks, focusSec, countdowns, txns, splitGroups, subs, notes, tallies, settings) {
        val now = Instant.now(clock)
        val todayTasks = tasks.count { TaskBuckets.bucketOf(TaskBucketInput(it.done, it.dueAt), now, zone) == TaskBucket.TODAY }
        val overdueTasks = tasks.count { TaskBuckets.bucketOf(TaskBucketInput(it.done, it.dueAt), now, zone) == TaskBucket.OVERDUE }
        val tasksSub = when {
            overdueTasks > 0 -> "$todayTasks today · $overdueTasks overdue"
            todayTasks > 0 -> "$todayTasks due today"
            else -> "All clear"
        }

        val doneHabitsToday = habitChecks.count { it.epochDay == today.toEpochDay() && it.kindCode == CheckKind.DONE.code }
        val habitsSub = "${doneHabitsToday}/${habits.size} done today"
        val focusSub = "${focusSec / 60}m of ${settings.focusDailyGoalMinutes}m today"

        val nearestCountdown = countdowns.minByOrNull { c ->
            val anchor = LocalDate.ofEpochDay(c.epochDay)
            val target = if (c.repeatYearly) Recurrence.nextYearly(anchor, today) else anchor
            ChronoUnit.DAYS.between(today, target).let { if (it < 0) Long.MAX_VALUE else it }
        }
        val countdownSub = if (nearestCountdown != null) {
            val anchor = LocalDate.ofEpochDay(nearestCountdown.epochDay)
            val target = if (nearestCountdown.repeatYearly) Recurrence.nextYearly(anchor, today) else anchor
            val d = ChronoUnit.DAYS.between(today, target)
            "${nearestCountdown.title} · ${if (d == 0L) "Today" else "${d}d"}"
        } else "No events"

        val thisMonth = YearMonth.from(today)
        val spentMonth = txns.filter {
            SpendKind.fromCode(it.kindCode) == SpendKind.EXPENSE &&
                YearMonth.from(Instant.ofEpochMilli(it.occurredAt).atZone(zone).toLocalDate()) == thisMonth
        }.sumOf { it.amountMinor }
        val spendSub = "${MoneyFormatter.format(spentMonth, settings.currency, settings.hideAmounts)} this month"

        val nextSub = subs.filter { it.active }.minByOrNull { it.nextDueEpochDay }
        val subsSub = if (nextSub != null) {
            val d = ChronoUnit.DAYS.between(today, LocalDate.ofEpochDay(nextSub.nextDueEpochDay))
            "Next: ${nextSub.name} · ${if (d <= 0) "due" else "in ${d}d"}"
        } else "No active bills"

        val tallySub = when {
            tallies.isEmpty() -> "0 counters"
            tallies.size == 1 -> {
                val t = tallies.first()
                if (t.target != null && t.target > 0) "${t.name} · ${t.count}/${t.target}" else "${t.name} · ${t.count}"
            }
            else -> {
                val top = tallies.first()
                if (top.target != null && top.target > 0) "${top.name} · ${top.count}/${top.target}" else "${tallies.size} counters"
            }
        }

        mapOf(
            ToolId.TASKS to tasksSub,
            ToolId.HABITS to habitsSub,
            ToolId.FOCUS to focusSub,
            ToolId.COUNTDOWNS to countdownSub,
            ToolId.SPEND to spendSub,
            ToolId.SPLIT to "${splitGroups.size} groups",
            ToolId.SUBSCRIPTIONS to subsSub,
            ToolId.NOTES to "${notes.size} notes",
            ToolId.TALLY to tallySub,
        )
    }

    val moodsByDay = remember(moods) { moods.associateBy { it.epochDay } }
    val todayMood = moodsByDay[today.toEpochDay()]?.let { Mood.fromCode(it.moodCode) }
    var inspectedDotText by remember { mutableStateOf<String?>(null) }

    val pinnedTools = remember(settings.homeLayout) { settings.homeLayout.visiblePinned() }
    val unpinnedTools = remember(settings.homeLayout) { settings.homeLayout.visibleUnpinned() }
    val toolRows = remember(unpinnedTools) { unpinnedTools.chunked(2) }

    InkScaffold(
        title = "Swiss",
        subtitle = todayLabel,
        actions = {
            InkIconButton(
                icon = SwissIcons.Search,
                contentDescription = "Search",
                onClick = { onNavigate(Route.Search) },
            )
            InkIconButton(
                icon = SwissIcons.Settings,
                contentDescription = "Settings",
                onClick = { onNavigate(Route.Settings) },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item(key = "search_bar") {
                InkCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigate(Route.Search) },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = SwissIcons.Search,
                            contentDescription = null,
                            tint = colors.inkMuted,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Search across tools…",
                            style = SwissTheme.typography.body,
                            color = colors.inkMuted,
                        )
                    }
                }
            }

            item(key = "daily_vibe") {
                InkCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("HOW'S TODAY?", style = SwissTheme.typography.label, color = colors.inkMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            (6L downTo 0L).forEach { offset ->
                                val d = today.minusDays(offset)
                                val entry = moodsByDay[d.toEpochDay()]
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.US)
                                            inspectedDotText = if (entry != null) {
                                                "${d.format(fmt)}: ${Mood.fromCode(entry.moodCode).label}"
                                            } else {
                                                "${d.format(fmt)}: No mood logged"
                                            }
                                        }
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(if (entry != null) colors.ink else colors.surface)
                                            .border(1.dp, if (entry != null) colors.ink else colors.hairline, CircleShape),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Mood.entries.forEach { mood ->
                            InkChip(
                                label = mood.label,
                                selected = todayMood == mood,
                                onClick = {
                                    inspectedDotText = null
                                    scope.launch { container.vibeRepository.toggleToday(mood) }
                                },
                            )
                        }
                    }
                    if (inspectedDotText != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(inspectedDotText!!, style = SwissTheme.typography.bodySmall, color = colors.inkMuted)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        InkButton(
                            text = "Snapshot Card",
                            style = InkButtonStyle.OUTLINE,
                            onClick = {
                                StoryCardRenderer.shareDailySnapshot(
                                    context = context,
                                    colors = colors,
                                    dateLabel = todayLabel,
                                    moodLabel = todayMood?.label,
                                    tasksSummary = subtitles[ToolId.TASKS] ?: "All clear",
                                    habitsSummary = subtitles[ToolId.HABITS] ?: "0/0 done today",
                                    focusSummary = subtitles[ToolId.FOCUS] ?: "0m today",
                                    spendSummary = subtitles[ToolId.SPEND] ?: MoneyFormatter.format(0L, settings.currency, settings.hideAmounts),
                                )
                            },
                            modifier = Modifier.weight(1f),
                        )
                        InkButton(
                            text = "Monthly Wrapped",
                            style = InkButtonStyle.OUTLINE,
                            onClick = { onNavigate(Route.MonthlyWrapped(YearMonth.from(today).toString())) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (pinnedTools.isNotEmpty()) {
                item(key = "pinned_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(
                            title = "Pinned",
                            trailing = {
                                Text(
                                    text = "Customize",
                                    style = SwissTheme.typography.bodySmall,
                                    color = colors.inkMuted,
                                    modifier = Modifier.clickable { onNavigate(Route.CustomizeHome) },
                                )
                            },
                        )
                        pinnedTools.forEach { toolId ->
                            val descriptor = ToolRegistry.descriptorFor(toolId)
                            PinnedToolCard(
                                descriptor = descriptor,
                                subtitle = subtitles[toolId] ?: descriptor.defaultSubtitle,
                                onClick = { onNavigate(descriptor.route) },
                            )
                        }
                    }
                }
            }

            item(key = "all_tools_header") {
                SectionHeader(title = "All tools")
            }

            items(
                count = toolRows.size,
                key = { idx -> "row_${toolRows[idx].joinToString("_") { it.code }}" },
            ) { idx ->
                val rowTools = toolRows[idx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowTools.forEach { toolId ->
                        val descriptor = ToolRegistry.descriptorFor(toolId)
                        GridToolCard(
                            descriptor = descriptor,
                            subtitle = subtitles[toolId] ?: descriptor.defaultSubtitle,
                            onClick = { onNavigate(descriptor.route) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowTools.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PinnedToolCard(
    descriptor: ToolDescriptor,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = SwissTheme.colors
    InkCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = descriptor.icon,
                contentDescription = null,
                tint = colors.ink,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = descriptor.title,
                    style = SwissTheme.typography.title,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = SwissTheme.typography.bodySmall,
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = SwissIcons.ChevronRight,
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun GridToolCard(
    descriptor: ToolDescriptor,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SwissTheme.colors
    InkCard(
        modifier = modifier,
        onClick = onClick,
    ) {
        Icon(
            imageVector = descriptor.icon,
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = descriptor.title,
            style = SwissTheme.typography.title,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = SwissTheme.typography.bodySmall,
            color = colors.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
