package app.swiss.core.navigation

sealed interface Route {
    data object Home : Route
    data object Search : Route
    data object Settings : Route
    data object CustomizeHome : Route

    data object Tasks : Route
    data class TaskEdit(val id: Long? = null) : Route

    data object Habits : Route
    data class HabitEdit(val id: Long? = null) : Route

    data object Focus : Route

    data object Countdowns : Route
    data class CountdownEdit(val id: Long? = null) : Route

    data object Spend : Route
    data class TxnEdit(val id: Long? = null) : Route
    data object SpendCategories : Route
    data object SpendAccounts : Route

    data object SplitGroups : Route
    data class SplitGroup(val id: Long) : Route
    data class SplitExpenseEdit(val groupId: Long, val id: Long? = null) : Route

    data object Subscriptions : Route
    data class SubscriptionEdit(val id: Long? = null) : Route

    data object Notes : Route
    data class NoteEdit(val id: Long? = null, val checklist: Boolean = false) : Route

    data object Qr : Route
    data object Calculators : Route

    data object Vault : Route
    data class VaultEdit(val id: Long? = null) : Route

    data object Tally : Route
    data class TallyEdit(val id: Long? = null) : Route

    data class MonthlyWrapped(val yearMonth: String) : Route

    data class AlarmRing(val reminderKey: String) : Route

    companion object {
        fun encode(route: Route): String = when (route) {
            Home -> "home"
            Search -> "search"
            Settings -> "settings"
            CustomizeHome -> "customize_home"
            Tasks -> "tasks"
            is TaskEdit -> "task_edit:${route.id ?: ""}"
            Habits -> "habits"
            is HabitEdit -> "habit_edit:${route.id ?: ""}"
            Focus -> "focus"
            Countdowns -> "countdowns"
            is CountdownEdit -> "countdown_edit:${route.id ?: ""}"
            Spend -> "spend"
            is TxnEdit -> "txn_edit:${route.id ?: ""}"
            SpendCategories -> "spend_categories"
            SpendAccounts -> "spend_accounts"
            SplitGroups -> "split_groups"
            is SplitGroup -> "split_group:${route.id}"
            is SplitExpenseEdit -> "split_expense_edit:${route.groupId}:${route.id ?: ""}"
            Subscriptions -> "subscriptions"
            is SubscriptionEdit -> "subscription_edit:${route.id ?: ""}"
            Notes -> "notes"
            is NoteEdit -> "note_edit:${route.id ?: ""}:${route.checklist}"
            Qr -> "qr"
            Calculators -> "calculators"
            Vault -> "vault"
            is VaultEdit -> "vault_edit:${route.id ?: ""}"
            Tally -> "tally"
            is TallyEdit -> "tally_edit:${route.id ?: ""}"
            is MonthlyWrapped -> "wrapped:${route.yearMonth}"
            is AlarmRing -> "alarm_ring:${route.reminderKey}"
        }

        fun decode(raw: String): Route {
            val parts = raw.split(':')
            return when (parts.firstOrNull()) {
                "home" -> Home
                "search" -> Search
                "settings" -> Settings
                "customize_home" -> CustomizeHome
                "tasks" -> Tasks
                "task_edit" -> TaskEdit(parts.getOrNull(1)?.toLongOrNull())
                "habits" -> Habits
                "habit_edit" -> HabitEdit(parts.getOrNull(1)?.toLongOrNull())
                "focus" -> Focus
                "countdowns" -> Countdowns
                "countdown_edit" -> CountdownEdit(parts.getOrNull(1)?.toLongOrNull())
                "spend" -> Spend
                "txn_edit" -> TxnEdit(parts.getOrNull(1)?.toLongOrNull())
                "spend_categories" -> SpendCategories
                "spend_accounts" -> SpendAccounts
                "split_groups" -> SplitGroups
                "split_group" -> SplitGroup(parts.getOrNull(1)?.toLongOrNull() ?: 0L)
                "split_expense_edit" -> SplitExpenseEdit(
                    groupId = parts.getOrNull(1)?.toLongOrNull() ?: 0L,
                    id = parts.getOrNull(2)?.toLongOrNull(),
                )
                "subscriptions" -> Subscriptions
                "subscription_edit" -> SubscriptionEdit(parts.getOrNull(1)?.toLongOrNull())
                "notes" -> Notes
                "note_edit" -> NoteEdit(
                    id = parts.getOrNull(1)?.toLongOrNull(),
                    checklist = parts.getOrNull(2)?.toBooleanStrictOrNull() ?: false,
                )
                "qr" -> Qr
                "calculators" -> Calculators
                "vault" -> Vault
                "vault_edit" -> VaultEdit(parts.getOrNull(1)?.toLongOrNull())
                "tally" -> Tally
                "tally_edit" -> TallyEdit(parts.getOrNull(1)?.toLongOrNull())
                "wrapped" -> MonthlyWrapped(parts.getOrNull(1).orEmpty())
                "alarm_ring" -> AlarmRing(parts.drop(1).joinToString(":"))
                else -> Home
            }
        }
    }
}
