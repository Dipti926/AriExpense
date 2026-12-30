package com.ariexpense.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts WHERE isDeleted = 0 ORDER BY sortOrder ASC, isDefault DESC, name ASC")
    fun observeActive(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts")
    suspend fun getAllIncludingDeleted(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: AccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(accounts: List<AccountEntity>)

    @Query("UPDATE accounts SET currentBalance = :newBalance, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateBalance(id: String, newBalance: Double, updatedAt: Long)

    @Query("UPDATE accounts SET isDefault = CASE WHEN id = :id THEN 1 ELSE 0 END, updatedAt = :updatedAt WHERE isDeleted = 0")
    suspend fun setPrimary(id: String, updatedAt: Long)

    @Query("UPDATE accounts SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE isDeleted = 0 ORDER BY sortOrder ASC, name ASC")
    fun observeActive(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories")
    suspend fun getAllIncludingDeleted(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: CategoryEntity)

    @Query("UPDATE categories SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE isDeleted = 0 ORDER BY timestamp DESC")
    fun observeActive(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE isDeleted = 0 AND timestamp BETWEEN :startMs AND :endMs ORDER BY timestamp DESC")
    fun observeInRange(startMs: Long, endMs: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions")
    suspend fun getAllIncludingDeleted(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(transactions: List<TransactionEntity>)

    @Query("UPDATE transactions SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long)
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE isDeleted = 0 ORDER BY sortOrder ASC, monthKey DESC")
    fun observeActive(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE isDeleted = 0 AND monthKey = :monthKey ORDER BY sortOrder ASC")
    fun observeForMonth(monthKey: String): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets")
    suspend fun getAllIncludingDeleted(): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BudgetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: BudgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(budgets: List<BudgetEntity>)

    @Query("UPDATE budgets SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long)
}

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions WHERE isDeleted = 0 ORDER BY sortOrder ASC, isActive DESC, nextBillingDate ASC")
    fun observeActive(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions")
    suspend fun getAllIncludingDeleted(): List<SubscriptionEntity>

    @Query("SELECT * FROM subscriptions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SubscriptionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(subscription: SubscriptionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(subscriptions: List<SubscriptionEntity>)

    @Query("UPDATE subscriptions SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long)
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals WHERE isDeleted = 0 ORDER BY sortOrder ASC, name ASC")
    fun observeActive(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals")
    suspend fun getAllIncludingDeleted(): List<GoalEntity>

    @Query("SELECT * FROM goals WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): GoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: GoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(goals: List<GoalEntity>)

    @Query("UPDATE goals SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long)
}

@Dao
interface LoanDao {
    @Query("SELECT * FROM loans WHERE isDeleted = 0 ORDER BY sortOrder ASC, isSettled ASC, startDate DESC")
    fun observeActive(): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans")
    suspend fun getAllIncludingDeleted(): List<LoanEntity>

    @Query("SELECT * FROM loans WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): LoanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(loan: LoanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(loans: List<LoanEntity>)

    @Query("UPDATE loans SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long)
}

@Dao
interface WealthDao {
    @Query("SELECT * FROM wealth_items WHERE isDeleted = 0 ORDER BY sortOrder ASC, name ASC")
    fun observeActiveItems(): Flow<List<WealthItemEntity>>

    @Query("SELECT * FROM wealth_items")
    suspend fun getAllItemsIncludingDeleted(): List<WealthItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: WealthItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItems(items: List<WealthItemEntity>)

    @Query("SELECT * FROM wealth_snapshots WHERE isDeleted = 0 ORDER BY monthKey ASC")
    fun observeActiveSnapshots(): Flow<List<WealthSnapshotEntity>>

    @Query("SELECT * FROM wealth_snapshots WHERE isDeleted = 0 AND monthKey = :monthKey")
    suspend fun getSnapshotsForMonth(monthKey: String): List<WealthSnapshotEntity>

    @Query("SELECT * FROM wealth_snapshots")
    suspend fun getAllSnapshotsIncludingDeleted(): List<WealthSnapshotEntity>

    @Query("SELECT * FROM wealth_snapshots WHERE monthKey = :monthKey AND wealthItemId = :itemId LIMIT 1")
    suspend fun getSnapshot(monthKey: String, itemId: String): WealthSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(snapshot: WealthSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshots(snapshots: List<WealthSnapshotEntity>)
}

@Dao
interface PreferenceDao {
    @Query("SELECT * FROM user_preferences")
    fun observeAll(): Flow<List<UserPreferenceEntity>>

    @Query("SELECT * FROM user_preferences")
    suspend fun getAll(): List<UserPreferenceEntity>

    @Query("SELECT value FROM user_preferences WHERE `key` = :key LIMIT 1")
    suspend fun getValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(pref: UserPreferenceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(prefs: List<UserPreferenceEntity>)
}

@Dao
interface ScheduledTransactionDao {
    @Query("SELECT * FROM scheduled_transactions WHERE isDeleted = 0 ORDER BY isActive DESC, nextDueAt ASC")
    fun observeActive(): Flow<List<ScheduledTransactionEntity>>

    @Query("SELECT * FROM scheduled_transactions")
    suspend fun getAllIncludingDeleted(): List<ScheduledTransactionEntity>

    @Query("SELECT * FROM scheduled_transactions WHERE isDeleted = 0 AND isActive = 1 AND nextDueAt <= :nowMs ORDER BY nextDueAt ASC")
    suspend fun getDueActive(nowMs: Long): List<ScheduledTransactionEntity>

    @Query("SELECT * FROM scheduled_transactions WHERE isDeleted = 0 AND isActive = 1 AND nextDueAt BETWEEN :fromMs AND :toMs ORDER BY nextDueAt ASC")
    suspend fun getUpcomingActive(fromMs: Long, toMs: Long): List<ScheduledTransactionEntity>

    @Query("SELECT * FROM scheduled_transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ScheduledTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ScheduledTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ScheduledTransactionEntity>)

    @Query("UPDATE scheduled_transactions SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long)
}

@Dao
interface PinnedTransactionDao {
    @Query("SELECT * FROM pinned_transactions WHERE isDeleted = 0 ORDER BY sortOrder ASC, title ASC")
    fun observeActive(): Flow<List<PinnedTransactionEntity>>

    @Query("SELECT * FROM pinned_transactions")
    suspend fun getAllIncludingDeleted(): List<PinnedTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PinnedTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<PinnedTransactionEntity>)

    @Query("UPDATE pinned_transactions SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long)
}
