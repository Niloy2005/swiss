package app.swiss.feature.subscriptions.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import app.swiss.core.money.MoneyFormatter
import app.swiss.core.navigation.Route
import app.swiss.core.notify.ReminderAction
import app.swiss.core.notify.ReminderKey
import app.swiss.core.notify.ReminderMode
import app.swiss.core.notify.ReminderScheduler
import app.swiss.core.notify.ReminderSource
import app.swiss.core.notify.ReminderSourceHandler
import app.swiss.core.notify.ScheduledReminder
import app.swiss.core.search.GlobalSearch
import app.swiss.core.search.SearchHit
import app.swiss.core.search.SearchProvider
import app.swiss.core.settings.Settings
import app.swiss.core.time.Cadence
import app.swiss.core.time.Recurrence
import app.swiss.feature.home.ToolId
import app.swiss.feature.spend.data.SpendRepository
import app.swiss.feature.spend.data.TransactionEntity
import app.swiss.feature.spend.domain.SpendKind
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val amountMinor: Long,
    val kindCode: String = SpendKind.EXPENSE.code,
    val categoryId: Long? = null,
    val accountId: Long? = null,
    val cadenceCode: String = Cadence.MONTHLY.code,
    val interval: Int = 1,
    val anchorEpochDay: Long,
    val nextDueEpochDay: Long,
    val remindDaysBefore: Int = 1,
    val remindTime: Int = 9 * 60,
    val reminderModeCode: String = ReminderMode.NOTIFICATION.code,
    val active: Boolean = true,
    val createdAt: Long,
)

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions ORDER BY active DESC, nextDueEpochDay ASC")
    fun observeAll(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions")
    suspend fun getAll(): List<SubscriptionEntity>

    @Query("SELECT * FROM subscriptions WHERE active = 1")
    suspend fun getActive(): List<SubscriptionEntity>

    @Query("SELECT * FROM subscriptions WHERE id = :id")
    suspend fun getById(id: Long): SubscriptionEntity?

    @Query("SELECT * FROM subscriptions WHERE name LIKE :pattern ESCAPE '\\' LIMIT :limit")
    suspend fun search(pattern: String, limit: Int): List<SubscriptionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SubscriptionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<SubscriptionEntity>)

    @Update
    suspend fun update(entity: SubscriptionEntity)

    @Query("DELETE FROM subscriptions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM subscriptions")
    suspend fun deleteAll()
}

class SubscriptionRepository(
    private val dao: SubscriptionDao,
    private val spendRepository: SpendRepository,
    private val scheduler: ReminderScheduler,
    private val settings: Settings,
    private val clock: Clock,
) : ReminderSourceHandler, SearchProvider {

    override val source: ReminderSource = ReminderSource.SUBSCRIPTION

    fun observeAll(): Flow<List<SubscriptionEntity>> = dao.observeAll()
    suspend fun getById(id: Long): SubscriptionEntity? = dao.getById(id)

    suspend fun save(entity: SubscriptionEntity): Long {
        val id = if (entity.id == 0L) dao.insert(entity) else {
            dao.update(entity)
            entity.id
        }
        syncReminder(entity.copy(id = id))
        return id
    }

    suspend fun setActive(id: Long, active: Boolean) {
        val sub = dao.getById(id) ?: return
        val updated = sub.copy(active = active)
        dao.update(updated)
        syncReminder(updated)
    }

    suspend fun markPaid(id: Long): Long? {
        val sub = dao.getById(id) ?: return null
        val kind = SpendKind.fromCode(sub.kindCode)
        val accountId = sub.accountId ?: spendRepository.defaultCashAccountId()
        val categoryId = sub.categoryId ?: spendRepository.defaultBillsCategoryId(kind)

        val txnId = spendRepository.saveTransaction(
            TransactionEntity(
                amountMinor = sub.amountMinor,
                kindCode = sub.kindCode,
                accountId = accountId,
                categoryId = categoryId,
                note = sub.name,
                occurredAt = clock.millis(),
                subscriptionId = sub.id,
            ),
        )

        val nextDue = Recurrence.nextDue(
            anchor = LocalDate.ofEpochDay(sub.anchorEpochDay),
            cadence = Cadence.fromCode(sub.cadenceCode),
            interval = sub.interval,
            after = LocalDate.ofEpochDay(sub.nextDueEpochDay),
        )
        val updated = sub.copy(nextDueEpochDay = nextDue.toEpochDay())
        dao.update(updated)
        syncReminder(updated)
        return txnId
    }

    suspend fun delete(id: Long) {
        scheduler.cancel(ReminderKey(ReminderSource.SUBSCRIPTION, id))
        dao.deleteById(id)
    }

    override suspend fun pendingReminders(): List<ScheduledReminder> {
        val snap = settings.readSnapshot()
        return dao.getActive().mapNotNull { sub ->
            val mode = ReminderMode.fromCode(sub.reminderModeCode)
            if (mode == ReminderMode.NONE) return@mapNotNull null
            val trigger = reminderInstant(sub)
            val amountStr = MoneyFormatter.format(sub.amountMinor, snap.currency, snap.hideAmounts)
            val whenLabel = when (sub.remindDaysBefore) {
                0 -> "due today"
                1 -> "due tomorrow"
                else -> "due in ${sub.remindDaysBefore} days"
            }
            ScheduledReminder(
                key = ReminderKey(ReminderSource.SUBSCRIPTION, sub.id),
                triggerAtMillis = trigger.toEpochMilli(),
                mode = mode,
                title = sub.name,
                text = "$amountStr $whenLabel",
            )
        }
    }

    override suspend fun onAction(id: Long, action: ReminderAction, snoozedUntilMillis: Long?) {
        if (action == ReminderAction.MARK_PAID) {
            markPaid(id)
        }
    }

    override suspend fun search(query: String, limit: Int): List<SearchHit> {
        val pattern = "%${GlobalSearch.escapeLike(query)}%"
        return dao.search(pattern, limit).map { sub ->
            SearchHit(
                tool = ToolId.SUBSCRIPTIONS,
                title = sub.name,
                subtitle = Cadence.fromCode(sub.cadenceCode).label,
                route = Route.SubscriptionEdit(sub.id),
            )
        }
    }

    private fun syncReminder(sub: SubscriptionEntity) {
        val key = ReminderKey(ReminderSource.SUBSCRIPTION, sub.id)
        val mode = ReminderMode.fromCode(sub.reminderModeCode)
        if (!sub.active || mode == ReminderMode.NONE) {
            scheduler.cancel(key)
            return
        }
        val trigger = reminderInstant(sub)
        if (trigger.toEpochMilli() <= clock.millis()) {
            scheduler.cancel(key)
            return
        }
        val snap = settings.readSnapshot()
        val amountStr = MoneyFormatter.format(sub.amountMinor, snap.currency, snap.hideAmounts)
        val whenLabel = when (sub.remindDaysBefore) {
            0 -> "due today"
            1 -> "due tomorrow"
            else -> "due in ${sub.remindDaysBefore} days"
        }
        scheduler.schedule(
            key = key,
            at = trigger,
            mode = mode,
            title = sub.name,
            text = "$amountStr $whenLabel",
        )
    }

    private fun reminderInstant(sub: SubscriptionEntity): Instant {
        val remindDate = LocalDate.ofEpochDay(sub.nextDueEpochDay).minusDays(sub.remindDaysBefore.toLong())
        val hour = (sub.remindTime / 60).coerceIn(0, 23)
        val minute = (sub.remindTime % 60).coerceIn(0, 59)
        return remindDate.atTime(LocalTime.of(hour, minute)).atZone(ZoneId.systemDefault()).toInstant()
    }
}
