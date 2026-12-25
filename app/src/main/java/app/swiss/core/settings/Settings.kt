package app.swiss.core.settings

import android.content.Context
import android.content.SharedPreferences
import app.swiss.core.designsystem.ThemeMode
import app.swiss.core.designsystem.ThemePalette
import app.swiss.core.money.CurrencyOption
import app.swiss.core.notify.ReminderMode
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

enum class QuickTileAction(val code: String, val label: String) {
    QUICK_SPEND("spend", "Quick Spend"),
    FOCUS("focus", "Focus Timer"),
    NEW_TASK("task", "New Task");

    companion object {
        fun fromCode(code: String?): QuickTileAction =
            entries.firstOrNull { it.code == code } ?: QUICK_SPEND
    }
}

data class AppSettingsSnapshot(
    val palette: ThemePalette = ThemePalette.PAPER,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val currency: CurrencyOption = CurrencyOption.BDT,
    val hideAmounts: Boolean = false,
    val monthlyBudgetMinor: Long = 0L,
    val snoozeMinutes: Int = 15,
    val stickyReminders: Boolean = true,
    val defaultReminderMode: ReminderMode = ReminderMode.NOTIFICATION,
    val focusDailyGoalMinutes: Int = 120,
    val focusAutoBreak: Boolean = false,
    val focusReminderMode: ReminderMode = ReminderMode.NOTIFICATION,
    val appLockEnabled: Boolean = false,
    val appLockTimeoutSec: Int = 0,
    val quickTileAction: QuickTileAction = QuickTileAction.QUICK_SPEND,
    val homeLayout: HomeLayout = HomeLayout(),
)

class Settings(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val snapshotFlow: Flow<AppSettingsSnapshot> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            trySend(readSnapshot())
        }
        trySend(readSnapshot())
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()

    fun readSnapshot(): AppSettingsSnapshot = AppSettingsSnapshot(
        palette = ThemePalette.fromCode(prefs.getString(KEY_PALETTE, null)),
        themeMode = ThemeMode.fromCode(prefs.getString(KEY_MODE, null)),
        currency = CurrencyOption.fromCode(prefs.getString(KEY_CURRENCY, null)),
        hideAmounts = prefs.getBoolean(KEY_HIDE_AMOUNTS, false),
        monthlyBudgetMinor = prefs.getLong(KEY_MONTHLY_BUDGET, 0L),
        snoozeMinutes = prefs.getInt(KEY_SNOOZE_MIN, 15),
        stickyReminders = prefs.getBoolean(KEY_STICKY_REMINDERS, true),
        defaultReminderMode = ReminderMode.fromCode(prefs.getString(KEY_DEFAULT_REMINDER_MODE, null)),
        focusDailyGoalMinutes = prefs.getInt(KEY_FOCUS_DAILY_GOAL, 120),
        focusAutoBreak = prefs.getBoolean(KEY_FOCUS_AUTO_BREAK, false),
        focusReminderMode = ReminderMode.fromCode(prefs.getString(KEY_FOCUS_REMINDER_MODE, null)),
        appLockEnabled = prefs.getBoolean(KEY_LOCK_ENABLED, false),
        appLockTimeoutSec = prefs.getInt(KEY_LOCK_TIMEOUT_SEC, 0),
        quickTileAction = QuickTileAction.fromCode(prefs.getString(KEY_QUICK_TILE, null)),
        homeLayout = HomeLayout.decode(
            orderCsv = prefs.getString(KEY_HOME_ORDER, null),
            pinnedCsv = prefs.getString(KEY_HOME_PINNED, null),
            hiddenCsv = prefs.getString(KEY_HOME_HIDDEN, null),
        ),
    )

    fun setPalette(palette: ThemePalette) {
        prefs.edit().putString(KEY_PALETTE, palette.code).apply()
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_MODE, mode.code).apply()
    }

    fun setCurrency(currency: CurrencyOption) {
        prefs.edit().putString(KEY_CURRENCY, currency.code).apply()
    }

    fun setHideAmounts(hide: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_AMOUNTS, hide).apply()
    }

    fun setMonthlyBudgetMinor(minorUnits: Long) {
        prefs.edit().putLong(KEY_MONTHLY_BUDGET, minorUnits.coerceAtLeast(0L)).apply()
    }

    fun setSnoozeMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_SNOOZE_MIN, minutes.coerceIn(1, 180)).apply()
    }

    fun setStickyReminders(sticky: Boolean) {
        prefs.edit().putBoolean(KEY_STICKY_REMINDERS, sticky).apply()
    }

    fun setDefaultReminderMode(mode: ReminderMode) {
        prefs.edit().putString(KEY_DEFAULT_REMINDER_MODE, mode.code).apply()
    }

    fun setFocusDailyGoalMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_FOCUS_DAILY_GOAL, minutes.coerceIn(10, 720)).apply()
    }

    fun setFocusAutoBreak(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FOCUS_AUTO_BREAK, enabled).apply()
    }

    fun setFocusReminderMode(mode: ReminderMode) {
        prefs.edit().putString(KEY_FOCUS_REMINDER_MODE, mode.code).apply()
    }

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOCK_ENABLED, enabled).apply()
    }

    fun setAppLockTimeoutSec(seconds: Int) {
        prefs.edit().putInt(KEY_LOCK_TIMEOUT_SEC, seconds.coerceAtLeast(0)).apply()
    }

    fun setQuickTileAction(action: QuickTileAction) {
        prefs.edit().putString(KEY_QUICK_TILE, action.code).apply()
    }

    fun exportBackupMap(): Map<String, String> {
        val snap = readSnapshot()
        return linkedMapOf(
            KEY_PALETTE to snap.palette.code,
            KEY_MODE to snap.themeMode.code,
            KEY_CURRENCY to snap.currency.code,
            KEY_HIDE_AMOUNTS to snap.hideAmounts.toString(),
            KEY_MONTHLY_BUDGET to snap.monthlyBudgetMinor.toString(),
            KEY_SNOOZE_MIN to snap.snoozeMinutes.toString(),
            KEY_STICKY_REMINDERS to snap.stickyReminders.toString(),
            KEY_DEFAULT_REMINDER_MODE to snap.defaultReminderMode.code,
            KEY_FOCUS_DAILY_GOAL to snap.focusDailyGoalMinutes.toString(),
            KEY_FOCUS_AUTO_BREAK to snap.focusAutoBreak.toString(),
            KEY_FOCUS_REMINDER_MODE to snap.focusReminderMode.code,
            KEY_HOME_ORDER to HomeLayout.encodeCodes(snap.homeLayout.order),
            KEY_HOME_PINNED to HomeLayout.encodeCodes(snap.homeLayout.pinned),
            KEY_HOME_HIDDEN to HomeLayout.encodeCodes(snap.homeLayout.hidden),
        )
    }

    fun importBackupMap(map: Map<String, String>) {
        val editor = prefs.edit()
        map[KEY_PALETTE]?.let { editor.putString(KEY_PALETTE, ThemePalette.fromCode(it).code) }
        map[KEY_MODE]?.let { editor.putString(KEY_MODE, ThemeMode.fromCode(it).code) }
        map[KEY_CURRENCY]?.let { editor.putString(KEY_CURRENCY, CurrencyOption.fromCode(it).code) }
        map[KEY_HIDE_AMOUNTS]?.toBooleanStrictOrNull()?.let { editor.putBoolean(KEY_HIDE_AMOUNTS, it) }
        map[KEY_MONTHLY_BUDGET]?.toLongOrNull()?.let { editor.putLong(KEY_MONTHLY_BUDGET, it.coerceAtLeast(0L)) }
        map[KEY_SNOOZE_MIN]?.toIntOrNull()?.let { editor.putInt(KEY_SNOOZE_MIN, it.coerceIn(1, 180)) }
        map[KEY_STICKY_REMINDERS]?.toBooleanStrictOrNull()?.let { editor.putBoolean(KEY_STICKY_REMINDERS, it) }
        map[KEY_DEFAULT_REMINDER_MODE]?.let { editor.putString(KEY_DEFAULT_REMINDER_MODE, ReminderMode.fromCode(it).code) }
        map[KEY_FOCUS_DAILY_GOAL]?.toIntOrNull()?.let { editor.putInt(KEY_FOCUS_DAILY_GOAL, it.coerceIn(10, 720)) }
        map[KEY_FOCUS_AUTO_BREAK]?.toBooleanStrictOrNull()?.let { editor.putBoolean(KEY_FOCUS_AUTO_BREAK, it) }
        map[KEY_FOCUS_REMINDER_MODE]?.let { editor.putString(KEY_FOCUS_REMINDER_MODE, ReminderMode.fromCode(it).code) }
        map[KEY_HOME_ORDER]?.let { editor.putString(KEY_HOME_ORDER, it) }
        map[KEY_HOME_PINNED]?.let { editor.putString(KEY_HOME_PINNED, it) }
        map[KEY_HOME_HIDDEN]?.let { editor.putString(KEY_HOME_HIDDEN, it) }
        editor.apply()
    }

    fun setHomeLayout(layout: HomeLayout) {
        prefs.edit()
            .putString(KEY_HOME_ORDER, HomeLayout.encodeCodes(layout.order))
            .putString(KEY_HOME_PINNED, HomeLayout.encodeCodes(layout.pinned))
            .putString(KEY_HOME_HIDDEN, HomeLayout.encodeCodes(layout.hidden))
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "swiss_prefs"
        const val KEY_PALETTE = "theme.palette"
        const val KEY_MODE = "theme.mode"
        const val KEY_CURRENCY = "money.currency"
        const val KEY_HIDE_AMOUNTS = "money.hide"
        const val KEY_MONTHLY_BUDGET = "spend.monthlyBudgetMinor"
        const val KEY_SNOOZE_MIN = "reminders.snoozeMin"
        const val KEY_STICKY_REMINDERS = "reminders.sticky"
        const val KEY_DEFAULT_REMINDER_MODE = "reminders.defaultMode"
        const val KEY_FOCUS_DAILY_GOAL = "focus.dailyGoalMinutes"
        const val KEY_FOCUS_AUTO_BREAK = "focus.autoBreak"
        const val KEY_FOCUS_REMINDER_MODE = "focus.reminderMode"
        const val KEY_LOCK_ENABLED = "lock.enabled"
        const val KEY_LOCK_TIMEOUT_SEC = "lock.timeoutSec"
        const val KEY_QUICK_TILE = "tile.action"
        const val KEY_HOME_ORDER = "home.order"
        const val KEY_HOME_PINNED = "home.pinned"
        const val KEY_HOME_HIDDEN = "home.hidden"
    }
}
