package app.swiss.feature.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import android.widget.RemoteViews
import app.swiss.MainActivity
import app.swiss.R
import app.swiss.SwissApp
import app.swiss.core.money.MoneyFormatter
import app.swiss.core.navigation.Route
import app.swiss.core.time.Recurrence
import app.swiss.feature.habits.domain.CheckKind
import app.swiss.feature.spend.domain.SpendKind
import app.swiss.feature.tasks.domain.TaskPriority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object WidgetUpdater {

    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        val app = appContext as? SwissApp ?: return
        val awm = AppWidgetManager.getInstance(appContext)

        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                updateAllInternal(appContext, app.container, awm)
            }
        }
    }

    internal suspend fun updateAllInternal(
        context: Context,
        container: app.swiss.AppContainer,
        awm: AppWidgetManager,
    ) {
        val snap = container.settings.readSnapshot()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(container.clock)
        val thisMonth = YearMonth.from(today)
        val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        val tasks = container.database.taskDao().getAll()
        val habits = container.database.habitDao().getAllHabits().filter { !it.archived }
        val habitChecks = container.database.habitDao().getAllChecks()
        val focusSessions = container.database.focusDao().getAll()
        val countdowns = container.database.countdownDao().getAll()
        val txns = container.database.spendDao().getAllTransactions()

        val monthSpent = txns.filter {
            SpendKind.fromCode(it.kindCode) == SpendKind.EXPENSE &&
                YearMonth.from(Instant.ofEpochMilli(it.occurredAt).atZone(zone).toLocalDate()) == thisMonth
        }.sumOf { it.amountMinor }

        val todaySpent = txns.filter {
            SpendKind.fromCode(it.kindCode) == SpendKind.EXPENSE &&
                Instant.ofEpochMilli(it.occurredAt).atZone(zone).toLocalDate() == today
        }.sumOf { it.amountMinor }

        val openTasks = tasks.filter { !it.done }
            .sortedWith(
                compareByDescending<app.swiss.feature.tasks.data.TaskEntity> { TaskPriority.fromCode(it.priorityCode).rank }
                    .thenBy { it.dueAt ?: Long.MAX_VALUE },
            )
        val doneHabitsToday = habitChecks.count { it.epochDay == today.toEpochDay() && it.kindCode == CheckKind.DONE.code }
        val focusMinsToday = focusSessions.filter {
            it.kindCode == "focus" &&
                Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() == today
        }.sumOf { it.actualSeconds } / 60

        // 1. Daily Pulse (4x2)
        val pulseIds = awm.getAppWidgetIds(ComponentName(context, DailyPulseWidget::class.java))
        if (pulseIds.isNotEmpty()) {
            val rv = RemoteViews(context.packageName, R.layout.widget_daily_pulse)
            val dateLabel = today.format(DateTimeFormatter.ofPattern("EEE · d MMM", Locale.US)).uppercase(Locale.US)
            rv.setTextViewText(R.id.tv_date, "SWISS · $dateLabel")
            rv.setTextViewText(R.id.tv_spend, MoneyFormatter.format(monthSpent, snap.currency, snap.hideAmounts))
            rv.setTextViewText(R.id.tv_tasks, "${openTasks.size} tasks")
            rv.setTextViewText(R.id.tv_habits, "$doneHabitsToday/${habits.size} habits")
            rv.setTextViewText(R.id.tv_focus, "${focusMinsToday}m focus")
            rv.setOnClickPendingIntent(R.id.widget_root, routePi(context, Route.Home, 801))
            awm.updateAppWidget(pulseIds, rv)
        }

        // 2. Spend Ring (2x2)
        val spendRingIds = awm.getAppWidgetIds(ComponentName(context, SpendRingWidget::class.java))
        if (spendRingIds.isNotEmpty()) {
            val rv = RemoteViews(context.packageName, R.layout.widget_spend_ring)
            val ratio = if (snap.monthlyBudgetMinor > 0L) {
                (monthSpent.toFloat() / snap.monthlyBudgetMinor.toFloat()).coerceIn(0f, 1f)
            } else if (monthSpent > 0L) 1f else 0f
            rv.setImageViewBitmap(R.id.iv_ring, renderRingBitmap(ratio, isDark))
            rv.setTextViewText(R.id.tv_amount, MoneyFormatter.format(monthSpent, snap.currency, snap.hideAmounts))
            rv.setOnClickPendingIntent(R.id.widget_root, routePi(context, Route.Spend, 802))
            awm.updateAppWidget(spendRingIds, rv)
        }

        // 3. Quick Spend (4x1)
        val quickSpendIds = awm.getAppWidgetIds(ComponentName(context, QuickSpendWidget::class.java))
        if (quickSpendIds.isNotEmpty()) {
            val rv = RemoteViews(context.packageName, R.layout.widget_quick_spend)
            rv.setTextViewText(R.id.tv_today_spend, MoneyFormatter.format(todaySpent, snap.currency, snap.hideAmounts))
            rv.setOnClickPendingIntent(R.id.widget_root, routePi(context, Route.Spend, 803))
            rv.setOnClickPendingIntent(R.id.btn_log, routePi(context, Route.TxnEdit(null), 804))
            awm.updateAppWidget(quickSpendIds, rv)
        }

        // 4. Habit Dots (2x2)
        val habitIds = awm.getAppWidgetIds(ComponentName(context, HabitDotsWidget::class.java))
        if (habitIds.isNotEmpty()) {
            val rv = RemoteViews(context.packageName, R.layout.widget_habit_dots)
            val checksByHabit = habitChecks.groupBy { it.habitId }
            val lines = habits.take(3).joinToString("\n") { h ->
                val map = checksByHabit[h.id].orEmpty().associateBy { it.epochDay }
                val dots = (6L downTo 0L).joinToString("") { off ->
                    val d = today.minusDays(off).toEpochDay()
                    when (map[d]?.kindCode) {
                        CheckKind.DONE.code -> "●"
                        CheckKind.FREEZE.code -> "◐"
                        else -> "○"
                    }
                }
                "${h.name.take(7).padEnd(7)} $dots"
            }.ifBlank { "No active habits" }
            rv.setTextViewText(R.id.tv_habit_lines, lines)
            rv.setOnClickPendingIntent(R.id.widget_root, routePi(context, Route.Habits, 805))
            awm.updateAppWidget(habitIds, rv)
        }

        // 5. Top Task (2x2)
        val topTaskIds = awm.getAppWidgetIds(ComponentName(context, TopTaskWidget::class.java))
        if (topTaskIds.isNotEmpty()) {
            val rv = RemoteViews(context.packageName, R.layout.widget_top_task)
            val top = openTasks.firstOrNull()
            if (top != null) {
                val prio = TaskPriority.fromCode(top.priorityCode)
                rv.setTextViewText(R.id.tv_task_kicker, "TOP TASK · ${prio.label.uppercase(Locale.US)}")
                rv.setTextViewText(R.id.tv_task_title, top.title)
                rv.setViewVisibility(R.id.btn_mark_done, View.VISIBLE)
                val doneIntent = Intent(context, TopTaskWidget::class.java).apply {
                    action = TopTaskWidget.ACTION_MARK_DONE
                    putExtra(TopTaskWidget.EXTRA_TASK_ID, top.id)
                }
                val donePi = PendingIntent.getBroadcast(
                    context,
                    (top.id and 0x7FFFFFFFL).toInt(),
                    doneIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                rv.setOnClickPendingIntent(R.id.btn_mark_done, donePi)
            } else {
                rv.setTextViewText(R.id.tv_task_kicker, "TOP TASK")
                rv.setTextViewText(R.id.tv_task_title, "All clear")
                rv.setViewVisibility(R.id.btn_mark_done, View.GONE)
            }
            rv.setOnClickPendingIntent(R.id.widget_root, routePi(context, Route.Tasks, 806))
            awm.updateAppWidget(topTaskIds, rv)
        }

        // 6. Focus Dial (2x2)
        val focusIds = awm.getAppWidgetIds(ComponentName(context, FocusDialWidget::class.java))
        if (focusIds.isNotEmpty()) {
            val rv = RemoteViews(context.packageName, R.layout.widget_focus_dial)
            val goal = snap.focusDailyGoalMinutes.coerceAtLeast(1)
            val ratio = (focusMinsToday.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
            rv.setImageViewBitmap(R.id.iv_focus_ring, renderRingBitmap(ratio, isDark))
            rv.setTextViewText(R.id.tv_focus_mins, "${focusMinsToday}m / ${goal}m")
            rv.setOnClickPendingIntent(R.id.widget_root, routePi(context, Route.Focus, 807))
            awm.updateAppWidget(focusIds, rv)
        }

        // 7. Countdown (2x1)
        val cdIds = awm.getAppWidgetIds(ComponentName(context, CountdownWidget::class.java))
        if (cdIds.isNotEmpty()) {
            val rv = RemoteViews(context.packageName, R.layout.widget_countdown)
            val nearest = countdowns
                .sortedWith(
                    compareByDescending<app.swiss.feature.countdowns.data.CountdownEntity> { it.pinned }
                        .thenBy { c ->
                            val anchor = LocalDate.ofEpochDay(c.epochDay)
                            val target = if (c.repeatYearly) Recurrence.nextYearly(anchor, today) else anchor
                            ChronoUnit.DAYS.between(today, target).let { if (it < 0) Long.MAX_VALUE else it }
                        },
                )
                .firstOrNull()
            if (nearest != null) {
                val anchor = LocalDate.ofEpochDay(nearest.epochDay)
                val target = if (nearest.repeatYearly) Recurrence.nextYearly(anchor, today) else anchor
                val days = ChronoUnit.DAYS.between(today, target)
                rv.setTextViewText(R.id.tv_cd_title, nearest.title)
                rv.setTextViewText(R.id.tv_cd_days, if (days == 0L) "0d" else "${days}d")
            } else {
                rv.setTextViewText(R.id.tv_cd_title, "No events")
                rv.setTextViewText(R.id.tv_cd_days, "—")
            }
            rv.setOnClickPendingIntent(R.id.widget_root, routePi(context, Route.Countdowns, 808))
            awm.updateAppWidget(cdIds, rv)
        }

        // 8. Quick Dock (4x1)
        val dockIds = awm.getAppWidgetIds(ComponentName(context, QuickDockWidget::class.java))
        if (dockIds.isNotEmpty()) {
            val rv = RemoteViews(context.packageName, R.layout.widget_quick_dock)
            rv.setOnClickPendingIntent(R.id.dock_spend, routePi(context, Route.TxnEdit(null), 809))
            rv.setOnClickPendingIntent(R.id.dock_task, routePi(context, Route.TaskEdit(null), 810))
            rv.setOnClickPendingIntent(R.id.dock_note, routePi(context, Route.NoteEdit(null, false), 811))
            rv.setOnClickPendingIntent(R.id.dock_focus, routePi(context, Route.Focus, 812))
            awm.updateAppWidget(dockIds, rv)
        }
    }

    private fun routePi(context: Context, route: Route, reqCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context,
            reqCode,
            MainActivity.deepLinkIntent(context, route),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun renderRingBitmap(progress: Float, isDark: Boolean): Bitmap {
        val size = 160
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val pad = 16f
        val rect = RectF(pad, pad, size - pad, size - pad)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 12f
            color = if (isDark) 0xFF2E2C28.toInt() else 0xFFD9D4C7.toInt()
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 12f
            strokeCap = Paint.Cap.ROUND
            color = if (isDark) 0xFFECE8DF.toInt() else 0xFF1A1A1A.toInt()
        }

        canvas.drawArc(rect, -90f, 360f, false, trackPaint)
        canvas.drawArc(rect, -90f, 360f * progress.coerceIn(0f, 1f), false, fillPaint)
        return bmp
    }
}

abstract class BaseSwissWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.refreshAll(context)
    }
}

class DailyPulseWidget : BaseSwissWidget()
class SpendRingWidget : BaseSwissWidget()
class QuickSpendWidget : BaseSwissWidget()
class HabitDotsWidget : BaseSwissWidget()
class FocusDialWidget : BaseSwissWidget()
class CountdownWidget : BaseSwissWidget()
class QuickDockWidget : BaseSwissWidget()

class TopTaskWidget : BaseSwissWidget() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_MARK_DONE) {
            val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
            if (taskId > 0L) {
                val app = context.applicationContext as? SwissApp ?: return
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        app.container.taskRepository.setDone(taskId, true)
                        WidgetUpdater.refreshAll(context)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_MARK_DONE = "app.swiss.widget.ACTION_MARK_TASK_DONE"
        const val EXTRA_TASK_ID = "extra_task_id"
    }
}
