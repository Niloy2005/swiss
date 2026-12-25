package app.swiss.feature.tally.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.components.EmptyState
import app.swiss.core.designsystem.components.InkButton
import app.swiss.core.designsystem.components.InkButtonStyle
import app.swiss.core.designsystem.components.InkCard
import app.swiss.core.designsystem.components.InkScaffold
import app.swiss.core.designsystem.components.InkTextField
import app.swiss.core.designsystem.components.ProgressBar
import app.swiss.core.designsystem.components.SwipeToDeleteRow
import app.swiss.core.designsystem.icons.SwissIcons
import app.swiss.feature.tally.data.TallyEntity
import app.swiss.feature.tally.data.TallyRepository
import app.swiss.feature.tally.domain.TallyMath
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

@Composable
fun TallyScreen(
    repository: TallyRepository,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val tallies by repository.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val colors = SwissTheme.colors

    LaunchedEffect(Unit) {
        repository.resolveDailyResets()
    }

    InkScaffold(
        title = "Tally",
        subtitle = if (tallies.isEmpty()) "Multi-counter" else "${tallies.size} counters",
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
            if (tallies.isEmpty()) {
                EmptyState(
                    icon = SwissIcons.Tally,
                    title = "No counters yet",
                    subtitle = "Count water glasses, reps, tasbih, or daily targets with optional midnight reset.",
                    actionLabel = "Add counter",
                    onAction = onAdd,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(tallies, key = { it.id }) { tally ->
                        val progress = TallyMath.progress(tally.count, tally.target)
                        SwipeToDeleteRow(
                            onDelete = {
                                scope.launch {
                                    repository.delete(tally.id)
                                    val res = snackbarHostState.showSnackbar(
                                        message = "Deleted \"${tally.name}\"",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short,
                                    )
                                    if (res == SnackbarResult.ActionPerformed) {
                                        repository.save(tally)
                                    }
                                }
                            },
                        ) {
                            InkCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onEdit(tally.id) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tally.name,
                                            style = SwissTheme.typography.title,
                                            color = colors.ink,
                                        )
                                        val meta = buildList {
                                            if (tally.step > 1) add("Step ${tally.step}")
                                            if (tally.dailyReset) add("Daily reset")
                                        }.joinToString(" · ")
                                        if (meta.isNotEmpty()) {
                                            Text(meta, style = SwissTheme.typography.bodySmall, color = colors.inkMuted)
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = tally.count.toString(),
                                            style = SwissTheme.typography.numeralLarge,
                                            color = colors.ink,
                                            modifier = Modifier.alignByBaseline(),
                                        )
                                        if (tally.target != null && tally.target > 0) {
                                            Text(
                                                text = " / ${tally.target}",
                                                style = SwissTheme.typography.numeral,
                                                color = colors.inkMuted,
                                                modifier = Modifier.alignByBaseline(),
                                            )
                                        }
                                    }
                                }

                                if (progress != null) {
                                    Spacer(Modifier.height(10.dp))
                                    ProgressBar(progress = progress)
                                }

                                Spacer(Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    InkButton(
                                        text = if (tally.step == 1) "\u2212" else "\u2212${tally.step}",
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            scope.launch { repository.decrement(tally.id) }
                                        },
                                        style = InkButtonStyle.OUTLINE,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    InkButton(
                                        text = if (tally.step == 1) "+" else "+${tally.step}",
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            scope.launch { repository.increment(tally.id) }
                                        },
                                        style = InkButtonStyle.FILLED,
                                        modifier = Modifier.weight(1f),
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
fun TallyEditScreen(
    tallyId: Long?,
    repository: TallyRepository,
    clock: Clock,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val colors = SwissTheme.colors
    var existing by remember { mutableStateOf<TallyEntity?>(null) }
    var name by remember { mutableStateOf("") }
    var stepText by remember { mutableStateOf("1") }
    var targetText by remember { mutableStateOf("") }
    var dailyReset by remember { mutableStateOf(false) }

    LaunchedEffect(tallyId) {
        if (tallyId != null) {
            existing = repository.getById(tallyId)
            existing?.let {
                name = it.name
                stepText = it.step.toString()
                targetText = it.target?.toString().orEmpty()
                dailyReset = it.dailyReset
            }
        }
    }

    InkScaffold(
        title = if (tallyId == null) "New Counter" else "Edit Counter",
        onBack = onBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            InkTextField(
                value = name,
                onValueChange = { name = it },
                label = "Counter name",
                placeholder = "e.g. Water, Push-ups, Pages",
            )
            InkTextField(
                value = stepText,
                onValueChange = { stepText = it.filter(Char::isDigit).take(4) },
                label = "Step size",
                placeholder = "1",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            InkTextField(
                value = targetText,
                onValueChange = { targetText = it.filter(Char::isDigit).take(6) },
                label = "Optional target",
                placeholder = "Leave blank for open counter",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Reset daily at midnight", style = SwissTheme.typography.title, color = colors.ink)
                    Text("Automatically resets count to 0 each new day", style = SwissTheme.typography.bodySmall, color = colors.inkMuted)
                }
                Switch(
                    checked = dailyReset,
                    onCheckedChange = { dailyReset = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.inverseInk,
                        checkedTrackColor = colors.inverseBg,
                        uncheckedThumbColor = colors.inkMuted,
                        uncheckedTrackColor = colors.background,
                        uncheckedBorderColor = colors.hairline,
                    ),
                )
            }
            if (existing != null) {
                InkButton(
                    text = "Reset count to 0",
                    style = InkButtonStyle.OUTLINE,
                    onClick = {
                        scope.launch {
                            repository.resetCount(existing!!.id)
                            onBack()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            InkButton(
                text = "Save counter",
                enabled = name.isNotBlank(),
                onClick = {
                    val step = stepText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                    val target = targetText.toIntOrNull()?.takeIf { it > 0 }
                    val todayDay = LocalDate.now(clock).toEpochDay()
                    scope.launch {
                        val base = existing ?: TallyEntity(
                            name = "",
                            lastResetEpochDay = todayDay,
                            createdAt = clock.millis(),
                        )
                        repository.save(
                            base.copy(
                                name = name.trim(),
                                step = step,
                                target = target,
                                dailyReset = dailyReset,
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
