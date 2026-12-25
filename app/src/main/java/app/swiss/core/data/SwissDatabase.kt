package app.swiss.core.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import app.swiss.feature.countdowns.data.CountdownDao
import app.swiss.feature.countdowns.data.CountdownEntity
import app.swiss.feature.focus.data.FocusDao
import app.swiss.feature.focus.data.FocusSessionEntity
import app.swiss.feature.habits.data.HabitCheckEntity
import app.swiss.feature.habits.data.HabitDao
import app.swiss.feature.habits.data.HabitEntity
import app.swiss.feature.notes.data.ChecklistItemEntity
import app.swiss.feature.notes.data.NoteEntity
import app.swiss.feature.notes.data.NotesDao
import app.swiss.feature.qr.data.QrDao
import app.swiss.feature.qr.data.QrHistoryEntity
import app.swiss.feature.spend.data.AccountEntity
import app.swiss.feature.spend.data.CategoryEntity
import app.swiss.feature.spend.data.SpendDao
import app.swiss.feature.spend.data.TransactionEntity
import app.swiss.feature.split.data.SettlementEntity
import app.swiss.feature.split.data.SplitDao
import app.swiss.feature.split.data.SplitExpenseEntity
import app.swiss.feature.split.data.SplitGroupEntity
import app.swiss.feature.split.data.SplitMemberEntity
import app.swiss.feature.split.data.SplitShareEntity
import app.swiss.feature.subscriptions.data.SubscriptionDao
import app.swiss.feature.subscriptions.data.SubscriptionEntity
import app.swiss.feature.tally.data.TallyDao
import app.swiss.feature.tally.data.TallyEntity
import app.swiss.feature.tasks.data.TaskDao
import app.swiss.feature.tasks.data.TaskEntity
import app.swiss.feature.vault.data.VaultDao
import app.swiss.feature.vault.data.VaultEntryEntity

@Database(
    entities = [
        MoodEntity::class,
        TaskEntity::class,
        HabitEntity::class,
        HabitCheckEntity::class,
        FocusSessionEntity::class,
        CountdownEntity::class,
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        SplitGroupEntity::class,
        SplitMemberEntity::class,
        SplitExpenseEntity::class,
        SplitShareEntity::class,
        SettlementEntity::class,
        SubscriptionEntity::class,
        NoteEntity::class,
        ChecklistItemEntity::class,
        QrHistoryEntity::class,
        VaultEntryEntity::class,
        TallyEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class SwissDatabase : RoomDatabase() {
    abstract fun moodDao(): MoodDao
    abstract fun taskDao(): TaskDao
    abstract fun habitDao(): HabitDao
    abstract fun focusDao(): FocusDao
    abstract fun countdownDao(): CountdownDao
    abstract fun spendDao(): SpendDao
    abstract fun splitDao(): SplitDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun notesDao(): NotesDao
    abstract fun qrDao(): QrDao
    abstract fun vaultDao(): VaultDao
    abstract fun tallyDao(): TallyDao

    companion object {
        private const val DB_NAME = "swiss.db"

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tallies` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `count` INTEGER NOT NULL,
                        `step` INTEGER NOT NULL,
                        `target` INTEGER,
                        `dailyReset` INTEGER NOT NULL,
                        `lastResetEpochDay` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        fun build(context: Context): SwissDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                SwissDatabase::class.java,
                DB_NAME,
            )
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
