package app.swiss.feature.split.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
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
import app.swiss.feature.split.domain.SettlementMethod
import app.swiss.feature.split.domain.SplitMode
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "split_groups")
data class SplitGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long,
)

@Entity(
    tableName = "split_members",
    foreignKeys = [
        ForeignKey(
            entity = SplitGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("groupId")],
)
data class SplitMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val groupId: Long,
    val name: String,
    val isMe: Boolean = false,
)

@Entity(
    tableName = "split_expenses",
    foreignKeys = [
        ForeignKey(
            entity = SplitGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("groupId")],
)
data class SplitExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val groupId: Long,
    val title: String,
    val amountMinor: Long,
    val paidByMemberId: Long,
    val modeCode: String = SplitMode.EQUAL.code,
    val occurredAt: Long,
)

@Entity(
    tableName = "split_shares",
    primaryKeys = ["expenseId", "memberId"],
    foreignKeys = [
        ForeignKey(
            entity = SplitExpenseEntity::class,
            parentColumns = ["id"],
            childColumns = ["expenseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("expenseId"), Index("memberId")],
)
data class SplitShareEntity(
    val expenseId: Long,
    val memberId: Long,
    val shareMinor: Long,
)

@Entity(
    tableName = "settlements",
    foreignKeys = [
        ForeignKey(
            entity = SplitGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("groupId")],
)
data class SettlementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val groupId: Long,
    val fromMemberId: Long,
    val toMemberId: Long,
    val amountMinor: Long,
    val methodCode: String = SettlementMethod.CASH.code,
    val occurredAt: Long,
)

@Dao
interface SplitDao {
    @Query("SELECT * FROM split_groups ORDER BY createdAt DESC")
    fun observeGroups(): Flow<List<SplitGroupEntity>>

    @Query("SELECT * FROM split_groups")
    suspend fun getAllGroups(): List<SplitGroupEntity>

    @Query("SELECT * FROM split_groups WHERE id = :id")
    suspend fun getGroupById(id: Long): SplitGroupEntity?

    @Query("SELECT * FROM split_members WHERE groupId = :groupId ORDER BY isMe DESC, id ASC")
    fun observeMembers(groupId: Long): Flow<List<SplitMemberEntity>>

    @Query("SELECT * FROM split_members")
    suspend fun getAllMembers(): List<SplitMemberEntity>

    @Query("SELECT * FROM split_expenses WHERE groupId = :groupId ORDER BY occurredAt DESC")
    fun observeExpenses(groupId: Long): Flow<List<SplitExpenseEntity>>

    @Query("SELECT * FROM split_expenses")
    suspend fun getAllExpenses(): List<SplitExpenseEntity>

    @Query("SELECT * FROM split_expenses WHERE id = :id")
    suspend fun getExpenseById(id: Long): SplitExpenseEntity?

    @Query("SELECT * FROM split_shares")
    fun observeAllShares(): Flow<List<SplitShareEntity>>

    @Query("SELECT * FROM split_shares")
    suspend fun getAllShares(): List<SplitShareEntity>

    @Query("SELECT * FROM split_shares WHERE expenseId = :expenseId")
    suspend fun getSharesForExpense(expenseId: Long): List<SplitShareEntity>

    @Query("SELECT * FROM settlements WHERE groupId = :groupId ORDER BY occurredAt DESC")
    fun observeSettlements(groupId: Long): Flow<List<SettlementEntity>>

    @Query("SELECT * FROM settlements")
    suspend fun getAllSettlements(): List<SettlementEntity>

    @Query("SELECT * FROM split_groups WHERE name LIKE :pattern ESCAPE '\\' LIMIT :limit")
    suspend fun searchGroups(pattern: String, limit: Int): List<SplitGroupEntity>

    @Query("SELECT * FROM split_expenses WHERE title LIKE :pattern ESCAPE '\\' LIMIT :limit")
    suspend fun searchExpenses(pattern: String, limit: Int): List<SplitExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(entity: SplitGroupEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroups(entities: List<SplitGroupEntity>)

    @Query("DELETE FROM split_groups WHERE id = :id")
    suspend fun deleteGroupById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(entity: SplitMemberEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembers(entities: List<SplitMemberEntity>)

    @Update
    suspend fun updateMember(entity: SplitMemberEntity)

    @Query("DELETE FROM split_members WHERE id = :id")
    suspend fun deleteMemberById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(entity: SplitExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(entities: List<SplitExpenseEntity>)

    @Update
    suspend fun updateExpense(entity: SplitExpenseEntity)

    @Query("DELETE FROM split_expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShares(entities: List<SplitShareEntity>)

    @Query("DELETE FROM split_shares WHERE expenseId = :expenseId")
    suspend fun deleteSharesForExpense(expenseId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettlement(entity: SettlementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettlements(entities: List<SettlementEntity>)

    @Query("DELETE FROM settlements")
    suspend fun deleteAllSettlements()

    @Query("DELETE FROM split_shares")
    suspend fun deleteAllShares()

    @Query("DELETE FROM split_expenses")
    suspend fun deleteAllExpenses()

    @Query("DELETE FROM split_members")
    suspend fun deleteAllMembers()

    @Query("DELETE FROM split_groups")
    suspend fun deleteAllGroups()
}

class SplitRepository(
    private val dao: SplitDao,
) : SearchProvider {

    fun observeGroups(): Flow<List<SplitGroupEntity>> = dao.observeGroups()
    fun observeMembers(groupId: Long): Flow<List<SplitMemberEntity>> = dao.observeMembers(groupId)
    fun observeExpenses(groupId: Long): Flow<List<SplitExpenseEntity>> = dao.observeExpenses(groupId)
    fun observeAllShares(): Flow<List<SplitShareEntity>> = dao.observeAllShares()
    fun observeSettlements(groupId: Long): Flow<List<SettlementEntity>> = dao.observeSettlements(groupId)

    suspend fun getGroupById(id: Long): SplitGroupEntity? = dao.getGroupById(id)
    suspend fun getExpenseById(id: Long): SplitExpenseEntity? = dao.getExpenseById(id)
    suspend fun getSharesForExpense(expenseId: Long): List<SplitShareEntity> = dao.getSharesForExpense(expenseId)

    suspend fun createGroup(name: String, nowMillis: Long): Long {
        val groupId = dao.insertGroup(SplitGroupEntity(name = name.trim(), createdAt = nowMillis))
        dao.insertMember(SplitMemberEntity(groupId = groupId, name = "Me", isMe = true))
        return groupId
    }

    suspend fun deleteGroup(id: Long) = dao.deleteGroupById(id)

    suspend fun addMember(groupId: Long, name: String): Long =
        dao.insertMember(SplitMemberEntity(groupId = groupId, name = name.trim(), isMe = false))

    suspend fun renameMember(member: SplitMemberEntity, newName: String) =
        dao.updateMember(member.copy(name = newName.trim()))

    suspend fun removeMember(memberId: Long) = dao.deleteMemberById(memberId)

    suspend fun saveExpense(expense: SplitExpenseEntity, shares: Map<Long, Long>): Long {
        val expenseId = if (expense.id == 0L) {
            dao.insertExpense(expense)
        } else {
            dao.updateExpense(expense)
            dao.deleteSharesForExpense(expense.id)
            expense.id
        }
        dao.insertShares(shares.map { (memberId, minor) -> SplitShareEntity(expenseId, memberId, minor) })
        return expenseId
    }

    suspend fun deleteExpense(expenseId: Long) = dao.deleteExpenseById(expenseId)

    suspend fun recordSettlement(entity: SettlementEntity): Long = dao.insertSettlement(entity)

    override suspend fun search(query: String, limit: Int): List<SearchHit> {
        val pattern = "%${GlobalSearch.escapeLike(query)}%"
        val groupHits = dao.searchGroups(pattern, limit).map { g ->
            SearchHit(ToolId.SPLIT, g.name, "Group", Route.SplitGroup(g.id))
        }
        val expHits = dao.searchExpenses(pattern, limit).map { e ->
            SearchHit(ToolId.SPLIT, e.title, "Split expense", Route.SplitGroup(e.groupId))
        }
        return (groupHits + expHits).take(limit)
    }
}
