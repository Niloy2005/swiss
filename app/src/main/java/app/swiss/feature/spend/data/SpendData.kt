package app.swiss.feature.spend.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import app.swiss.core.navigation.Route
import app.swiss.core.search.GlobalSearch
import app.swiss.core.search.SearchHit
import app.swiss.core.search.SearchProvider
import app.swiss.feature.home.ToolId
import app.swiss.feature.spend.domain.AccountType
import app.swiss.feature.spend.domain.SpendKind
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val typeCode: String = AccountType.CASH.code,
    val archived: Boolean = false,
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val kindCode: String = SpendKind.EXPENSE.code,
    val archived: Boolean = false,
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "transactions",
    indices = [
        Index("occurredAt"),
        Index("categoryId"),
        Index("accountId"),
    ],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val amountMinor: Long,
    val kindCode: String = SpendKind.EXPENSE.code,
    val accountId: Long,
    val categoryId: Long,
    val note: String? = null,
    val occurredAt: Long,
    val subscriptionId: Long? = null,
)

@Dao
interface SpendDao {
    @Query("SELECT * FROM accounts ORDER BY archived ASC, id ASC")
    fun observeAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts")
    suspend fun getAllAccounts(): List<AccountEntity>

    @Query("SELECT * FROM categories ORDER BY archived ASC, sortOrder ASC, id ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories")
    suspend fun getAllCategories(): List<CategoryEntity>

    @Query("SELECT * FROM transactions ORDER BY occurredAt DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY occurredAt DESC")
    suspend fun getAllTransactions(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Long): TransactionEntity?

    @Query("SELECT COUNT(*) FROM transactions WHERE accountId = :accountId")
    suspend fun countTransactionsForAccount(accountId: Long): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :categoryId")
    suspend fun countTransactionsForCategory(categoryId: Long): Int

    @Query("SELECT * FROM transactions WHERE note LIKE :pattern ESCAPE '\\' ORDER BY occurredAt DESC LIMIT :limit")
    suspend fun searchTransactions(pattern: String, limit: Int): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(entity: AccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(entities: List<AccountEntity>)

    @Update
    suspend fun updateAccount(entity: AccountEntity)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteAccountById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(entity: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(entities: List<CategoryEntity>)

    @Update
    suspend fun updateCategory(entity: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(entity: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(entities: List<TransactionEntity>)

    @Update
    suspend fun updateTransaction(entity: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Query("DELETE FROM categories")
    suspend fun deleteAllCategories()

    @Query("DELETE FROM accounts")
    suspend fun deleteAllAccounts()
}

class SpendRepository(
    private val dao: SpendDao,
) : SearchProvider {

    fun observeAccounts(): Flow<List<AccountEntity>> = dao.observeAccounts()
    fun observeCategories(): Flow<List<CategoryEntity>> = dao.observeCategories()
    fun observeTransactions(): Flow<List<TransactionEntity>> = dao.observeTransactions()

    suspend fun getTransactionById(id: Long): TransactionEntity? = dao.getTransactionById(id)

    suspend fun ensureSeeded() {
        if (dao.getAllAccounts().isEmpty()) {
            dao.insertAccount(AccountEntity(name = "Cash", typeCode = AccountType.CASH.code))
        }
        if (dao.getAllCategories().isEmpty()) {
            val expenseNames = listOf("Food", "Transport", "Shopping", "Bills", "Health", "Entertainment", "Other")
            val incomeNames = listOf("Salary", "Gift", "Other")
            val seeds = expenseNames.mapIndexed { idx, name ->
                CategoryEntity(name = name, kindCode = SpendKind.EXPENSE.code, sortOrder = idx)
            } + incomeNames.mapIndexed { idx, name ->
                CategoryEntity(name = name, kindCode = SpendKind.INCOME.code, sortOrder = idx)
            }
            dao.insertCategories(seeds)
        }
    }

    suspend fun defaultCashAccountId(): Long {
        ensureSeeded()
        val accounts = dao.getAllAccounts()
        return accounts.firstOrNull { !it.archived && it.name.equals("Cash", ignoreCase = true) }?.id
            ?: accounts.first().id
    }

    suspend fun defaultBillsCategoryId(kind: SpendKind): Long {
        ensureSeeded()
        val cats = dao.getAllCategories().filter { it.kindCode == kind.code && !it.archived }
        return cats.firstOrNull { it.name.equals("Bills", ignoreCase = true) }?.id
            ?: cats.firstOrNull()?.id
            ?: dao.getAllCategories().first().id
    }

    suspend fun saveTransaction(entity: TransactionEntity): Long =
        if (entity.id == 0L) dao.insertTransaction(entity) else {
            dao.updateTransaction(entity)
            entity.id
        }

    suspend fun deleteTransaction(id: Long) = dao.deleteTransactionById(id)

    suspend fun saveAccount(entity: AccountEntity): Long =
        if (entity.id == 0L) dao.insertAccount(entity) else {
            dao.updateAccount(entity)
            entity.id
        }

    suspend fun archiveOrDeleteAccount(account: AccountEntity): Boolean {
        val count = dao.countTransactionsForAccount(account.id)
        return if (count > 0) {
            dao.updateAccount(account.copy(archived = true))
            false
        } else {
            dao.deleteAccountById(account.id)
            true
        }
    }

    suspend fun saveCategory(entity: CategoryEntity): Long =
        if (entity.id == 0L) dao.insertCategory(entity) else {
            dao.updateCategory(entity)
            entity.id
        }

    suspend fun archiveOrDeleteCategory(category: CategoryEntity): Boolean {
        val count = dao.countTransactionsForCategory(category.id)
        return if (count > 0) {
            dao.updateCategory(category.copy(archived = true))
            false
        } else {
            dao.deleteCategoryById(category.id)
            true
        }
    }

    override suspend fun search(query: String, limit: Int): List<SearchHit> {
        val pattern = "%${GlobalSearch.escapeLike(query)}%"
        return dao.searchTransactions(pattern, limit).map { txn ->
            SearchHit(
                tool = ToolId.SPEND,
                title = txn.note ?: "Transaction",
                subtitle = SpendKind.fromCode(txn.kindCode).label,
                route = Route.TxnEdit(txn.id),
            )
        }
    }
}
