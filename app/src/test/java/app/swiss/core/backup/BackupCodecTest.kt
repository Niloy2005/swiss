package app.swiss.core.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    @Test
    fun roundTripsFullSnapshotWithUnicodeAndNulls() {
        val original = BackupSnapshot(
            exportedAt = "2026-12-25T12:00:00+06:00",
            settings = mapOf("theme.palette" to "paper", "money.currency" to "BDT"),
            tasks = listOf(BackupTask(1L, "Buy café ৳ 🧾", null, "high", 1767000000000L, "alarm", false, null, null, 1766900000000L)),
            habits = listOf(BackupHabit(1L, "Read", 100L, false, 0)),
            habitChecks = listOf(BackupHabitCheck(1L, 20000L, "done")),
            focusSessions = listOf(BackupFocusSession(1L, null, 1000L, 25, 1500, true, "focus")),
            countdowns = listOf(BackupCountdown(1L, "Trip", 20500L, true, true, 100L)),
            accounts = listOf(BackupAccount(1L, "Cash", "cash", false)),
            categories = listOf(BackupCategory(1L, "Food", "expense", false, 0)),
            transactions = listOf(BackupTransaction(1L, 0L, "expense", 1L, 1L, "Free sample", 1000L, null)),
            splitGroups = listOf(BackupSplitGroup(1L, "Goa", 100L)),
            splitMembers = listOf(BackupSplitMember(1L, 1L, "Me", true)),
            splitExpenses = listOf(BackupSplitExpense(1L, 1L, "Dinner", 3000L, 1L, "equal", 200L)),
            splitShares = listOf(BackupSplitShare(1L, 1L, 3000L)),
            settlements = listOf(BackupSettlement(1L, 1L, 1L, 1L, 0L, "cash", 300L)),
            subscriptions = listOf(BackupSubscription(1L, "Music", 19900L, "expense", 1L, 1L, "monthly", 1, 20000L, 20031L, 1, 540, "notification", true, 100L)),
            notes = listOf(BackupNote(1L, "Ideas", "Line 1", "note", "sand", true, 100L, 200L)),
            checklistItems = listOf(BackupChecklistItem(1L, 1L, "Item 1", false, 0)),
            qrHistory = listOf(BackupQrHistory(1L, "url", "https://example.com", null, 100L)),
            moods = listOf(BackupMood(20000L, "locked_in", 100L)),
            tallies = listOf(BackupTally(1L, "Water", 5, 1, 8, true, 20000L, 0, 100L)),
        )

        val encoded = BackupCodec.encode(original)
        val decoded = BackupCodec.decode(encoded)
        assertTrue(decoded.isSuccess)
        assertEquals(original, decoded.getOrThrow())
    }

    @Test
    fun rejectsInvalidAppNewerVersionAndMalformedJsonWithoutThrowing() {
        assertTrue(BackupCodec.decode("""{"app":"other","formatVersion":1}""").isFailure)
        val newer = BackupCodec.decode("""{"app":"swiss","formatVersion":2}""")
        assertTrue(newer.isFailure)
        assertTrue(newer.exceptionOrNull()?.message?.contains("newer") == true)
        assertTrue(BackupCodec.decode("{not json").isFailure)
    }

    @Test
    fun decodesV1BackupWithoutTalliesKey() {
        val v1Json = """
            {
              "app": "swiss",
              "formatVersion": 1,
              "dbVersion": 1,
              "exportedAt": "2026-12-25T12:00:00+06:00",
              "settings": {"theme.palette": "paper"},
              "tasks": []
            }
        """.trimIndent()
        val decoded = BackupCodec.decode(v1Json)
        assertTrue(decoded.isSuccess)
        assertEquals(emptyList<BackupTally>(), decoded.getOrThrow().tallies)
    }
}
