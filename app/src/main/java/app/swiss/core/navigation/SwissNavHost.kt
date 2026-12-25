package app.swiss.core.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.swiss.AppContainer
import app.swiss.core.designsystem.SwissMotion
import app.swiss.core.designsystem.icons.SwissIcons
import app.swiss.core.designsystem.rememberReducedMotion
import app.swiss.feature.calculators.ui.CalculatorsScreen
import app.swiss.feature.countdowns.ui.CountdownEditScreen
import app.swiss.feature.countdowns.ui.CountdownsScreen
import app.swiss.feature.focus.ui.FocusScreen
import app.swiss.feature.habits.ui.HabitEditScreen
import app.swiss.feature.habits.ui.HabitsScreen
import app.swiss.feature.home.CustomizeHomeScreen
import app.swiss.feature.home.HomeScreen
import app.swiss.feature.home.PlaceholderToolScreen
import app.swiss.feature.notes.ui.NoteEditScreen
import app.swiss.feature.notes.ui.NotesScreen
import app.swiss.feature.qr.ui.QrScreen
import app.swiss.feature.search.SearchScreen
import app.swiss.feature.settings.SettingsScreen
import app.swiss.feature.spend.ui.SpendManageScreen
import app.swiss.feature.spend.ui.SpendScreen
import app.swiss.feature.spend.ui.TxnEditScreen
import app.swiss.feature.split.ui.SplitExpenseEditScreen
import app.swiss.feature.split.ui.SplitGroupDetailScreen
import app.swiss.feature.split.ui.SplitGroupsScreen
import app.swiss.feature.subscriptions.ui.SubscriptionEditScreen
import app.swiss.feature.subscriptions.ui.SubscriptionsScreen
import app.swiss.feature.tally.ui.TallyEditScreen
import app.swiss.feature.tally.ui.TallyScreen
import app.swiss.feature.tasks.ui.TaskEditScreen
import app.swiss.feature.tasks.ui.TasksScreen
import app.swiss.feature.vault.ui.VaultEditScreen
import app.swiss.feature.vault.ui.VaultScreen
import app.swiss.feature.wrapped.ui.MonthlyWrappedScreen

@Composable
fun SwissNavHost(
    container: AppContainer,
    navigator: Navigator,
) {
    val settingsSnapshot by container.settings.snapshotFlow.collectAsStateWithLifecycle(
        initialValue = container.settings.readSnapshot(),
    )
    val reducedMotion = rememberReducedMotion()
    val slidePx = with(LocalDensity.current) { 8.dp.roundToPx() }

    BackHandler(enabled = navigator.canPop) {
        navigator.pop()
    }

    AnimatedContent(
        targetState = navigator.current,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(SwissMotion.ReducedMotionMs)) togetherWith
                    fadeOut(tween(SwissMotion.ReducedMotionMs))
            } else {
                val direction = if (navigator.lastTransitionWasPop) -1 else 1
                (fadeIn(tween(SwissMotion.ScreenEnterMs, easing = SwissMotion.EaseOutStrong)) +
                    slideInHorizontally(
                        animationSpec = tween(SwissMotion.ScreenEnterMs, easing = SwissMotion.EaseOutStrong),
                        initialOffsetX = { direction * slidePx },
                    )) togetherWith
                    fadeOut(tween(SwissMotion.ScreenExitMs, easing = SwissMotion.EaseOutStrong))
            }
        },
        label = "navHost",
    ) { route ->
        when (route) {
            Route.Home -> HomeScreen(
                container = container,
                settings = settingsSnapshot,
                onNavigate = navigator::push,
            )

            Route.Settings -> SettingsScreen(
                snapshot = settingsSnapshot,
                settings = container.settings,
                backupRepository = container.backupRepository,
                reminderScheduler = container.reminderScheduler,
                clock = container.clock,
                onCustomizeHome = { navigator.push(Route.CustomizeHome) },
                onOpenWrapped = { ym -> navigator.push(Route.MonthlyWrapped(ym)) },
                onBack = { navigator.pop() },
            )

            Route.CustomizeHome -> CustomizeHomeScreen(
                layout = settingsSnapshot.homeLayout,
                onLayoutChange = container.settings::setHomeLayout,
                onBack = { navigator.pop() },
            )

            Route.Search -> SearchScreen(
                globalSearch = container.globalSearch,
                onNavigate = navigator::push,
                onBack = { navigator.pop() },
            )

            Route.Tasks -> TasksScreen(
                repository = container.taskRepository,
                clock = container.clock,
                onAdd = { navigator.push(Route.TaskEdit(null)) },
                onEdit = { navigator.push(Route.TaskEdit(it)) },
                onBack = { navigator.pop() },
            )

            is Route.TaskEdit -> TaskEditScreen(
                taskId = route.id,
                repository = container.taskRepository,
                settings = settingsSnapshot,
                clock = container.clock,
                onBack = { navigator.pop() },
            )

            Route.Habits -> HabitsScreen(
                repository = container.habitRepository,
                clock = container.clock,
                onAdd = { navigator.push(Route.HabitEdit(null)) },
                onEdit = { navigator.push(Route.HabitEdit(it)) },
                onBack = { navigator.pop() },
            )

            is Route.HabitEdit -> HabitEditScreen(
                habitId = route.id,
                repository = container.habitRepository,
                clock = container.clock,
                onBack = { navigator.pop() },
            )

            Route.Focus -> FocusScreen(
                repository = container.focusRepository,
                stopwatchStore = container.stopwatchStore,
                settings = container.settings,
                snapshot = settingsSnapshot,
                clock = container.clock,
                onBack = { navigator.pop() },
            )

            Route.Countdowns -> CountdownsScreen(
                repository = container.countdownRepository,
                taskSink = container.taskRepository,
                clock = container.clock,
                onAdd = { navigator.push(Route.CountdownEdit(null)) },
                onEdit = { navigator.push(Route.CountdownEdit(it)) },
                onBack = { navigator.pop() },
            )

            is Route.CountdownEdit -> CountdownEditScreen(
                countdownId = route.id,
                repository = container.countdownRepository,
                clock = container.clock,
                onBack = { navigator.pop() },
            )

            Route.Spend -> SpendScreen(
                repository = container.spendRepository,
                settings = settingsSnapshot,
                clock = container.clock,
                onAdd = { navigator.push(Route.TxnEdit(null)) },
                onEdit = { navigator.push(Route.TxnEdit(it)) },
                onManageAccounts = { navigator.push(Route.SpendAccounts) },
                onManageCategories = { navigator.push(Route.SpendCategories) },
                onBack = { navigator.pop() },
            )

            is Route.TxnEdit -> TxnEditScreen(
                txnId = route.id,
                repository = container.spendRepository,
                clock = container.clock,
                onBack = { navigator.pop() },
            )

            Route.SpendAccounts -> SpendManageScreen(
                isAccounts = true,
                repository = container.spendRepository,
                onBack = { navigator.pop() },
            )

            Route.SpendCategories -> SpendManageScreen(
                isAccounts = false,
                repository = container.spendRepository,
                onBack = { navigator.pop() },
            )

            Route.SplitGroups -> SplitGroupsScreen(
                repository = container.splitRepository,
                clock = container.clock,
                onOpenGroup = { navigator.push(Route.SplitGroup(it)) },
                onBack = { navigator.pop() },
            )

            is Route.SplitGroup -> SplitGroupDetailScreen(
                groupId = route.id,
                repository = container.splitRepository,
                settings = settingsSnapshot,
                clock = container.clock,
                onAddExpense = { navigator.push(Route.SplitExpenseEdit(route.id, null)) },
                onEditExpense = { navigator.push(Route.SplitExpenseEdit(route.id, it)) },
                onBack = { navigator.pop() },
            )

            is Route.SplitExpenseEdit -> SplitExpenseEditScreen(
                groupId = route.groupId,
                expenseId = route.id,
                repository = container.splitRepository,
                settings = settingsSnapshot,
                clock = container.clock,
                onBack = { navigator.pop() },
            )

            Route.Subscriptions -> SubscriptionsScreen(
                repository = container.subscriptionRepository,
                settings = settingsSnapshot,
                clock = container.clock,
                onAdd = { navigator.push(Route.SubscriptionEdit(null)) },
                onEdit = { navigator.push(Route.SubscriptionEdit(it)) },
                onBack = { navigator.pop() },
            )

            is Route.SubscriptionEdit -> SubscriptionEditScreen(
                subscriptionId = route.id,
                repository = container.subscriptionRepository,
                clock = container.clock,
                onBack = { navigator.pop() },
            )

            Route.Notes -> NotesScreen(
                repository = container.notesRepository,
                onAddNote = { checklist -> navigator.push(Route.NoteEdit(null, checklist)) },
                onEdit = { id, checklist -> navigator.push(Route.NoteEdit(id, checklist)) },
                onBack = { navigator.pop() },
            )

            is Route.NoteEdit -> NoteEditScreen(
                noteId = route.id,
                initialChecklist = route.checklist,
                repository = container.notesRepository,
                taskSink = container.taskRepository,
                clock = container.clock,
                onBack = { navigator.pop() },
            )

            Route.Qr -> {
                val initialPayload = container.pendingQrPayload
                if (initialPayload != null) container.pendingQrPayload = null
                QrScreen(
                    repository = container.qrRepository,
                    clock = container.clock,
                    initialPayload = initialPayload,
                    onBack = { navigator.pop() },
                )
            }

            Route.Calculators -> CalculatorsScreen(
                settings = settingsSnapshot,
                clock = container.clock,
                onBack = { navigator.pop() },
            )

            Route.Vault -> VaultScreen(
                repository = container.vaultRepository,
                onAdd = { navigator.push(Route.VaultEdit(null)) },
                onEdit = { navigator.push(Route.VaultEdit(it)) },
                onBack = { navigator.pop() },
            )

            is Route.VaultEdit -> VaultEditScreen(
                entryId = route.id,
                repository = container.vaultRepository,
                clock = container.clock,
                onBack = { navigator.pop() },
            )

            Route.Tally -> TallyScreen(
                repository = container.tallyRepository,
                onAdd = { navigator.push(Route.TallyEdit(null)) },
                onEdit = { navigator.push(Route.TallyEdit(it)) },
                onBack = { navigator.pop() },
            )

            is Route.TallyEdit -> TallyEditScreen(
                tallyId = route.id,
                repository = container.tallyRepository,
                clock = container.clock,
                onBack = { navigator.pop() },
            )

            is Route.MonthlyWrapped -> MonthlyWrappedScreen(
                yearMonthRaw = route.yearMonth,
                container = container,
                settings = settingsSnapshot,
                onBack = { navigator.pop() },
            )

            is Route.AlarmRing -> PlaceholderToolScreen(
                title = "Alarm",
                icon = SwissIcons.Focus,
                message = "Handled by AlarmActivity.",
                onBack = { navigator.pop() },
            )
        }
    }
}
