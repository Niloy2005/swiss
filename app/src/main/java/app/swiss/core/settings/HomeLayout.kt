package app.swiss.core.settings

import app.swiss.feature.home.ToolId

data class HomeLayout(
    val order: List<ToolId> = ToolId.entries,
    val pinned: List<ToolId> = listOf(ToolId.TASKS, ToolId.SPEND, ToolId.NOTES),
    val hidden: Set<ToolId> = emptySet(),
) {
    fun visiblePinned(): List<ToolId> = pinned.filter { it !in hidden }.take(MAX_PINNED)

    fun visibleUnpinned(): List<ToolId> {
        val pinnedSet = visiblePinned().toSet()
        return order.filter { it !in hidden && it !in pinnedSet }
    }

    fun togglePin(tool: ToolId): Pair<HomeLayout, Boolean> {
        if (tool in pinned) {
            return copy(pinned = pinned - tool) to true
        }
        if (pinned.size >= MAX_PINNED) {
            return this to false
        }
        return copy(pinned = pinned + tool, hidden = hidden - tool) to true
    }

    fun toggleHidden(tool: ToolId): HomeLayout =
        if (tool in hidden) {
            copy(hidden = hidden - tool)
        } else {
            copy(hidden = hidden + tool, pinned = pinned - tool)
        }

    fun move(tool: ToolId, delta: Int): HomeLayout {
        val index = order.indexOf(tool)
        if (index == -1) return this
        val target = (index + delta).coerceIn(0, order.lastIndex)
        if (target == index) return this
        val mutable = order.toMutableList()
        mutable.removeAt(index)
        mutable.add(target, tool)
        return copy(order = mutable)
    }

    companion object {
        const val MAX_PINNED = 3

        fun encodeCodes(tools: Collection<ToolId>): String =
            tools.joinToString(",") { it.code }

        fun decode(
            orderCsv: String?,
            pinnedCsv: String?,
            hiddenCsv: String?,
        ): HomeLayout {
            val parsedOrder = parseCsv(orderCsv).distinct()
            val fullOrder = parsedOrder + ToolId.entries.filter { it !in parsedOrder }

            val parsedPinned = if (pinnedCsv == null) {
                listOf(ToolId.TASKS, ToolId.SPEND, ToolId.NOTES)
            } else {
                parseCsv(pinnedCsv).distinct().take(MAX_PINNED)
            }

            val parsedHidden = parseCsv(hiddenCsv).toSet()
            return HomeLayout(
                order = fullOrder,
                pinned = parsedPinned.filter { it !in parsedHidden },
                hidden = parsedHidden,
            )
        }

        private fun parseCsv(csv: String?): List<ToolId> {
            if (csv.isNullOrBlank()) return emptyList()
            return csv.split(',')
                .mapNotNull { ToolId.fromCode(it.trim()) }
        }
    }
}
