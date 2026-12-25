package app.swiss.feature.home

import androidx.compose.ui.graphics.vector.ImageVector
import app.swiss.core.designsystem.icons.SwissIcons
import app.swiss.core.navigation.Route

data class ToolDescriptor(
    val id: ToolId,
    val title: String,
    val icon: ImageVector,
    val route: Route,
    val defaultSubtitle: String,
)

object ToolRegistry {
    private val descriptors: Map<ToolId, ToolDescriptor> = mapOf(
        ToolId.TASKS to ToolDescriptor(ToolId.TASKS, "Tasks", SwissIcons.Tasks, Route.Tasks, "No tasks due"),
        ToolId.HABITS to ToolDescriptor(ToolId.HABITS, "Habits", SwissIcons.Habits, Route.Habits, "0/0 done today"),
        ToolId.FOCUS to ToolDescriptor(ToolId.FOCUS, "Focus", SwissIcons.Focus, Route.Focus, "0m today"),
        ToolId.COUNTDOWNS to ToolDescriptor(ToolId.COUNTDOWNS, "Countdowns", SwissIcons.Countdowns, Route.Countdowns, "No events"),
        ToolId.SPEND to ToolDescriptor(ToolId.SPEND, "Spend", SwissIcons.Spend, Route.Spend, "Track spending"),
        ToolId.SPLIT to ToolDescriptor(ToolId.SPLIT, "Group Split", SwissIcons.Split, Route.SplitGroups, "0 groups"),
        ToolId.SUBSCRIPTIONS to ToolDescriptor(ToolId.SUBSCRIPTIONS, "Subscriptions", SwissIcons.Subscriptions, Route.Subscriptions, "No recurring bills"),
        ToolId.NOTES to ToolDescriptor(ToolId.NOTES, "Notes", SwissIcons.Notes, Route.Notes, "0 notes"),
        ToolId.QR to ToolDescriptor(ToolId.QR, "QR Generator", SwissIcons.Qr, Route.Qr, "Generate a code"),
        ToolId.CALCULATORS to ToolDescriptor(ToolId.CALCULATORS, "Calculators", SwissIcons.Calculators, Route.Calculators, "EMI · SIP · Tip · Units · Date"),
        ToolId.VAULT to ToolDescriptor(ToolId.VAULT, "Vault", SwissIcons.Vault, Route.Vault, "Locked"),
        ToolId.TALLY to ToolDescriptor(ToolId.TALLY, "Tally", SwissIcons.Tally, Route.Tally, "0 counters"),
    )

    fun descriptorFor(id: ToolId): ToolDescriptor =
        descriptors.getValue(id)
}
