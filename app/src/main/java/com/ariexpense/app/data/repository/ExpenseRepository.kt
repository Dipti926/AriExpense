package com.ariexpense.app.data.repository

import com.ariexpense.app.data.local.AccountDao
import com.ariexpense.app.data.local.AccountEntity
import com.ariexpense.app.data.local.BudgetDao
import com.ariexpense.app.data.local.BudgetEntity
import com.ariexpense.app.data.local.CategoryDao
import com.ariexpense.app.data.local.CategoryEntity
import com.ariexpense.app.data.local.TransactionDao
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.TransactionType
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ExpenseRepository(
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val budgetDao: BudgetDao,
    private val onLocalDataChanged: () -> Unit
) {
    val accounts: Flow<List<AccountEntity>> = accountDao.observeActive()
    val categories: Flow<List<CategoryEntity>> = categoryDao.observeActive()
    val transactions: Flow<List<TransactionEntity>> = transactionDao.observeActive()
    val budgets: Flow<List<BudgetEntity>> = budgetDao.observeActive()

    fun observeBudgetsForMonth(monthKey: String): Flow<List<BudgetEntity>> =
        budgetDao.observeForMonth(monthKey)

    suspend fun addAccount(
        name: String,
        institution: String,
        accountType: String,
        initialBalance: Double,
        colorHex: Long
    ) {
        val now = System.currentTimeMillis()
        val account = AccountEntity(
            id = "acc_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            institution = institution.trim().ifEmpty { accountType },
            accountType = accountType,
            initialBalance = initialBalance,
            currentBalance = initialBalance,
            colorHex = colorHex,
            isDefault = false,
            updatedAt = now,
            isDeleted = false
        )
        accountDao.upsert(account)
        onLocalDataChanged()
    }

    suspend fun deleteAccount(accountId: String) {
        accountDao.softDelete(accountId, System.currentTimeMillis())
        onLocalDataChanged()
    }

    suspend fun saveTransaction(
        existingId: String?,
        title: String,
        amount: Double,
        type: TransactionType,
        categoryId: String,
        accountId: String,
        toAccountId: String?,
        timestamp: Long,
        notes: String
    ) {
        val now = System.currentTimeMillis()
        val previous = existingId?.let { transactionDao.getById(it) }

        // Reverse previous balance effect if editing an existing active transaction
        if (previous != null && !previous.isDeleted) {
            applyBalanceEffect(previous, multiplier = -1.0, now = now)
        }

        val entity = TransactionEntity(
            id = existingId ?: "tx_${UUID.randomUUID().toString().take(10)}",
            title = title.trim().ifEmpty {
                when (type) {
                    TransactionType.EXPENSE -> "Expense"
                    TransactionType.INCOME -> "Income"
                    TransactionType.TRANSFER -> "Transfer"
                    TransactionType.SAVINGS -> "Savings"
                }
            },
            amount = amount,
            type = type.name,
            categoryId = categoryId,
            accountId = accountId,
            toAccountId = if (type == TransactionType.TRANSFER) toAccountId else null,
            timestamp = timestamp,
            notes = notes.trim(),
            updatedAt = now,
            isDeleted = false
        )
        transactionDao.upsert(entity)
        applyBalanceEffect(entity, multiplier = 1.0, now = now)
        onLocalDataChanged()
    }

    suspend fun deleteTransaction(transactionId: String) {
        val now = System.currentTimeMillis()
        val existing = transactionDao.getById(transactionId) ?: return
        if (!existing.isDeleted) {
            applyBalanceEffect(existing, multiplier = -1.0, now = now)
            transactionDao.softDelete(transactionId, now)
            onLocalDataChanged()
        }
    }

    suspend fun setOverallBudget(monthKey: String, limitAmount: Double) {
        val now = System.currentTimeMillis()
        budgetDao.upsert(
            BudgetEntity(
                id = "bud_${monthKey}_overall",
                monthKey = monthKey,
                categoryId = null,
                limitAmount = limitAmount.coerceAtLeast(0.0),
                updatedAt = now,
                isDeleted = false
            )
        )
        onLocalDataChanged()
    }

    suspend fun setCategoryBudget(monthKey: String, categoryId: String, limitAmount: Double) {
        val now = System.currentTimeMillis()
        budgetDao.upsert(
            BudgetEntity(
                id = "bud_${monthKey}_${categoryId}",
                monthKey = monthKey,
                categoryId = categoryId,
                limitAmount = limitAmount.coerceAtLeast(0.0),
                updatedAt = now,
                isDeleted = false
            )
        )
        onLocalDataChanged()
    }

    private suspend fun applyBalanceEffect(
        tx: TransactionEntity,
        multiplier: Double,
        now: Long
    ) {
        val source = accountDao.getById(tx.accountId)
        val type = runCatching { TransactionType.valueOf(tx.type) }.getOrDefault(TransactionType.EXPENSE)
        when (type) {
            TransactionType.EXPENSE, TransactionType.SAVINGS -> {
                if (source != null) {
                    accountDao.updateBalance(source.id, source.currentBalance - (tx.amount * multiplier), now)
                }
            }
            TransactionType.INCOME -> {
                if (source != null) {
                    accountDao.updateBalance(source.id, source.currentBalance + (tx.amount * multiplier), now)
                }
            }
            TransactionType.TRANSFER -> {
                if (source != null) {
                    accountDao.updateBalance(source.id, source.currentBalance - (tx.amount * multiplier), now)
                }
                val destId = tx.toAccountId
                if (destId != null && destId != tx.accountId) {
                    val dest = accountDao.getById(destId)
                    if (dest != null) {
                        accountDao.updateBalance(dest.id, dest.currentBalance + (tx.amount * multiplier), now)
                    }
                }
            }
        }
    }
}
