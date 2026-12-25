package app.swiss.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.swiss.core.designsystem.SwissTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InkDatePickerField(
    label: String,
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SwissTheme.colors
    var showDialog by remember { mutableStateOf(false) }
    val displayFmt = remember { DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.US) }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label.uppercase(Locale.US),
            style = SwissTheme.typography.label,
            color = colors.inkMuted,
        )
        Spacer(Modifier.height(8.dp))
        InkCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = { showDialog = true },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedDate.format(displayFmt),
                    style = SwissTheme.typography.title,
                    color = colors.ink,
                )
                Text(
                    text = "Pick date",
                    style = SwissTheme.typography.bodySmall,
                    color = colors.inkMuted,
                )
            }
        }
    }

    if (showDialog) {
        val initialUtcMillis = remember(selectedDate) {
            selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val state = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            colors = DatePickerDefaults.colors(containerColor = colors.surface),
            confirmButton = {
                InkButton(
                    text = "Select",
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            onDateSelected(picked)
                        }
                        showDialog = false
                    },
                    style = InkButtonStyle.FILLED,
                )
            },
            dismissButton = {
                InkButton(
                    text = "Cancel",
                    onClick = { showDialog = false },
                    style = InkButtonStyle.TEXT,
                )
            },
        ) {
            DatePicker(
                state = state,
                colors = DatePickerDefaults.colors(
                    containerColor = colors.surface,
                    titleContentColor = colors.inkMuted,
                    headlineContentColor = colors.ink,
                    weekdayContentColor = colors.inkMuted,
                    subheadContentColor = colors.inkMuted,
                    navigationContentColor = colors.ink,
                    yearContentColor = colors.ink,
                    currentYearContentColor = colors.ink,
                    selectedYearContentColor = colors.inverseInk,
                    selectedYearContainerColor = colors.inverseBg,
                    dayContentColor = colors.ink,
                    selectedDayContentColor = colors.inverseInk,
                    selectedDayContainerColor = colors.inverseBg,
                    todayContentColor = colors.ink,
                    todayDateBorderColor = colors.ink,
                ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InkDateTimePickerDialog(
    initialDate: LocalDate,
    initialTime: LocalTime,
    onConfirm: (LocalDate, LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SwissTheme.colors
    var step by remember { mutableStateOf(0) } // 0 = date, 1 = time
    var pickedDate by remember { mutableStateOf(initialDate) }

    if (step == 0) {
        val initialUtcMillis = remember(pickedDate) {
            pickedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val dateState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = onDismiss,
            colors = DatePickerDefaults.colors(containerColor = colors.surface),
            confirmButton = {
                InkButton(
                    text = "Next: Time",
                    onClick = {
                        dateState.selectedDateMillis?.let { millis ->
                            pickedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        step = 1
                    },
                    style = InkButtonStyle.FILLED,
                )
            },
            dismissButton = {
                InkButton(text = "Cancel", onClick = onDismiss, style = InkButtonStyle.TEXT)
            },
        ) {
            DatePicker(
                state = dateState,
                colors = DatePickerDefaults.colors(
                    containerColor = colors.surface,
                    titleContentColor = colors.inkMuted,
                    headlineContentColor = colors.ink,
                    weekdayContentColor = colors.inkMuted,
                    navigationContentColor = colors.ink,
                    dayContentColor = colors.ink,
                    selectedDayContentColor = colors.inverseInk,
                    selectedDayContainerColor = colors.inverseBg,
                    todayContentColor = colors.ink,
                    todayDateBorderColor = colors.ink,
                ),
            )
        }
    } else {
        val timeState = rememberTimePickerState(
            initialHour = initialTime.hour,
            initialMinute = initialTime.minute,
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = colors.surface,
            titleContentColor = colors.ink,
            title = { Text("Pick time", style = SwissTheme.typography.headline) },
            text = {
                TimePicker(
                    state = timeState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = colors.background,
                        selectorColor = colors.inverseBg,
                        containerColor = colors.surface,
                        periodSelectorBorderColor = colors.hairline,
                        clockDialSelectedContentColor = colors.inverseInk,
                        clockDialContentColor = colors.ink,
                        periodSelectorSelectedContainerColor = colors.inverseBg,
                        periodSelectorContainerColor = colors.background,
                        periodSelectorSelectedContentColor = colors.inverseInk,
                        periodSelectorContentColor = colors.inkMuted,
                        timeSelectorSelectedContainerColor = colors.inverseBg,
                        timeSelectorContainerColor = colors.background,
                        timeSelectorSelectedContentColor = colors.inverseInk,
                        timeSelectorContentColor = colors.ink,
                    ),
                )
            },
            confirmButton = {
                InkButton(
                    text = "Set",
                    onClick = {
                        onConfirm(pickedDate, LocalTime.of(timeState.hour, timeState.minute))
                    },
                    style = InkButtonStyle.FILLED,
                )
            },
            dismissButton = {
                InkButton(text = "Back", onClick = { step = 0 }, style = InkButtonStyle.TEXT)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InkTimePickerField(
    label: String,
    selectedTime: LocalTime,
    onTimeSelected: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SwissTheme.colors
    var showDialog by remember { mutableStateOf(false) }
    val displayFmt = remember { DateTimeFormatter.ofPattern("hh:mm a", Locale.US) }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label.uppercase(Locale.US),
            style = SwissTheme.typography.label,
            color = colors.inkMuted,
        )
        Spacer(Modifier.height(8.dp))
        InkCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = { showDialog = true },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedTime.format(displayFmt),
                    style = SwissTheme.typography.title,
                    color = colors.ink,
                )
                Text(
                    text = "Pick time",
                    style = SwissTheme.typography.bodySmall,
                    color = colors.inkMuted,
                )
            }
        }
    }

    if (showDialog) {
        val timeState = rememberTimePickerState(
            initialHour = selectedTime.hour,
            initialMinute = selectedTime.minute,
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.ink,
            title = { Text("Pick reminder time", style = SwissTheme.typography.headline) },
            text = {
                TimePicker(
                    state = timeState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = colors.background,
                        selectorColor = colors.inverseBg,
                        containerColor = colors.surface,
                        periodSelectorBorderColor = colors.hairline,
                        clockDialSelectedContentColor = colors.inverseInk,
                        clockDialContentColor = colors.ink,
                        periodSelectorSelectedContainerColor = colors.inverseBg,
                        periodSelectorContainerColor = colors.background,
                        periodSelectorSelectedContentColor = colors.inverseInk,
                        periodSelectorContentColor = colors.inkMuted,
                        timeSelectorSelectedContainerColor = colors.inverseBg,
                        timeSelectorContainerColor = colors.background,
                        timeSelectorSelectedContentColor = colors.inverseInk,
                        timeSelectorContentColor = colors.ink,
                    ),
                )
            },
            confirmButton = {
                InkButton(
                    text = "Set",
                    onClick = {
                        onTimeSelected(LocalTime.of(timeState.hour, timeState.minute))
                        showDialog = false
                    },
                    style = InkButtonStyle.FILLED,
                )
            },
            dismissButton = {
                InkButton(text = "Cancel", onClick = { showDialog = false }, style = InkButtonStyle.TEXT)
            },
        )
    }
}
