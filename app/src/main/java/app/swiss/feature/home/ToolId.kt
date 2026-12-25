package app.swiss.feature.home

enum class ToolId(val code: String, val title: String) {
    TASKS("tasks", "Tasks"),
    HABITS("habits", "Habits"),
    FOCUS("focus", "Focus"),
    COUNTDOWNS("countdowns", "Countdowns"),
    SPEND("spend", "Spend"),
    SPLIT("split", "Group Split"),
    SUBSCRIPTIONS("subscriptions", "Subscriptions"),
    NOTES("notes", "Notes"),
    QR("qr", "QR Generator"),
    CALCULATORS("calculators", "Calculators"),
    VAULT("vault", "Vault"),
    TALLY("tally", "Tally");

    companion object {
        fun fromCode(code: String): ToolId? = entries.firstOrNull { it.code == code }
    }
}
