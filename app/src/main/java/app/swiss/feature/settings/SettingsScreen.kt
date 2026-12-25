package app.swiss.feature.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.swiss.core.backup.BackupCodec
import app.swiss.core.backup.BackupRepository
import app.swiss.core.backup.BackupSnapshot
import app.swiss.core.designsystem.SwissPalettes
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.ThemeMode
import app.swiss.core.designsystem.ThemePalette
import app.swiss.core.designsystem.components.ConfirmDestructiveDialog
import app.swiss.core.designsystem.components.Hairline
import app.swiss.core.designsystem.components.InkButton
import app.swiss.core.designsystem.components.InkButtonStyle
import app.swiss.core.designsystem.components.InkCard
import app.swiss.core.designsystem.components.InkChip
import app.swiss.core.designsystem.components.InkScaffold
import app.swiss.core.designsystem.components.InkTextField
import app.swiss.core.designsystem.components.ReminderModePicker
import app.swiss.core.designsystem.components.SectionHeader
import app.swiss.core.designsystem.components.SegmentedToggle
import app.swiss.core.designsystem.icons.SwissIcons
import app.swiss.core.designsystem.pressScale
import app.swiss.core.money.CurrencyOption
import app.swiss.core.money.MoneyFormatter
import app.swiss.core.notify.ReminderKey
import app.swiss.core.notify.ReminderMode
import app.swiss.core.notify.ReminderPermissions
import app.swiss.core.notify.ReminderScheduler
import app.swiss.core.notify.ReminderSource
import app.swiss.core.security.BiometricGate
import app.swiss.core.settings.AppSettingsSnapshot
import app.swiss.core.settings.QuickTileAction
import app.swiss.core.settings.Settings
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    snapshot: AppSettingsSnapshot,
    settings: Settings,
    backupRepository: BackupRepository,
    reminderScheduler: ReminderScheduler,
    clock: Clock,
    onCustomizeHome: () -> Unit,
    onOpenWrapped: (String) -> Unit,
    onBack: () -> Unit,
) {
    val colors = SwissTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var permStatus by remember { mutableStateOf(ReminderPermissions.check(context)) }
    var pendingRestore by remember { mutableStateOf<BackupSnapshot?>(null) }
    var pendingTestMode by remember { mutableStateOf<ReminderMode?>(null) }

    val testNotifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permStatus = ReminderPermissions.check(context)
        val mode = pendingTestMode
        pendingTestMode = null
        if (granted && mode != null) {
            val isAlarm = mode == ReminderMode.ALARM
            reminderScheduler.schedule(
                key = ReminderKey(ReminderSource.TASK, if (isAlarm) -2L else -1L),
                at = clock.instant().plusSeconds(5),
                mode = mode,
                title = if (isAlarm) "Swiss Test Alarm" else "Swiss Test Notification",
                text = if (isAlarm) "Alarm delivery verified" else "Notification delivery verified",
            )
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (isAlarm) "Test alarm scheduled in 5s" else "Test notification scheduled in 5s",
                )
            }
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permStatus = ReminderPermissions.check(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = backupRepository.exportJson()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                }.onSuccess {
                    snackbarHostState.showSnackbar("Backup exported")
                }.onFailure {
                    snackbarHostState.showSnackbar("Export failed: ${it.message}")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                }.getOrNull()
                if (text.isNullOrBlank()) {
                    snackbarHostState.showSnackbar("Could not read backup file")
                    return@launch
                }
                val decoded = BackupCodec.decode(text)
                decoded.onSuccess { snap ->
                    pendingRestore = snap
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.message ?: "Invalid backup file")
                }
            }
        }
    }

    var budgetText by remember(snapshot.monthlyBudgetMinor) {
        mutableStateOf(
            if (snapshot.monthlyBudgetMinor == 0L) "" else (snapshot.monthlyBudgetMinor / 100L).toString(),
        )
    }
    var focusGoalText by remember(snapshot.focusDailyGoalMinutes) {
        mutableStateOf(snapshot.focusDailyGoalMinutes.toString())
    }

    if (pendingRestore != null) {
        val snap = pendingRestore!!
        val summary = "${snap.tasks.size} tasks, ${snap.transactions.size} transactions, ${snap.notes.size} notes, ${snap.habits.size} habits, ${snap.subscriptions.size} subscriptions."
        ConfirmDestructiveDialog(
            title = "Restore backup?",
            message = "This will replace all current data (except Secure Vault) with: $summary",
            confirmLabel = "Replace & Restore",
            onConfirm = {
                pendingRestore = null
                scope.launch {
                    backupRepository.importSnapshot(snap)
                    snackbarHostState.showSnackbar("Backup restored")
                }
            },
            onDismiss = { pendingRestore = null },
        )
    }

    InkScaffold(
        title = "Settings",
        onBack = onBack,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                item(key = "appearance") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(title = "Appearance")
                        InkCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Palette", style = SwissTheme.typography.title, color = colors.ink)
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ThemePalette.entries.forEach { palette ->
                                    PaletteSwatch(
                                        palette = palette,
                                        dark = colors.isDark,
                                        selected = snapshot.palette == palette,
                                        onClick = { settings.setPalette(palette) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                            Hairline()
                            Spacer(Modifier.height(16.dp))
                            Text("Mode", style = SwissTheme.typography.title, color = colors.ink)
                            Spacer(Modifier.height(10.dp))
                            SegmentedToggle(
                                options = ThemeMode.entries,
                                selected = snapshot.themeMode,
                                labelOf = { it.label },
                                onSelect = { settings.setThemeMode(it) },
                            )
                        }
                    }
                }

                item(key = "money") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(title = "Money")
                        InkCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Currency symbol", style = SwissTheme.typography.title, color = colors.ink)
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CurrencyOption.entries.forEach { option ->
                                    InkChip(
                                        label = option.symbol,
                                        selected = snapshot.currency == option,
                                        onClick = { settings.setCurrency(option) },
                                    )
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            Hairline()
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Hide amounts", style = SwissTheme.typography.title, color = colors.ink)
                                    Text(
                                        "Preview: ${MoneyFormatter.format(123456L, snapshot.currency, snapshot.hideAmounts)}",
                                        style = SwissTheme.typography.numeral,
                                        color = colors.inkMuted,
                                    )
                                }
                                Switch(
                                    checked = snapshot.hideAmounts,
                                    onCheckedChange = { settings.setHideAmounts(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.inverseInk,
                                        checkedTrackColor = colors.inverseBg,
                                        uncheckedThumbColor = colors.inkMuted,
                                        uncheckedTrackColor = colors.background,
                                        uncheckedBorderColor = colors.hairline,
                                    ),
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            Hairline()
                            Spacer(Modifier.height(16.dp))
                            InkTextField(
                                value = budgetText,
                                onValueChange = { raw ->
                                    val digits = raw.filter(Char::isDigit).take(9)
                                    budgetText = digits
                                    settings.setMonthlyBudgetMinor((digits.toLongOrNull() ?: 0L) * 100L)
                                },
                                label = "Monthly budget (${snapshot.currency.symbol})",
                                placeholder = "0 (no limit)",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            )
                        }
                    }
                }

                item(key = "reminders") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(title = "Reminders")
                        InkCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Default snooze", style = SwissTheme.typography.title, color = colors.ink)
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(5, 10, 15, 30, 60).forEach { min ->
                                    InkChip(
                                        label = "${min}m",
                                        selected = snapshot.snoozeMinutes == min,
                                        onClick = { settings.setSnoozeMinutes(min) },
                                    )
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            Hairline()
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Sticky reminders", style = SwissTheme.typography.title, color = colors.ink)
                                    Text("Keep notifications until Done, Snooze, or Dismiss", style = SwissTheme.typography.bodySmall, color = colors.inkMuted)
                                }
                                Switch(
                                    checked = snapshot.stickyReminders,
                                    onCheckedChange = { settings.setStickyReminders(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.inverseInk,
                                        checkedTrackColor = colors.inverseBg,
                                        uncheckedThumbColor = colors.inkMuted,
                                        uncheckedTrackColor = colors.background,
                                        uncheckedBorderColor = colors.hairline,
                                    ),
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            Hairline()
                            Spacer(Modifier.height(16.dp))
                            ReminderModePicker(
                                selected = snapshot.defaultReminderMode,
                                onSelect = { settings.setDefaultReminderMode(it) },
                                label = "Default mode for new tasks",
                            )
                            Spacer(Modifier.height(16.dp))
                            Hairline()
                            Spacer(Modifier.height(14.dp))
                            PermissionStatusRow(
                                title = "Notifications",
                                granted = permStatus.notificationsGranted,
                                onFix = { context.startActivity(ReminderPermissions.notificationSettingsIntent(context)) },
                            )
                            Spacer(Modifier.height(10.dp))
                            PermissionStatusRow(
                                title = "Exact alarms",
                                granted = permStatus.exactAlarmsGranted,
                                onFix = { context.startActivity(ReminderPermissions.exactAlarmSettingsIntent(context)) },
                            )
                            Spacer(Modifier.height(10.dp))
                            PermissionStatusRow(
                                title = "Full-screen alarms",
                                granted = permStatus.fullScreenIntentGranted,
                                onFix = { context.startActivity(ReminderPermissions.fullScreenIntentSettingsIntent(context)) },
                            )
                            Spacer(Modifier.height(16.dp))
                            Hairline()
                            Spacer(Modifier.height(14.dp))
                            Text("VERIFY DELIVERY", style = SwissTheme.typography.label, color = colors.inkMuted)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                InkButton(
                                    text = "Test Notification (5s)",
                                    style = InkButtonStyle.OUTLINE,
                                    onClick = {
                                        permStatus = ReminderPermissions.check(context)
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permStatus.notificationsGranted) {
                                            pendingTestMode = ReminderMode.NOTIFICATION
                                            testNotifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            reminderScheduler.schedule(
                                                key = ReminderKey(ReminderSource.TASK, -1L),
                                                at = clock.instant().plusSeconds(5),
                                                mode = ReminderMode.NOTIFICATION,
                                                title = "Swiss Test Notification",
                                                text = "Notification delivery verified",
                                            )
                                            scope.launch { snackbarHostState.showSnackbar("Test notification scheduled in 5s") }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                InkButton(
                                    text = "Test Alarm (5s)",
                                    style = InkButtonStyle.OUTLINE,
                                    onClick = {
                                        permStatus = ReminderPermissions.check(context)
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permStatus.notificationsGranted) {
                                            pendingTestMode = ReminderMode.ALARM
                                            testNotifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            reminderScheduler.schedule(
                                                key = ReminderKey(ReminderSource.TASK, -2L),
                                                at = clock.instant().plusSeconds(5),
                                                mode = ReminderMode.ALARM,
                                                title = "Swiss Test Alarm",
                                                text = "Alarm delivery verified",
                                            )
                                            scope.launch { snackbarHostState.showSnackbar("Test alarm scheduled in 5s") }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                item(key = "focus") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(title = "Focus")
                        InkCard(modifier = Modifier.fillMaxWidth()) {
                            InkTextField(
                                value = focusGoalText,
                                onValueChange = { raw ->
                                    val digits = raw.filter(Char::isDigit).take(3)
                                    focusGoalText = digits
                                    digits.toIntOrNull()?.let { settings.setFocusDailyGoalMinutes(it) }
                                },
                                label = "Daily focus goal (minutes)",
                                placeholder = "120",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            )
                        }
                    }
                }

                item(key = "home") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(title = "Home & Shortcuts")
                        InkCard(modifier = Modifier.fillMaxWidth(), onClick = onCustomizeHome) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Customize home grid", style = SwissTheme.typography.title, color = colors.ink)
                                    Text("Pin up to 3 tools, hide, or reorder", style = SwissTheme.typography.bodySmall, color = colors.inkMuted)
                                }
                                Icon(SwissIcons.ChevronRight, null, tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                        InkCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onOpenWrapped(YearMonth.now(clock).toString()) },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Monthly Wrapped", style = SwissTheme.typography.title, color = colors.ink)
                                    Text("4-slide recap of pulse, spend, focus, and execution", style = SwissTheme.typography.bodySmall, color = colors.inkMuted)
                                }
                                Icon(SwissIcons.ChevronRight, null, tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                        InkCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Quick Settings Tile", style = SwissTheme.typography.title, color = colors.ink)
                            Spacer(Modifier.height(4.dp))
                            Text("Action when tapping the Swiss Quick Settings tile", style = SwissTheme.typography.bodySmall, color = colors.inkMuted)
                            Spacer(Modifier.height(10.dp))
                            SegmentedToggle(
                                options = QuickTileAction.entries,
                                selected = snapshot.quickTileAction,
                                labelOf = { it.label },
                                onSelect = { settings.setQuickTileAction(it) },
                            )
                        }
                    }
                }

                item(key = "security") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(title = "Privacy & Security")
                        InkCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Biometric App Lock", style = SwissTheme.typography.title, color = colors.ink)
                                    Text("Require device lock when opening Swiss", style = SwissTheme.typography.bodySmall, color = colors.inkMuted)
                                }
                                Switch(
                                    checked = snapshot.appLockEnabled,
                                    onCheckedChange = { enabled ->
                                        if (enabled && !BiometricGate.canAuthenticate(context)) {
                                            scope.launch { snackbarHostState.showSnackbar("Set up a device screen lock first") }
                                        } else {
                                            settings.setAppLockEnabled(enabled)
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.inverseInk,
                                        checkedTrackColor = colors.inverseBg,
                                        uncheckedThumbColor = colors.inkMuted,
                                        uncheckedTrackColor = colors.background,
                                        uncheckedBorderColor = colors.hairline,
                                    ),
                                )
                            }
                            if (snapshot.appLockEnabled) {
                                Spacer(Modifier.height(14.dp))
                                Text("LOCK TIMEOUT", style = SwissTheme.typography.label, color = colors.inkMuted)
                                Spacer(Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    listOf(0 to "Now", 30 to "30s", 60 to "1m", 300 to "5m").forEach { (sec, label) ->
                                        InkChip(label, selected = snapshot.appLockTimeoutSec == sec, onClick = { settings.setAppLockTimeoutSec(sec) })
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "data") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(title = "Data & Backup")
                        InkCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Local JSON backup includes all tools and settings except Secure Vault (Keystore keys cannot be exported).",
                                style = SwissTheme.typography.bodySmall,
                                color = colors.inkMuted,
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                InkButton(
                                    text = "Export JSON",
                                    onClick = {
                                        val today = LocalDate.now(clock)
                                        exportLauncher.launch("swiss-backup-$today.json")
                                    },
                                    style = InkButtonStyle.OUTLINE,
                                    modifier = Modifier.weight(1f),
                                )
                                InkButton(
                                    text = "Import JSON",
                                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                    style = InkButtonStyle.OUTLINE,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                item(key = "about") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(title = "About")
                        InkCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Swiss 0.1.0", style = SwissTheme.typography.title, color = colors.ink)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "No internet permission. No ads, no accounts, no trackers. Your data never leaves this device.",
                                style = SwissTheme.typography.bodySmall,
                                color = colors.inkMuted,
                            )
                        }
                    }
                }

                item(key = "spacer") { Spacer(Modifier.height(16.dp)) }
            }
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    granted: Boolean,
    onFix: () -> Unit,
) {
    val colors = SwissTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = SwissTheme.typography.body, color = colors.ink)
            Text(
                if (granted) "Allowed" else "Missing — reminders may be late or silent",
                style = SwissTheme.typography.bodySmall,
                color = colors.inkMuted,
            )
        }
        if (!granted) {
            InkButton("Fix", onClick = onFix, style = InkButtonStyle.OUTLINE)
        }
    }
}

@Composable
private fun PaletteSwatch(
    palette: ThemePalette,
    dark: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val preview = SwissPalettes.resolve(palette, dark)
    val colors = SwissTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(10.dp)

    Surface(
        modifier = modifier
            .pressScale(interactionSource)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        shape = shape,
        color = preview.background,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.ink else colors.hairline),
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(preview.ink),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = palette.label,
                style = SwissTheme.typography.bodySmall,
                color = preview.ink,
                maxLines = 1,
            )
        }
    }
}
