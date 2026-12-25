package app.swiss.core.backup

import androidx.room.withTransaction
import app.swiss.core.data.MoodEntity
import app.swiss.core.data.SwissDatabase
import app.swiss.core.notify.ReminderScheduler
import app.swiss.core.settings.Settings
import app.swiss.feature.countdowns.data.CountdownEntity
import app.swiss.feature.focus.data.FocusSessionEntity
import app.swiss.feature.habits.data.HabitCheckEntity
import app.swiss.feature.habits.data.HabitEntity
import app.swiss.feature.notes.data.ChecklistItemEntity
import app.swiss.feature.notes.data.NoteEntity
import app.swiss.feature.qr.data.QrHistoryEntity
import app.swiss.feature.spend.data.AccountEntity
import app.swiss.feature.spend.data.CategoryEntity
import app.swiss.feature.spend.data.TransactionEntity
import app.swiss.feature.split.data.SettlementEntity
import app.swiss.feature.split.data.SplitExpenseEntity
import app.swiss.feature.split.data.SplitGroupEntity
import app.swiss.feature.split.data.SplitMemberEntity
import app.swiss.feature.split.data.SplitShareEntity
import app.swiss.feature.subscriptions.data.SubscriptionEntity
import app.swiss.feature.tally.data.TallyEntity
import app.swiss.feature.tasks.data.TaskEntity
import java.time.Clock
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class BackupRepository(
    private val db: SwissDatabase,
    private val settings: Settings,
    private val reminderScheduler: ReminderScheduler,
    private val clock: Clock,
) {
    suspend fun exportJson(): String {
        val snapshot = BackupSnapshot(
            exportedAt = ZonedDateTime.now(clock).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
            settings = settings.exportBackupMap(),
            tasks = db.taskDao().getAll().map {
                BackupTask(it.id, it.title, it.notes, it.priorityCode, it.dueAt, it.reminderModeCode, it.done, it.doneAt, it.snoozedUntil, it.createdAt)
            },
            habits = db.habitDao().getAllHabits().map {
                BackupHabit(it.id, it.name, it.createdAt, it.archived, it.sortOrder)
            },
            habitChecks = db.habitDao().getAllChecks().map {
                BackupHabitCheck(it.habitId, it.epochDay, it.kindCode)
            },
            focusSessions = db.focusDao().getAll().map {
                BackupFocusSession(it.id, it.label, it.startedAt, it.plannedMinutes, it.actualSeconds, it.completed, it.kindCode)
            },
            countdowns = db.countdownDao().getAll().map {
                BackupCountdown(it.id, it.title, it.epochDay, it.repeatYearly, it.pinned, it.createdAt)
            },
            accounts = db.spendDao().getAllAccounts().map {
                BackupAccount(it.id, it.name, it.typeCode, it.archived)
            },
            categories = db.spendDao().getAllCategories().map {
                BackupCategory(it.id, it.name, it.kindCode, it.archived, it.sortOrder)
            },
            transactions = db.spendDao().getAllTransactions().map {
                BackupTransaction(it.id, it.amountMinor, it.kindCode, it.accountId, it.categoryId, it.note, it.occurredAt, it.subscriptionId)
            },
            splitGroups = db.splitDao().getAllGroups().map {
                BackupSplitGroup(it.id, it.name, it.createdAt)
            },
            splitMembers = db.splitDao().getAllMembers().map {
                BackupSplitMember(it.id, it.groupId, it.name, it.isMe)
            },
            splitExpenses = db.splitDao().getAllExpenses().map {
                BackupSplitExpense(it.id, it.groupId, it.title, it.amountMinor, it.paidByMemberId, it.modeCode, it.occurredAt)
            },
            splitShares = db.splitDao().getAllShares().map {
                BackupSplitShare(it.expenseId, it.memberId, it.shareMinor)
            },
            settlements = db.splitDao().getAllSettlements().map {
                BackupSettlement(it.id, it.groupId, it.fromMemberId, it.toMemberId, it.amountMinor, it.methodCode, it.occurredAt)
            },
            subscriptions = db.subscriptionDao().getAll().map {
                BackupSubscription(
                    it.id, it.name, it.amountMinor, it.kindCode, it.categoryId, it.accountId,
                    it.cadenceCode, it.interval, it.anchorEpochDay, it.nextDueEpochDay,
                    it.remindDaysBefore, it.remindTime, it.reminderModeCode, it.active, it.createdAt,
                )
            },
            notes = db.notesDao().getAllNotes().map {
                BackupNote(it.id, it.title, it.body, it.typeCode, it.tintCode, it.pinned, it.createdAt, it.updatedAt)
            },
            checklistItems = db.notesDao().getAllChecklistItems().map {
                BackupChecklistItem(it.id, it.noteId, it.text, it.checked, it.sortOrder)
            },
            qrHistory = db.qrDao().getAll().map {
                BackupQrHistory(it.id, it.typeCode, it.payload, it.label, it.createdAt)
            },
            moods = db.moodDao().getAll().map {
                BackupMood(it.epochDay, it.moodCode, it.updatedAt)
            },
            tallies = db.tallyDao().getAll().map {
                BackupTally(it.id, it.name, it.count, it.step, it.target, it.dailyReset, it.lastResetEpochDay, it.sortOrder, it.createdAt)
            },
        )
        return BackupCodec.encode(snapshot)
    }

    suspend fun importSnapshot(snapshot: BackupSnapshot) {
        db.withTransaction {
            db.taskDao().deleteAll()
            db.habitDao().deleteAllChecks()
            db.habitDao().deleteAllHabits()
            db.focusDao().deleteAll()
            db.countdownDao().deleteAll()
            db.spendDao().deleteAllTransactions()
            db.spendDao().deleteAllCategories()
            db.spendDao().deleteAllAccounts()
            db.splitDao().deleteAllSettlements()
            db.splitDao().deleteAllShares()
            db.splitDao().deleteAllExpenses()
            db.splitDao().deleteAllMembers()
            db.splitDao().deleteAllGroups()
            db.subscriptionDao().deleteAll()
            db.notesDao().deleteAllChecklistItems()
            db.notesDao().deleteAllNotes()
            db.qrDao().deleteAll()
            db.moodDao().deleteAll()
            db.tallyDao().deleteAll()

            db.taskDao().insertAll(snapshot.tasks.map {
                TaskEntity(it.id, it.title, it.notes, it.priority, it.dueAt, it.reminderMode, it.done, it.doneAt, it.snoozedUntil, it.createdAt)
            })
            db.habitDao().insertHabits(snapshot.habits.map {
                HabitEntity(it.id, it.name, it.createdAt, it.archived, it.sortOrder)
            })
            db.habitDao().insertChecks(snapshot.habitChecks.map {
                HabitCheckEntity(it.habitId, it.epochDay, it.kind)
            })
            db.focusDao().insertAll(snapshot.focusSessions.map {
                FocusSessionEntity(it.id, it.label, it.startedAt, it.plannedMinutes, it.actualSeconds, it.completed, it.kind)
            })
            db.countdownDao().insertAll(snapshot.countdowns.map {
                CountdownEntity(it.id, it.title, it.epochDay, it.repeatYearly, it.pinned, it.createdAt)
            })
            db.spendDao().insertAccounts(snapshot.accounts.map {
                AccountEntity(it.id, it.name, it.type, it.archived)
            })
            db.spendDao().insertCategories(snapshot.categories.map {
                CategoryEntity(it.id, it.name, it.kind, it.archived, it.sortOrder)
            })
            db.spendDao().insertTransactions(snapshot.transactions.map {
                TransactionEntity(it.id, it.amountMinor, it.kind, it.accountId, it.categoryId, it.note, it.occurredAt, it.subscriptionId)
            })
            db.splitDao().insertGroups(snapshot.splitGroups.map {
                SplitGroupEntity(it.id, it.name, it.createdAt)
            })
            db.splitDao().insertMembers(snapshot.splitMembers.map {
                SplitMemberEntity(it.id, it.groupId, it.name, it.isMe)
            })
            db.splitDao().insertExpenses(snapshot.splitExpenses.map {
                SplitExpenseEntity(it.id, it.groupId, it.title, it.amountMinor, it.paidByMemberId, it.mode, it.occurredAt)
            })
            db.splitDao().insertShares(snapshot.splitShares.map {
                SplitShareEntity(it.expenseId, it.memberId, it.shareMinor)
            })
            db.splitDao().insertSettlements(snapshot.settlements.map {
                SettlementEntity(it.id, it.groupId, it.fromMemberId, it.toMemberId, it.amountMinor, it.method, it.occurredAt)
            })
            db.subscriptionDao().insertAll(snapshot.subscriptions.map {
                SubscriptionEntity(
                    it.id, it.name, it.amountMinor, it.kind, it.categoryId, it.accountId,
                    it.cadence, it.interval, it.anchorEpochDay, it.nextDueEpochDay,
                    it.remindDaysBefore, it.remindTime, it.reminderMode, it.active, it.createdAt,
                )
            })
            db.notesDao().insertNotes(snapshot.notes.map {
                NoteEntity(it.id, it.title, it.body, it.type, it.tint, it.pinned, it.createdAt, it.updatedAt)
            })
            db.notesDao().insertChecklistItems(snapshot.checklistItems.map {
                ChecklistItemEntity(it.id, it.noteId, it.text, it.checked, it.sortOrder)
            })
            db.qrDao().insertAll(snapshot.qrHistory.map {
                QrHistoryEntity(it.id, it.type, it.payload, it.label, it.createdAt)
            })
            db.moodDao().insertAll(snapshot.moods.map {
                MoodEntity(it.epochDay, it.mood, it.updatedAt)
            })
            db.tallyDao().insertAll(snapshot.tallies.map {
                TallyEntity(it.id, it.name, it.count, it.step, it.target, it.dailyReset, it.lastResetEpochDay, it.sortOrder, it.createdAt)
            })
        }
        settings.importBackupMap(snapshot.settings)
        reminderScheduler.rescheduleAll()
    }
}
