package app.swiss.feature.wrapped.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.swiss.AppContainer
import app.swiss.core.cards.StoryCardRenderer
import app.swiss.core.data.Mood
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.components.Hairline
import app.swiss.core.designsystem.components.InkButton
import app.swiss.core.designsystem.components.InkButtonStyle
import app.swiss.core.designsystem.components.InkIconButton
import app.swiss.core.designsystem.components.ProgressBar
import app.swiss.core.designsystem.icons.SwissIcons
import app.swiss.core.money.MoneyFormatter
import app.swiss.core.settings.AppSettingsSnapshot
import app.swiss.feature.habits.domain.CheckKind
import app.swiss.feature.spend.domain.SpendKind
import app.swiss.feature.spend.domain.SpendTxnInput
import app.swiss.feature.wrapped.domain.MonthlyWrappedStats
import app.swiss.feature.wrapped.domain.WrappedCalculator
import app.swiss.feature.wrapped.domain.WrappedFocusInput
import app.swiss.feature.wrapped.domain.WrappedHabitCheckInput
import app.swiss.feature.wrapped.domain.WrappedMoodInput
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MonthlyWrappedScreen(
    yearMonthRaw: String,
    container: AppContainer,
    settings: AppSettingsSnapshot,
    onBack: () -> Unit,
) {
    val month = remember(yearMonthRaw) {
        runCatching { YearMonth.parse(yearMonthRaw) }.getOrElse { YearMonth.now(container.clock) }
    }
    val zone = ZoneId.systemDefault()
    val colors = SwissTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val moods by container.database.moodDao().observeRange(
        month.atDay(1).toEpochDay(),
        month.atEndOfMonth().toEpochDay(),
    ).collectAsStateWithLifecycle(initialValue = emptyList())
    val txns by container.spendRepository.observeTransactions().collectAsStateWithLifecycle(initialValue = emptyList())
    val accounts by container.spendRepository.observeAccounts().collectAsStateWithLifecycle(initialValue = emptyList())
    val categories by container.spendRepository.observeCategories().collectAsStateWithLifecycle(initialValue = emptyList())
    val focusSessions by container.focusRepository.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val habits by container.habitRepository.observeActive().collectAsStateWithLifecycle(initialValue = emptyList())
    val habitChecks by container.habitRepository.observeAllChecks().collectAsStateWithLifecycle(initialValue = emptyList())
    val tasks by container.taskRepository.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val countdowns by container.countdownRepository.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val notes by container.notesRepository.observeAllNotes().collectAsStateWithLifecycle(initialValue = emptyList())
    val tallies by container.tallyRepository.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())

    val stats: MonthlyWrappedStats = remember(
        month, moods, txns, accounts, categories, focusSessions, habits, habitChecks, tasks, countdowns, notes, tallies,
    ) {
        val catNames = categories.associate { it.id to it.name }
        val accNames = accounts.associate { it.id to it.name }
        val habitNames = habits.associate { it.id to it.name }

        WrappedCalculator.compute(
            month = month,
            zone = zone,
            moods = moods.map { WrappedMoodInput(LocalDate.ofEpochDay(it.epochDay), Mood.fromCode(it.moodCode)) },
            transactions = txns.map {
                SpendTxnInput(
                    it.amountMinor,
                    SpendKind.fromCode(it.kindCode),
                    catNames[it.categoryId] ?: "Other",
                    accNames[it.accountId] ?: "Cash",
                    it.occurredAt,
                    it.note,
                )
            },
            focusSessions = focusSessions.map { WrappedFocusInput(it.startedAt, it.actualSeconds, it.completed) },
            habitChecks = habitChecks.filter { it.kindCode == CheckKind.DONE.code }.mapNotNull { c ->
                val name = habitNames[c.habitId] ?: return@mapNotNull null
                WrappedHabitCheckInput(name, LocalDate.ofEpochDay(c.epochDay))
            },
            tasksCompletedAtMillis = tasks.mapNotNull { if (it.done) it.doneAt else null },
            countdownDays = countdowns.map { LocalDate.ofEpochDay(it.epochDay) },
            notesCreatedAtMillis = notes.map { it.createdAt },
            tallyTotalCount = tallies.sumOf { it.count },
        )
    }

    val monthLabel = remember(month) { month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)) }
    val pagerState = rememberPagerState(pageCount = { 4 })

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            // 4 thin top progress bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(4) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(if (idx <= pagerState.currentPage) colors.ink else colors.hairline),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "WRAPPED · ${monthLabel.uppercase(Locale.US)}",
                    style = SwissTheme.typography.label,
                    color = colors.inkMuted,
                )
                InkIconButton(icon = SwissIcons.Close, contentDescription = "Close", onClick = onBack)
            }

            Box(modifier = Modifier.weight(1f)) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    when (page) {
                        0 -> SlidePulse(stats, monthLabel)
                        1 -> SlideMoney(stats, settings)
                        2 -> SlideDiscipline(stats)
                        else -> SlideExecution(
                            stats = stats,
                            onShareCard = {
                                StoryCardRenderer.shareMonthlyWrapped(
                                    context = context,
                                    colors = colors,
                                    monthLabel = monthLabel,
                                    topMood = stats.topMood?.label ?: "No logs",
                                    spentText = MoneyFormatter.format(stats.spentMinor, settings.currency, settings.hideAmounts),
                                    focusText = "${stats.totalFocusMinutes}m",
                                    tasksCompleted = stats.tasksCompleted,
                                    habitCheckIns = stats.totalHabitCheckIns,
                                    notesWritten = stats.notesWritten,
                                )
                            },
                        )
                    }
                }

                // Subtle edge tap zones to step back/forward
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(0.22f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                if (pagerState.currentPage > 0) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                }
                            },
                    )
                    Spacer(Modifier.weight(0.56f))
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(0.22f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                if (pagerState.currentPage < 3) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                }
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun SlidePulse(stats: MonthlyWrappedStats, monthLabel: String) {
    val colors = SwissTheme.colors
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("01 · PULSE", style = SwissTheme.typography.label, color = colors.inkMuted)
        Spacer(Modifier.height(12.dp))
        Text(monthLabel, style = SwissTheme.typography.display, color = colors.ink)
        Spacer(Modifier.height(24.dp))
        Text("MOST COMMON VIBE", style = SwissTheme.typography.label, color = colors.inkMuted)
        Text(stats.topMood?.label ?: "No moods logged", style = SwissTheme.typography.headline, color = colors.ink)
        Spacer(Modifier.height(6.dp))
        Text("${stats.moodDaysLogged} days logged", style = SwissTheme.typography.numeral, color = colors.inkMuted)
        Spacer(Modifier.height(24.dp))
        val maxMood = (stats.moodBreakdown.values.maxOrNull() ?: 1).coerceAtLeast(1)
        Mood.entries.forEach { m ->
            val count = stats.moodBreakdown[m] ?: 0
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(m.label, style = SwissTheme.typography.bodySmall, color = colors.ink)
                Text("$count", style = SwissTheme.typography.numeral, color = colors.inkMuted)
            }
            Spacer(Modifier.height(4.dp))
            ProgressBar(progress = count.toFloat() / maxMood.toFloat())
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SlideMoney(stats: MonthlyWrappedStats, settings: AppSettingsSnapshot) {
    val colors = SwissTheme.colors
    val dayFmt = remember { DateTimeFormatter.ofPattern("d MMM", Locale.US) }
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("02 · MONEY", style = SwissTheme.typography.label, color = colors.inkMuted)
        Spacer(Modifier.height(12.dp))
        Text(
            MoneyFormatter.format(stats.spentMinor, settings.currency, settings.hideAmounts),
            style = SwissTheme.typography.numeralLarge,
            color = colors.ink,
        )
        Text("spent this month", style = SwissTheme.typography.body, color = colors.inkMuted)
        Spacer(Modifier.height(28.dp))
        Hairline()
        Spacer(Modifier.height(20.dp))
        WrappedStatRow("Income", MoneyFormatter.format(stats.incomeMinor, settings.currency, settings.hideAmounts))
        WrappedStatRow("Net", MoneyFormatter.format(stats.netMinor, settings.currency, settings.hideAmounts))
        WrappedStatRow("Top category", stats.biggestCategory ?: "—")
        WrappedStatRow(
            "Peak spend day",
            if (stats.highestSpendDay != null) {
                "${stats.highestSpendDay.format(dayFmt)} · ${MoneyFormatter.format(stats.highestSpendDayMinor, settings.currency, settings.hideAmounts)}"
            } else "—",
        )
    }
}

@Composable
private fun SlideDiscipline(stats: MonthlyWrappedStats) {
    val colors = SwissTheme.colors
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("03 · DISCIPLINE", style = SwissTheme.typography.label, color = colors.inkMuted)
        Spacer(Modifier.height(12.dp))
        Text("${stats.totalFocusMinutes}m", style = SwissTheme.typography.numeralLarge, color = colors.ink)
        Text("focused across ${stats.completedFocusSessions} completed sessions", style = SwissTheme.typography.body, color = colors.inkMuted)
        Spacer(Modifier.height(28.dp))
        Hairline()
        Spacer(Modifier.height(20.dp))
        WrappedStatRow("Top habit", stats.topHabitName ?: "—")
        WrappedStatRow("Longest streak in month", "${stats.longestHabitStreakInMonth} days")
        WrappedStatRow("Total habit check-ins", "${stats.totalHabitCheckIns}")
    }
}

@Composable
private fun SlideExecution(stats: MonthlyWrappedStats, onShareCard: () -> Unit) {
    val colors = SwissTheme.colors
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("04 · EXECUTION", style = SwissTheme.typography.label, color = colors.inkMuted)
        Spacer(Modifier.height(12.dp))
        Text("${stats.tasksCompleted}", style = SwissTheme.typography.numeralLarge, color = colors.ink)
        Text("tasks completed", style = SwissTheme.typography.body, color = colors.inkMuted)
        Spacer(Modifier.height(28.dp))
        Hairline()
        Spacer(Modifier.height(20.dp))
        WrappedStatRow("Countdowns hit", "${stats.countdownsHit}")
        WrappedStatRow("Notes written", "${stats.notesWritten}")
        WrappedStatRow("Tally total", "${stats.tallyTotalCount}")
        Spacer(Modifier.height(32.dp))
        InkButton(
            text = "Share Wrapped Card (PNG)",
            onClick = onShareCard,
            style = InkButtonStyle.FILLED,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun WrappedStatRow(label: String, value: String) {
    val colors = SwissTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = SwissTheme.typography.body, color = colors.inkMuted)
        Text(value, style = SwissTheme.typography.numeral, color = colors.ink)
    }
}
