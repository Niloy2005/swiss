package app.swiss.feature.subscriptions.ui

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.components.EmptyState
import app.swiss.core.designsystem.components.InkButton
import app.swiss.core.designsystem.components.InkButtonStyle
import app.swiss.core.designsystem.components.InkCard
import app.swiss.core.designsystem.components.InkChip
import app.swiss.core.designsystem.components.InkDatePickerField
import app.swiss.core.designsystem.components.InkScaffold
import app.swiss.core.designsystem.components.InkTextField
import app.swiss.core.designsystem.components.InkTimePickerField
import app.swiss.core.designsystem.components.ReminderModePicker
import app.swiss.core.designsystem.components.SectionHeader
import app.swiss.core.designsystem.components.SegmentedToggle
import app.swiss.core.designsystem.components.SwipeToDeleteRow
import app.swiss.core.designsystem.icons.SwissIcons
import app.swiss.core.money.MoneyFormatter
import app.swiss.core.notify.ReminderMode
import app.swiss.core.settings.AppSettingsSnapshot
import app.swiss.core.time.Cadence
import app.swiss.core.time.Recurrence
import app.swiss.feature.spend.domain.SpendKind
import app.swiss.feature.subscriptions.data.SubscriptionEntity
import app.swiss.feature.subscriptions.data.SubscriptionRepository
import app.swiss.feature.subscriptions.domain.SubscriptionReminderTime
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun SubscriptionsScreen(
    repository: SubscriptionRepository,
    settings: AppSettingsSnapshot,
    clock: Clock,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val subsFlow = remember(repository) { repository.observeAll() }
    val subs by subsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val today = remember(clock) { LocalDate.now(clock) }
    val colors = SwissTheme.colors
    val shortDateFmt = remember { DateTimeFormatter.ofPattern("d MMM", Locale.US) }

    val activeExpenses = remember(subs) { subs.filter { it.active && SpendKind.fromCode(it.kindCode) == SpendKind.EXPENSE } }
    val monthlyExpense = remember(activeExpenses) {
        activeExpenses.sumOf { Recurrence.monthlyEquivalentMinor(it.amountMinor, Cadence.fromCode(it.cadenceCode), it.interval) }
    }
    val yearlyExpense = monthlyExpense * 12L

    val dueSubs = remember(subs, today) {
        subs.filter { sub ->
            if (!sub.active) return@filter false
            val daysLeft = ChronoUnit.DAYS.between(today, LocalDate.ofEpochDay(sub.nextDueEpochDay))
            daysLeft <= sub.remindDaysBefore.coerceAtLeast(0).toLong()
        }
    }
    val upcomingSubs = remember(subs, today) {
        subs.filter { sub ->
            if (!sub.active) return@filter false
            val daysLeft = ChronoUnit.DAYS.between(today, LocalDate.ofEpochDay(sub.nextDueEpochDay))
            daysLeft > sub.remindDaysBefore.coerceAtLeast(0).toLong()
        }
    }
    val pausedSubs = remember(subs) { subs.filter { !it.active } }

    InkScaffold(
        title = "Subscriptions",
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
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "summary") {
                    InkCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("MONTHLY EQUIV.", style = SwissTheme.typography.label, color = colors.inkMuted)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    MoneyFormatter.format(monthlyExpense, settings.currency, settings.hideAmounts),
                                    style = SwissTheme.typography.headline,
                                    color = colors.ink,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("YEARLY", style = SwissTheme.typography.label, color = colors.inkMuted)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    MoneyFormatter.format(yearlyExpense, settings.currency, settings.hideAmounts),
                                    style = SwissTheme.typography.numeral,
                                    color = colors.ink,
                                )
                            }
                        }
                    }
                }

                if (subs.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            icon = SwissIcons.Subscriptions,
                            title = "No subscriptions or bills",
                            subtitle = "Track recurring payments with due alerts and safe month-end clamping.",
                            actionLabel = "Add subscription",
                            onAction = onAdd,
                        )
                    }
                } else {
                    if (dueSubs.isNotEmpty()) {
                        item(key = "hdr_due") { SectionHeader(title = "Due now (${dueSubs.size})") }
                        items(dueSubs, key = { "due_${it.id}" }) { sub ->
                            SubscriptionCardRow(
                                sub = sub,
                                today = today,
                                shortDateFmt = shortDateFmt,
                                settings = settings,
                                showMarkPaid = true,
                                onEdit = { onEdit(sub.id) },
                                onDelete = { scope.launch { repository.delete(sub.id) } },
                                onMarkPaid = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    scope.launch {
                                        val nextDate = Recurrence.nextDue(
                                            anchor = LocalDate.ofEpochDay(sub.anchorEpochDay),
                                            cadence = Cadence.fromCode(sub.cadenceCode),
                                            interval = sub.interval,
                                            after = LocalDate.ofEpochDay(sub.nextDueEpochDay),
                                        )
                                        repository.markPaid(sub.id)
                                        snackbarHostState.showSnackbar("Paid · Next due ${nextDate.format(shortDateFmt)}")
                                    }
                                },
                            )
                        }
                    }

                    if (upcomingSubs.isNotEmpty()) {
                        item(key = "hdr_upcoming") { SectionHeader(title = "Upcoming · Paid (${upcomingSubs.size})") }
                        items(upcomingSubs, key = { "up_${it.id}" }) { sub ->
                            SubscriptionCardRow(
                                sub = sub,
                                today = today,
                                shortDateFmt = shortDateFmt,
                                settings = settings,
                                showMarkPaid = false,
                                onEdit = { onEdit(sub.id) },
                                onDelete = { scope.launch { repository.delete(sub.id) } },
                                onMarkPaid = {},
                            )
                        }
                    }

                    if (pausedSubs.isNotEmpty()) {
                        item(key = "hdr_paused") { SectionHeader(title = "Paused (${pausedSubs.size})") }
                        items(pausedSubs, key = { "paused_${it.id}" }) { sub ->
                            SubscriptionCardRow(
                                sub = sub,
                                today = today,
                                shortDateFmt = shortDateFmt,
                                settings = settings,
                                showMarkPaid = false,
                                onEdit = { onEdit(sub.id) },
                                onDelete = { scope.launch { repository.delete(sub.id) } },
                                onMarkPaid = {},
                            )
                        }
                    }
                }
            }
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun SubscriptionCardRow(
    sub: SubscriptionEntity,
    today: LocalDate,
    shortDateFmt: DateTimeFormatter,
    settings: AppSettingsSnapshot,
    showMarkPaid: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMarkPaid: () -> Unit,
) {
    val colors = SwissTheme.colors
    val nextDue = LocalDate.ofEpochDay(sub.nextDueEpochDay)
    val daysLeft = ChronoUnit.DAYS.between(today, nextDue)
    val overdue = daysLeft < 0L && sub.active
    val dueText = when {
        !sub.active -> "Paused"
        daysLeft < 0L -> "Overdue ${-daysLeft}d"
        daysLeft == 0L -> "Due today"
        daysLeft == 1L -> "Due tomorrow"
        else -> "Next · ${nextDue.format(shortDateFmt)} (${daysLeft}d)"
    }
    val mode = ReminderMode.fromCode(sub.reminderModeCode)
    val timeStr = SubscriptionReminderTime.minutesToLocalTime(sub.remindTime)
        .format(DateTimeFormatter.ofPattern("hh:mm a", Locale.US))
    val cadenceInfo = buildString {
        append("${Cadence.fromCode(sub.cadenceCode).label} · ${LocalDate.ofEpochDay(sub.anchorEpochDay).dayOfMonth}th")
        if (sub.active && mode != ReminderMode.NONE) {
            append(" · ${mode.label} $timeStr")
        }
    }

    SwipeToDeleteRow(onDelete = onDelete) {
        InkCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = onEdit,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(sub.name, style = SwissTheme.typography.title, color = colors.ink)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        cadenceInfo,
                        style = SwissTheme.typography.bodySmall,
                        color = colors.inkMuted,
                    )
                }
                Text(
                    MoneyFormatter.format(sub.amountMinor, settings.currency, settings.hideAmounts),
                    style = SwissTheme.typography.numeral,
                    color = colors.ink,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (overdue) colors.inverseBg else colors.background)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = dueText,
                        style = SwissTheme.typography.bodySmall,
                        color = if (overdue) colors.inverseInk else colors.inkMuted,
                    )
                }
                if (showMarkPaid) {
                    InkButton(
                        text = "Mark Paid",
                        style = InkButtonStyle.OUTLINE,
                        onClick = onMarkPaid,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubscriptionEditScreen(
    subscriptionId: Long?,
    repository: SubscriptionRepository,
    clock: Clock,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = SwissTheme.colors
    val zone = ZoneId.systemDefault()
    val defaultTime = remember(clock) {
        LocalTime.now(clock).plusMinutes(5).withSecond(0).withNano(0)
    }
    var existing by remember { mutableStateOf<SubscriptionEntity?>(null) }
    var name by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(SpendKind.EXPENSE) }
    var cadence by remember { mutableStateOf(Cadence.MONTHLY) }
    var intervalText by remember { mutableStateOf("1") }
    var anchorDate by remember { mutableStateOf(LocalDate.now(clock)) }
    var remindDaysBefore by remember { mutableStateOf(0) }
    var remindTime by remember { mutableStateOf(defaultTime) }
    var reminderMode by remember { mutableStateOf(ReminderMode.NOTIFICATION) }
    var active by remember { mutableStateOf(true) }

    LaunchedEffect(subscriptionId) {
        if (subscriptionId != null) {
            existing = repository.getById(subscriptionId)
            existing?.let {
                name = it.name
                amountText = String.format(Locale.US, "%.2f", it.amountMinor / 100.0)
                kind = SpendKind.fromCode(it.kindCode)
                cadence = Cadence.fromCode(it.cadenceCode)
                intervalText = it.interval.toString()
                anchorDate = LocalDate.ofEpochDay(it.anchorEpochDay)
                remindDaysBefore = it.remindDaysBefore
                remindTime = SubscriptionReminderTime.minutesToLocalTime(it.remindTime)
                reminderMode = ReminderMode.fromCode(it.reminderModeCode)
                active = it.active
            }
        }
    }

    val amountMinor = amountText.toDoubleOrNull()?.takeIf { it > 0.0 }?.let { (it * 100.0).roundToLong() }
    val interval = intervalText.toIntOrNull()?.coerceAtLeast(1) ?: 1

    InkScaffold(
        title = if (subscriptionId == null) "New Subscription" else "Edit Subscription",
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
            InkTextField(value = name, onValueChange = { name = it }, label = "Name", placeholder = "e.g. Rent, Music, Cloud")
            InkTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = "Amount",
                placeholder = "0.00",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            SegmentedToggle(SpendKind.entries, kind, { it.label }, { kind = it })
            SegmentedToggle(Cadence.entries, cadence, { it.label }, { cadence = it })
            InkTextField(
                value = intervalText,
                onValueChange = { intervalText = it.filter(Char::isDigit).take(2) },
                label = "Every N periods",
                placeholder = "1",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            InkDatePickerField(
                label = "First / Anchor due date",
                selectedDate = anchorDate,
                onDateSelected = { anchorDate = it },
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("REMIND BEFORE DUE", style = SwissTheme.typography.label, color = colors.inkMuted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0, 1, 3, 7).forEach { d ->
                        InkChip(if (d == 0) "Same day" else "${d}d before", selected = remindDaysBefore == d, onClick = { remindDaysBefore = d })
                    }
                }
            }
            ReminderModePicker(selected = reminderMode, onSelect = { reminderMode = it })
            if (reminderMode != ReminderMode.NONE) {
                InkTimePickerField(
                    label = "Reminder time",
                    selectedTime = remindTime,
                    onTimeSelected = { remindTime = it },
                )
                val previewTrigger = SubscriptionReminderTime.triggerInstant(
                    nextDueEpochDay = anchorDate.toEpochDay(),
                    remindDaysBefore = remindDaysBefore,
                    remindTimeMinutes = SubscriptionReminderTime.localTimeToMinutes(remindTime),
                    zone = zone,
                )
                val previewFmt = remember { DateTimeFormatter.ofPattern("EEE, d MMM · hh:mm a", Locale.US) }
                val isFuture = previewTrigger.toEpochMilli() > clock.millis()
                Text(
                    text = if (isFuture) {
                        "${reminderMode.label} will fire: ${previewTrigger.atZone(zone).format(previewFmt)}"
                    } else {
                        "Reminder time is in the past — pick a future date or time"
                    },
                    style = SwissTheme.typography.bodySmall,
                    color = if (isFuture) colors.inkMuted else colors.ink,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Active", style = SwissTheme.typography.title, color = colors.ink, modifier = Modifier.weight(1f))
                Switch(
                    checked = active,
                    onCheckedChange = { active = it },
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
                text = "Save subscription",
                enabled = name.isNotBlank() && amountMinor != null,
                onClick = {
                    val amt = amountMinor ?: return@InkButton
                    val anchor = anchorDate
                    scope.launch {
                        val base = existing ?: SubscriptionEntity(
                            name = "",
                            amountMinor = amt,
                            anchorEpochDay = anchor.toEpochDay(),
                            nextDueEpochDay = anchor.toEpochDay(),
                            createdAt = clock.millis(),
                        )
                        val nextDue = if (existing == null || existing?.anchorEpochDay != anchor.toEpochDay()) {
                            anchor.toEpochDay()
                        } else {
                            base.nextDueEpochDay
                        }
                        val savedEntity = base.copy(
                            name = name.trim(),
                            amountMinor = amt,
                            kindCode = kind.code,
                            cadenceCode = cadence.code,
                            interval = interval,
                            anchorEpochDay = anchor.toEpochDay(),
                            nextDueEpochDay = nextDue,
                            remindDaysBefore = remindDaysBefore,
                            remindTime = SubscriptionReminderTime.localTimeToMinutes(remindTime),
                            reminderModeCode = reminderMode.code,
                            active = active,
                        )
                        repository.save(savedEntity)
                        if (active && reminderMode != ReminderMode.NONE) {
                            val trigger = SubscriptionReminderTime.triggerInstant(
                                nextDueEpochDay = nextDue,
                                remindDaysBefore = remindDaysBefore,
                                remindTimeMinutes = savedEntity.remindTime,
                                zone = zone,
                            )
                            val msg = if (trigger.toEpochMilli() > clock.millis()) {
                                val fmt = DateTimeFormatter.ofPattern("d MMM · hh:mm a", Locale.US)
                                "${reminderMode.label} set for ${trigger.atZone(zone).format(fmt)}"
                            } else {
                                "Saved · Reminder time is in the past"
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
