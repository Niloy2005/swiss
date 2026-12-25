package app.swiss.feature.focus.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.components.Hairline
import app.swiss.core.designsystem.components.InkButton
import app.swiss.core.designsystem.components.InkButtonStyle
import app.swiss.core.designsystem.components.InkCard
import app.swiss.core.designsystem.components.InkChip
import app.swiss.core.designsystem.components.InkScaffold
import app.swiss.core.designsystem.components.InkTextField
import app.swiss.core.designsystem.components.ProgressBar
import app.swiss.core.designsystem.components.ReminderModePicker
import app.swiss.core.designsystem.components.SectionHeader
import app.swiss.core.designsystem.components.SegmentedToggle
import app.swiss.core.settings.AppSettingsSnapshot
import app.swiss.core.settings.Settings
import app.swiss.feature.focus.data.FocusKind
import app.swiss.feature.focus.data.FocusRepository
import app.swiss.feature.focus.data.StopwatchStore
import app.swiss.feature.focus.domain.LapTag
import app.swiss.feature.focus.domain.StopwatchMath
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

private enum class FocusTab(val label: String) {
    TIMER("Timer"),
    STOPWATCH("Stopwatch"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusScreen(
    repository: FocusRepository,
    stopwatchStore: StopwatchStore,
    settings: Settings,
    snapshot: AppSettingsSnapshot,
    clock: Clock,
    onBack: () -> Unit,
) {
    val colors = SwissTheme.colors
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var activeTab by remember { mutableStateOf(FocusTab.TIMER) }

    val dayStartMillis = remember(clock) {
        LocalDate.now(clock).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
    val todaySeconds by repository.observeTodayFocusSeconds(dayStartMillis)
        .collectAsStateWithLifecycle(initialValue = 0)

    var timerState by remember { mutableStateOf(repository.readState()) }
    var selectedMinutes by remember { mutableStateOf(timerState.plannedMinutes) }
    var label by remember { mutableStateOf(timerState.label) }
    var nowMillis by remember { mutableLongStateOf(clock.millis()) }

    LaunchedEffect(timerState.running, snapshot.focusAutoBreak, snapshot.focusReminderMode) {
        while (timerState.running) {
            nowMillis = clock.millis()
            if (nowMillis >= timerState.endAtMillis) {
                timerState = repository.completeIfFinished(
                    autoBreak = snapshot.focusAutoBreak,
                    mode = snapshot.focusReminderMode,
                )
                break
            }
            delay(250L)
        }
    }

    // Stopwatch state (persisted across process death)
    var swState by remember { mutableStateOf(stopwatchStore.read()) }
    var swNowMillis by remember { mutableLongStateOf(clock.millis()) }

    LaunchedEffect(swState.running) {
        while (swState.running) {
            swNowMillis = clock.millis()
            delay(16L)
        }
    }

    val todayMinutes = todaySeconds / 60
    val subtitle = when (activeTab) {
        FocusTab.TIMER -> if (timerState.kind == FocusKind.BREAK) "5m break" else "$todayMinutes / ${snapshot.focusDailyGoalMinutes}m daily goal"
        FocusTab.STOPWATCH -> if (swState.lapTotalsMs.isEmpty()) "Lap timer" else "${swState.lapTotalsMs.size} laps"
    }

    InkScaffold(
        title = "Focus",
        subtitle = subtitle,
        onBack = onBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            SegmentedToggle(
                options = FocusTab.entries,
                selected = activeTab,
                labelOf = { it.label },
                onSelect = { activeTab = it },
            )

            if (activeTab == FocusTab.TIMER) {
                val totalMs = (if (timerState.running || timerState.pausedRemainingMs > 0L) timerState.plannedMinutes else selectedMinutes) * 60_000L
                val remainingMs = when {
                    timerState.running -> (timerState.endAtMillis - nowMillis).coerceAtLeast(0L)
                    timerState.pausedRemainingMs > 0L -> timerState.pausedRemainingMs
                    else -> totalMs
                }
                val progress = if (totalMs > 0L) (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) else 0f
                val minutesPart = (remainingMs / 1000L) / 60L
                val secondsPart = (remainingMs / 1000L) % 60L
                val timeText = String.format(Locale.US, "%02d:%02d", minutesPart, secondsPart)
                val goalProgress = if (snapshot.focusDailyGoalMinutes > 0) {
                    todayMinutes.toFloat() / snapshot.focusDailyGoalMinutes.toFloat()
                } else 0f

                ProgressBar(progress = goalProgress)

                MonochromeDial(
                    progress = progress,
                    centerText = timeText,
                    subText = if (timerState.running && timerState.label.isNotBlank()) timerState.label else null,
                )

                if (!timerState.running && timerState.pausedRemainingMs == 0L) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(15, 25, 45, 60).forEach { m ->
                            InkChip(
                                label = "${m}m",
                                selected = selectedMinutes == m,
                                onClick = { selectedMinutes = m },
                            )
                        }
                    }
                    InkTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = "Session label",
                        placeholder = "e.g. Deep work, Reading",
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when {
                        timerState.running -> {
                            InkButton(
                                text = "Pause",
                                onClick = { timerState = repository.pause() },
                                style = InkButtonStyle.OUTLINE,
                                modifier = Modifier.weight(1f),
                            )
                            InkButton(
                                text = "Reset",
                                onClick = { scope.launch { timerState = repository.reset() } },
                                style = InkButtonStyle.TEXT,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        timerState.pausedRemainingMs > 0L -> {
                            InkButton(
                                text = "Resume",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    timerState = repository.resume(snapshot.focusReminderMode)
                                },
                                modifier = Modifier.weight(1f),
                            )
                            InkButton(
                                text = "Reset",
                                onClick = { scope.launch { timerState = repository.reset() } },
                                style = InkButtonStyle.OUTLINE,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        else -> {
                            InkButton(
                                text = "Start ${selectedMinutes}m",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    timerState = repository.start(
                                        plannedMinutes = selectedMinutes,
                                        label = label.trim(),
                                        kind = FocusKind.FOCUS,
                                        mode = snapshot.focusReminderMode,
                                    )
                                    nowMillis = clock.millis()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                InkCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-start 5m break", style = SwissTheme.typography.title, color = colors.ink)
                            Text("Chain a 5-minute break when focus finishes", style = SwissTheme.typography.bodySmall, color = colors.inkMuted)
                        }
                        Switch(
                            checked = snapshot.focusAutoBreak,
                            onCheckedChange = { settings.setFocusAutoBreak(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.inverseInk,
                                checkedTrackColor = colors.inverseBg,
                                uncheckedThumbColor = colors.inkMuted,
                                uncheckedTrackColor = colors.background,
                                uncheckedBorderColor = colors.hairline,
                            ),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    ReminderModePicker(
                        selected = snapshot.focusReminderMode,
                        onSelect = { settings.setFocusReminderMode(it) },
                        label = "Completion alert",
                    )
                }
            } else {
                val elapsedMs = swState.elapsedAt(swNowMillis)
                val sweepProgress = ((elapsedMs % 60_000L).toFloat() / 60_000f).coerceIn(0f, 1f)
                val laps = remember(swState.lapTotalsMs) { StopwatchMath.buildLaps(swState.lapTotalsMs) }

                MonochromeDial(
                    progress = sweepProgress,
                    centerText = StopwatchMath.formatCentis(elapsedMs),
                    subText = if (swState.running) "Running" else if (elapsedMs > 0L) "Paused" else null,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when {
                        swState.running -> {
                            InkButton(
                                text = "Lap",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    swState = stopwatchStore.recordLap()
                                    swNowMillis = clock.millis()
                                },
                                style = InkButtonStyle.OUTLINE,
                                modifier = Modifier.weight(1f),
                            )
                            InkButton(
                                text = "Pause",
                                onClick = {
                                    swState = stopwatchStore.pause()
                                    swNowMillis = clock.millis()
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        elapsedMs > 0L -> {
                            InkButton(
                                text = "Resume",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    swState = stopwatchStore.startOrResume()
                                    swNowMillis = clock.millis()
                                },
                                modifier = Modifier.weight(1f),
                            )
                            InkButton(
                                text = "Reset",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    swState = stopwatchStore.reset()
                                    swNowMillis = clock.millis()
                                },
                                style = InkButtonStyle.OUTLINE,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        else -> {
                            InkButton(
                                text = "Start",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    swState = stopwatchStore.startOrResume()
                                    swNowMillis = clock.millis()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                if (laps.isNotEmpty()) {
                    InkCard(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader(title = "Laps")
                        Spacer(Modifier.height(10.dp))
                        laps.forEachIndexed { idx, lap ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Lap ${lap.number}",
                                        style = SwissTheme.typography.numeral,
                                        color = colors.ink,
                                    )
                                    if (lap.tag != null) {
                                        Spacer(Modifier.width(8.dp))
                                        val isFastest = lap.tag == LapTag.FASTEST
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (isFastest) colors.inverseBg else colors.background)
                                                .border(
                                                    width = 1.dp,
                                                    color = if (isFastest) colors.inverseBg else colors.hairline,
                                                    shape = CircleShape,
                                                )
                                                .padding(horizontal = 8.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = lap.tag.label,
                                                style = SwissTheme.typography.label,
                                                color = if (isFastest) colors.inverseInk else colors.inkMuted,
                                            )
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Text(
                                        text = "+${StopwatchMath.formatCentis(lap.splitMs)}",
                                        style = SwissTheme.typography.numeral,
                                        color = colors.inkMuted,
                                    )
                                    Text(
                                        text = StopwatchMath.formatCentis(lap.totalMs),
                                        style = SwissTheme.typography.numeral,
                                        color = colors.ink,
                                    )
                                }
                            }
                            if (idx < laps.lastIndex) {
                                Hairline()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonochromeDial(
    progress: Float,
    centerText: String,
    subText: String?,
) {
    val colors = SwissTheme.colors
    Box(
        modifier = Modifier.size(230.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = colors.hairline,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke,
            )
            drawArc(
                color = colors.ink,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                style = stroke,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerText,
                style = SwissTheme.typography.numeralLarge,
                color = colors.ink,
            )
            if (subText != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subText,
                    style = SwissTheme.typography.bodySmall,
                    color = colors.inkMuted,
                )
            }
        }
    }
}
