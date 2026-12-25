package app.swiss.core.backup

import org.json.JSONArray
import org.json.JSONObject

data class BackupSnapshot(
    val exportedAt: String,
    val settings: Map<String, String> = emptyMap(),
    val tasks: List<BackupTask> = emptyList(),
    val habits: List<BackupHabit> = emptyList(),
    val habitChecks: List<BackupHabitCheck> = emptyList(),
    val focusSessions: List<BackupFocusSession> = emptyList(),
    val countdowns: List<BackupCountdown> = emptyList(),
    val accounts: List<BackupAccount> = emptyList(),
    val categories: List<BackupCategory> = emptyList(),
    val transactions: List<BackupTransaction> = emptyList(),
    val splitGroups: List<BackupSplitGroup> = emptyList(),
    val splitMembers: List<BackupSplitMember> = emptyList(),
    val splitExpenses: List<BackupSplitExpense> = emptyList(),
    val splitShares: List<BackupSplitShare> = emptyList(),
    val settlements: List<BackupSettlement> = emptyList(),
    val subscriptions: List<BackupSubscription> = emptyList(),
    val notes: List<BackupNote> = emptyList(),
    val checklistItems: List<BackupChecklistItem> = emptyList(),
    val qrHistory: List<BackupQrHistory> = emptyList(),
    val moods: List<BackupMood> = emptyList(),
    val tallies: List<BackupTally> = emptyList(),
)

data class BackupTask(
    val id: Long,
    val title: String,
    val notes: String?,
    val priority: String,
    val dueAt: Long?,
    val reminderMode: String,
    val done: Boolean,
    val doneAt: Long?,
    val snoozedUntil: Long?,
    val createdAt: Long,
)

data class BackupHabit(val id: Long, val name: String, val createdAt: Long, val archived: Boolean, val sortOrder: Int)
data class BackupHabitCheck(val habitId: Long, val epochDay: Long, val kind: String)
data class BackupFocusSession(
    val id: Long,
    val label: String?,
    val startedAt: Long,
    val plannedMinutes: Int,
    val actualSeconds: Int,
    val completed: Boolean,
    val kind: String,
)
data class BackupCountdown(
    val id: Long,
    val title: String,
    val epochDay: Long,
    val repeatYearly: Boolean,
    val pinned: Boolean,
    val createdAt: Long,
)
data class BackupAccount(val id: Long, val name: String, val type: String, val archived: Boolean)
data class BackupCategory(val id: Long, val name: String, val kind: String, val archived: Boolean, val sortOrder: Int)
data class BackupTransaction(
    val id: Long,
    val amountMinor: Long,
    val kind: String,
    val accountId: Long,
    val categoryId: Long,
    val note: String?,
    val occurredAt: Long,
    val subscriptionId: Long?,
)
data class BackupSplitGroup(val id: Long, val name: String, val createdAt: Long)
data class BackupSplitMember(val id: Long, val groupId: Long, val name: String, val isMe: Boolean)
data class BackupSplitExpense(
    val id: Long,
    val groupId: Long,
    val title: String,
    val amountMinor: Long,
    val paidByMemberId: Long,
    val mode: String,
    val occurredAt: Long,
)
data class BackupSplitShare(val expenseId: Long, val memberId: Long, val shareMinor: Long)
data class BackupSettlement(
    val id: Long,
    val groupId: Long,
    val fromMemberId: Long,
    val toMemberId: Long,
    val amountMinor: Long,
    val method: String,
    val occurredAt: Long,
)
data class BackupSubscription(
    val id: Long,
    val name: String,
    val amountMinor: Long,
    val kind: String,
    val categoryId: Long?,
    val accountId: Long?,
    val cadence: String,
    val interval: Int,
    val anchorEpochDay: Long,
    val nextDueEpochDay: Long,
    val remindDaysBefore: Int,
    val remindTime: Int,
    val reminderMode: String,
    val active: Boolean,
    val createdAt: Long,
)
data class BackupNote(
    val id: Long,
    val title: String,
    val body: String,
    val type: String,
    val tint: String,
    val pinned: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)
data class BackupChecklistItem(val id: Long, val noteId: Long, val text: String, val checked: Boolean, val sortOrder: Int)
data class BackupQrHistory(val id: Long, val type: String, val payload: String, val label: String?, val createdAt: Long)
data class BackupMood(val epochDay: Long, val mood: String, val updatedAt: Long)
data class BackupTally(
    val id: Long,
    val name: String,
    val count: Int,
    val step: Int,
    val target: Int?,
    val dailyReset: Boolean,
    val lastResetEpochDay: Long,
    val sortOrder: Int,
    val createdAt: Long,
)

object BackupCodec {
    const val APP_ID = "swiss"
    const val FORMAT_VERSION = 1
    const val DB_VERSION = 2

    fun encode(snapshot: BackupSnapshot): String {
        val root = JSONObject()
        root.put("app", APP_ID)
        root.put("formatVersion", FORMAT_VERSION)
        root.put("dbVersion", DB_VERSION)
        root.put("exportedAt", snapshot.exportedAt)

        val settingsObj = JSONObject()
        snapshot.settings.forEach { (k, v) -> settingsObj.put(k, v) }
        root.put("settings", settingsObj)

        root.put("tasks", arrayOfObjects(snapshot.tasks) { t ->
            JSONObject()
                .put("id", t.id)
                .put("title", t.title)
                .putOpt("notes", t.notes)
                .put("priority", t.priority)
                .putOpt("dueAt", t.dueAt)
                .put("reminderMode", t.reminderMode)
                .put("done", t.done)
                .putOpt("doneAt", t.doneAt)
                .putOpt("snoozedUntil", t.snoozedUntil)
                .put("createdAt", t.createdAt)
        })
        root.put("habits", arrayOfObjects(snapshot.habits) { h ->
            JSONObject()
                .put("id", h.id)
                .put("name", h.name)
                .put("createdAt", h.createdAt)
                .put("archived", h.archived)
                .put("sortOrder", h.sortOrder)
        })
        root.put("habitChecks", arrayOfObjects(snapshot.habitChecks) { c ->
            JSONObject().put("habitId", c.habitId).put("epochDay", c.epochDay).put("kind", c.kind)
        })
        root.put("focusSessions", arrayOfObjects(snapshot.focusSessions) { f ->
            JSONObject()
                .put("id", f.id)
                .putOpt("label", f.label)
                .put("startedAt", f.startedAt)
                .put("plannedMinutes", f.plannedMinutes)
                .put("actualSeconds", f.actualSeconds)
                .put("completed", f.completed)
                .put("kind", f.kind)
        })
        root.put("countdowns", arrayOfObjects(snapshot.countdowns) { c ->
            JSONObject()
                .put("id", c.id)
                .put("title", c.title)
                .put("epochDay", c.epochDay)
                .put("repeatYearly", c.repeatYearly)
                .put("pinned", c.pinned)
                .put("createdAt", c.createdAt)
        })
        root.put("accounts", arrayOfObjects(snapshot.accounts) { a ->
            JSONObject().put("id", a.id).put("name", a.name).put("type", a.type).put("archived", a.archived)
        })
        root.put("categories", arrayOfObjects(snapshot.categories) { c ->
            JSONObject()
                .put("id", c.id)
                .put("name", c.name)
                .put("kind", c.kind)
                .put("archived", c.archived)
                .put("sortOrder", c.sortOrder)
        })
        root.put("transactions", arrayOfObjects(snapshot.transactions) { t ->
            JSONObject()
                .put("id", t.id)
                .put("amountMinor", t.amountMinor)
                .put("kind", t.kind)
                .put("accountId", t.accountId)
                .put("categoryId", t.categoryId)
                .putOpt("note", t.note)
                .put("occurredAt", t.occurredAt)
                .putOpt("subscriptionId", t.subscriptionId)
        })
        root.put("splitGroups", arrayOfObjects(snapshot.splitGroups) { g ->
            JSONObject().put("id", g.id).put("name", g.name).put("createdAt", g.createdAt)
        })
        root.put("splitMembers", arrayOfObjects(snapshot.splitMembers) { m ->
            JSONObject().put("id", m.id).put("groupId", m.groupId).put("name", m.name).put("isMe", m.isMe)
        })
        root.put("splitExpenses", arrayOfObjects(snapshot.splitExpenses) { e ->
            JSONObject()
                .put("id", e.id)
                .put("groupId", e.groupId)
                .put("title", e.title)
                .put("amountMinor", e.amountMinor)
                .put("paidByMemberId", e.paidByMemberId)
                .put("mode", e.mode)
                .put("occurredAt", e.occurredAt)
        })
        root.put("splitShares", arrayOfObjects(snapshot.splitShares) { s ->
            JSONObject().put("expenseId", s.expenseId).put("memberId", s.memberId).put("shareMinor", s.shareMinor)
        })
        root.put("settlements", arrayOfObjects(snapshot.settlements) { s ->
            JSONObject()
                .put("id", s.id)
                .put("groupId", s.groupId)
                .put("fromMemberId", s.fromMemberId)
                .put("toMemberId", s.toMemberId)
                .put("amountMinor", s.amountMinor)
                .put("method", s.method)
                .put("occurredAt", s.occurredAt)
        })
        root.put("subscriptions", arrayOfObjects(snapshot.subscriptions) { s ->
            JSONObject()
                .put("id", s.id)
                .put("name", s.name)
                .put("amountMinor", s.amountMinor)
                .put("kind", s.kind)
                .putOpt("categoryId", s.categoryId)
                .putOpt("accountId", s.accountId)
                .put("cadence", s.cadence)
                .put("interval", s.interval)
                .put("anchorEpochDay", s.anchorEpochDay)
                .put("nextDueEpochDay", s.nextDueEpochDay)
                .put("remindDaysBefore", s.remindDaysBefore)
                .put("remindTime", s.remindTime)
                .put("reminderMode", s.reminderMode)
                .put("active", s.active)
                .put("createdAt", s.createdAt)
        })
        root.put("notes", arrayOfObjects(snapshot.notes) { n ->
            JSONObject()
                .put("id", n.id)
                .put("title", n.title)
                .put("body", n.body)
                .put("type", n.type)
                .put("tint", n.tint)
                .put("pinned", n.pinned)
                .put("createdAt", n.createdAt)
                .put("updatedAt", n.updatedAt)
        })
        root.put("checklistItems", arrayOfObjects(snapshot.checklistItems) { i ->
            JSONObject()
                .put("id", i.id)
                .put("noteId", i.noteId)
                .put("text", i.text)
                .put("checked", i.checked)
                .put("sortOrder", i.sortOrder)
        })
        root.put("qrHistory", arrayOfObjects(snapshot.qrHistory) { q ->
            JSONObject()
                .put("id", q.id)
                .put("type", q.type)
                .put("payload", q.payload)
                .putOpt("label", q.label)
                .put("createdAt", q.createdAt)
        })
        root.put("moods", arrayOfObjects(snapshot.moods) { m ->
            JSONObject().put("epochDay", m.epochDay).put("mood", m.mood).put("updatedAt", m.updatedAt)
        })
        root.put("tallies", arrayOfObjects(snapshot.tallies) { t ->
            JSONObject()
                .put("id", t.id)
                .put("name", t.name)
                .put("count", t.count)
                .put("step", t.step)
                .putOpt("target", t.target)
                .put("dailyReset", t.dailyReset)
                .put("lastResetEpochDay", t.lastResetEpochDay)
                .put("sortOrder", t.sortOrder)
                .put("createdAt", t.createdAt)
        })

        return root.toString(2)
    }

    fun decode(json: String): Result<BackupSnapshot> = runCatching {
        val root = JSONObject(json)
        val app = root.optString("app", "")
        require(app == APP_ID) { "Not a Swiss backup file" }
        val version = root.optInt("formatVersion", -1)
        require(version in 1..FORMAT_VERSION) {
            if (version > FORMAT_VERSION) "Backup was made by a newer version of Swiss" else "Invalid backup format"
        }

        val settingsMap = linkedMapOf<String, String>()
        val settingsObj = root.optJSONObject("settings")
        if (settingsObj != null) {
            val keys = settingsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                settingsMap[key] = settingsObj.optString(key, "")
            }
        }

        BackupSnapshot(
            exportedAt = root.optString("exportedAt", ""),
            settings = settingsMap,
            tasks = mapArray(root, "tasks") { o ->
                BackupTask(
                    id = o.getLong("id"),
                    title = o.getString("title"),
                    notes = o.optNullableString("notes"),
                    priority = o.getString("priority"),
                    dueAt = o.optNullableLong("dueAt"),
                    reminderMode = o.getString("reminderMode"),
                    done = o.getBoolean("done"),
                    doneAt = o.optNullableLong("doneAt"),
                    snoozedUntil = o.optNullableLong("snoozedUntil"),
                    createdAt = o.getLong("createdAt"),
                )
            },
            habits = mapArray(root, "habits") { o ->
                BackupHabit(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    createdAt = o.getLong("createdAt"),
                    archived = o.getBoolean("archived"),
                    sortOrder = o.getInt("sortOrder"),
                )
            },
            habitChecks = mapArray(root, "habitChecks") { o ->
                BackupHabitCheck(
                    habitId = o.getLong("habitId"),
                    epochDay = o.getLong("epochDay"),
                    kind = o.getString("kind"),
                )
            },
            focusSessions = mapArray(root, "focusSessions") { o ->
                BackupFocusSession(
                    id = o.getLong("id"),
                    label = o.optNullableString("label"),
                    startedAt = o.getLong("startedAt"),
                    plannedMinutes = o.getInt("plannedMinutes"),
                    actualSeconds = o.getInt("actualSeconds"),
                    completed = o.getBoolean("completed"),
                    kind = o.getString("kind"),
                )
            },
            countdowns = mapArray(root, "countdowns") { o ->
                BackupCountdown(
                    id = o.getLong("id"),
                    title = o.getString("title"),
                    epochDay = o.getLong("epochDay"),
                    repeatYearly = o.getBoolean("repeatYearly"),
                    pinned = o.getBoolean("pinned"),
                    createdAt = o.getLong("createdAt"),
                )
            },
            accounts = mapArray(root, "accounts") { o ->
                BackupAccount(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    type = o.getString("type"),
                    archived = o.getBoolean("archived"),
                )
            },
            categories = mapArray(root, "categories") { o ->
                BackupCategory(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    kind = o.getString("kind"),
                    archived = o.getBoolean("archived"),
                    sortOrder = o.getInt("sortOrder"),
                )
            },
            transactions = mapArray(root, "transactions") { o ->
                BackupTransaction(
                    id = o.getLong("id"),
                    amountMinor = o.getLong("amountMinor"),
                    kind = o.getString("kind"),
                    accountId = o.getLong("accountId"),
                    categoryId = o.getLong("categoryId"),
                    note = o.optNullableString("note"),
                    occurredAt = o.getLong("occurredAt"),
                    subscriptionId = o.optNullableLong("subscriptionId"),
                )
            },
            splitGroups = mapArray(root, "splitGroups") { o ->
                BackupSplitGroup(o.getLong("id"), o.getString("name"), o.getLong("createdAt"))
            },
            splitMembers = mapArray(root, "splitMembers") { o ->
                BackupSplitMember(o.getLong("id"), o.getLong("groupId"), o.getString("name"), o.getBoolean("isMe"))
            },
            splitExpenses = mapArray(root, "splitExpenses") { o ->
                BackupSplitExpense(
                    id = o.getLong("id"),
                    groupId = o.getLong("groupId"),
                    title = o.getString("title"),
                    amountMinor = o.getLong("amountMinor"),
                    paidByMemberId = o.getLong("paidByMemberId"),
                    mode = o.getString("mode"),
                    occurredAt = o.getLong("occurredAt"),
                )
            },
            splitShares = mapArray(root, "splitShares") { o ->
                BackupSplitShare(o.getLong("expenseId"), o.getLong("memberId"), o.getLong("shareMinor"))
            },
            settlements = mapArray(root, "settlements") { o ->
                BackupSettlement(
                    id = o.getLong("id"),
                    groupId = o.getLong("groupId"),
                    fromMemberId = o.getLong("fromMemberId"),
                    toMemberId = o.getLong("toMemberId"),
                    amountMinor = o.getLong("amountMinor"),
                    method = o.getString("method"),
                    occurredAt = o.getLong("occurredAt"),
                )
            },
            subscriptions = mapArray(root, "subscriptions") { o ->
                BackupSubscription(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    amountMinor = o.getLong("amountMinor"),
                    kind = o.getString("kind"),
                    categoryId = o.optNullableLong("categoryId"),
                    accountId = o.optNullableLong("accountId"),
                    cadence = o.getString("cadence"),
                    interval = o.getInt("interval"),
                    anchorEpochDay = o.getLong("anchorEpochDay"),
                    nextDueEpochDay = o.getLong("nextDueEpochDay"),
                    remindDaysBefore = o.getInt("remindDaysBefore"),
                    remindTime = o.getInt("remindTime"),
                    reminderMode = o.getString("reminderMode"),
                    active = o.getBoolean("active"),
                    createdAt = o.getLong("createdAt"),
                )
            },
            notes = mapArray(root, "notes") { o ->
                BackupNote(
                    id = o.getLong("id"),
                    title = o.getString("title"),
                    body = o.getString("body"),
                    type = o.getString("type"),
                    tint = o.getString("tint"),
                    pinned = o.getBoolean("pinned"),
                    createdAt = o.getLong("createdAt"),
                    updatedAt = o.getLong("updatedAt"),
                )
            },
            checklistItems = mapArray(root, "checklistItems") { o ->
                BackupChecklistItem(
                    id = o.getLong("id"),
                    noteId = o.getLong("noteId"),
                    text = o.getString("text"),
                    checked = o.getBoolean("checked"),
                    sortOrder = o.getInt("sortOrder"),
                )
            },
            qrHistory = mapArray(root, "qrHistory") { o ->
                BackupQrHistory(
                    id = o.getLong("id"),
                    type = o.getString("type"),
                    payload = o.getString("payload"),
                    label = o.optNullableString("label"),
                    createdAt = o.getLong("createdAt"),
                )
            },
            moods = mapArray(root, "moods") { o ->
                BackupMood(o.getLong("epochDay"), o.getString("mood"), o.getLong("updatedAt"))
            },
            tallies = mapArray(root, "tallies") { o ->
                BackupTally(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    count = o.getInt("count"),
                    step = o.getInt("step"),
                    target = if (!o.has("target") || o.isNull("target")) null else o.getInt("target"),
                    dailyReset = o.getBoolean("dailyReset"),
                    lastResetEpochDay = o.getLong("lastResetEpochDay"),
                    sortOrder = o.getInt("sortOrder"),
                    createdAt = o.getLong("createdAt"),
                )
            },
        )
    }

    private fun <T> arrayOfObjects(items: List<T>, mapper: (T) -> JSONObject): JSONArray {
        val arr = JSONArray()
        items.forEach { arr.put(mapper(it)) }
        return arr
    }

    private fun <T> mapArray(root: JSONObject, key: String, mapper: (JSONObject) -> T): List<T> {
        val arr = root.optJSONArray(key) ?: return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                add(mapper(arr.getJSONObject(i)))
            }
        }
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else getString(key)

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (!has(key) || isNull(key)) null else getLong(key)
}
