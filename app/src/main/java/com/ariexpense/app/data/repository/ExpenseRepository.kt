package com.ariexpense.app.data.repository

import com.ariexpense.app.data.local.AccountDao
import com.ariexpense.app.data.local.AccountEntity
import com.ariexpense.app.data.local.BudgetDao
import com.ariexpense.app.data.local.BudgetEntity
import com.ariexpense.app.data.local.CategoryDao
import com.ariexpense.app.data.local.PinnedTransactionDao
import com.ariexpense.app.data.local.PinnedTransactionEntity
import com.ariexpense.app.data.local.ScheduledTransactionDao
import com.ariexpense.app.data.local.ScheduledTransactionEntity
import com.ariexpense.app.data.local.TransactionDao
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.local.CategoryEntity
import com.ariexpense.app.data.model.RecurrenceFrequency
import com.ariexpense.app.data.model.TransactionType
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ExpenseRepository(
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val scheduledTransactionDao: ScheduledTransactionDao,
    private val pinnedTransactionDao: PinnedTransactionDao,
    private val budgetDao: BudgetDao,
    private val onLocalDataChanged: () -> Unit
) {
    val accounts: Flow<List<AccountEntity>> = accountDao.observeActive()
    val categories: Flow<List<CategoryEntity>> = categoryDao.observeActive()
    val transactions: Flow<List<TransactionEntity>> = transactionDao.observeActive()
    val scheduledTransactions: Flow<List<ScheduledTransactionEntity>> = scheduledTransactionDao.observeActive()
    val pinnedTransactions: Flow<List<PinnedTransactionEntity>> = pinnedTransactionDao.observeActive()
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
        notes: String,
        attachmentUri: String? = null,
        autoAddTitle: Boolean = true
    ) {
        val now = System.currentTimeMillis()
        val previous = existingId?.let { transactionDao.getById(it) }

        if (previous != null && !previous.isDeleted) {
            applyBalanceEffect(previous, multiplier = -1.0, now = now)
        }

        val resolvedTitle = title.trim().ifEmpty {
            if (autoAddTitle) {
                val catName = categoryDao.getAllIncludingDeleted()
                    .firstOrNull { it.id == categoryId && !it.isDeleted }
                    ?.name
                    ?.trim()
                val noteSnippet = notes.trim().take(32)
                when {
                    !catName.isNullOrBlank() && catName.lowercase() != "uncategorized" -> catName
                    noteSnippet.isNotBlank() -> noteSnippet
                    else -> type.label
                }
            } else {
                "Untitled"
            }
        }

        val entity = TransactionEntity(
            id = existingId ?: "tx_${UUID.randomUUID().toString().take(10)}",
            title = resolvedTitle,
            amount = amount,
            type = type.name,
            categoryId = categoryId,
            accountId = accountId,
            toAccountId = if (type == TransactionType.TRANSFER) toAccountId else null,
            timestamp = timestamp,
            notes = notes.trim(),
            attachmentUri = attachmentUri?.takeIf { it.isNotBlank() },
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

    // Scheduled Transactions
    suspend fun saveScheduledTransaction(
        existingId: String?,
        title: String,
        amount: Double,
        type: TransactionType,
        categoryId: String,
        accountId: String,
        toAccountId: String?,
        nextDueAt: Long,
        recurrence: RecurrenceFrequency,
        isVariableAmount: Boolean,
        notes: String,
        isActive: Boolean = true
    ) {
        val now = System.currentTimeMillis()
        val entity = ScheduledTransactionEntity(
            id = existingId ?: "sched_${UUID.randomUUID().toString().take(8)}",
            title = title.trim().ifEmpty { type.label },
            amount = amount.coerceAtLeast(0.0),
            type = type.name,
            categoryId = categoryId,
            accountId = accountId,
            toAccountId = if (type == TransactionType.TRANSFER) toAccountId else null,
            nextDueAt = nextDueAt,
            recurrence = recurrence.name,
            isVariableAmount = isVariableAmount,
            notes = notes.trim(),
            isActive = isActive,
            lastPaidAt = existingId?.let { scheduledTransactionDao.getById(it)?.lastPaidAt },
            updatedAt = now,
            isDeleted = false
        )
        scheduledTransactionDao.upsert(entity)
        onLocalDataChanged()
    }

    suspend fun deleteScheduledTransaction(id: String) {
        scheduledTransactionDao.softDelete(id, System.currentTimeMillis())
        onLocalDataChanged()
    }

    suspend fun markScheduledTransactionPaid(
        scheduled: ScheduledTransactionEntity,
        paidAmount: Double = scheduled.amount,
        paidTimestamp: Long = System.currentTimeMillis()
    ) {
        val now = System.currentTimeMillis()
        val txType = runCatching { TransactionType.valueOf(scheduled.type) }.getOrDefault(TransactionType.EXPENSE)
        saveTransaction(
            existingId = null,
            title = scheduled.title,
            amount = paidAmount,
            type = txType,
            categoryId = scheduled.categoryId,
            accountId = scheduled.accountId,
            toAccountId = scheduled.toAccountId,
            timestamp = paidTimestamp,
            notes = scheduled.notes.ifBlank { "Scheduled bill payment" },
            attachmentUri = null,
            autoAddTitle = true
        )

        val freq = runCatching { RecurrenceFrequency.valueOf(scheduled.recurrence) }
            .getOrDefault(RecurrenceFrequency.MONTHLY)
        val nextDue = freq.advanceMillis(scheduled.nextDueAt)
        scheduledTransactionDao.upsert(
            scheduled.copy(
                nextDueAt = nextDue ?: scheduled.nextDueAt,
                isActive = nextDue != null,
                lastPaidAt = paidTimestamp,
                updatedAt = now
            )
        )
        onLocalDataChanged()
    }

    suspend fun processOverdueScheduledTransactions(nowMillis: Long = System.currentTimeMillis()): Int {
        val dueList = scheduledTransactionDao.getDueActive(nowMillis)
        if (dueList.isEmpty()) return 0
        var postedCount = 0
        for (item in dueList) {
            var current = item
            var safety = 0
            while (current.isActive && current.nextDueAt <= nowMillis && safety < 12) {
                if (current.amount > 0.0) {
                    val txType = runCatching { TransactionType.valueOf(current.type) }
                        .getOrDefault(TransactionType.EXPENSE)
                    val tx = TransactionEntity(
                        id = "tx_auto_${current.id}_${current.nextDueAt}",
                        title = current.title,
                        amount = current.amount,
                        type = txType.name,
                        categoryId = current.categoryId,
                        accountId = current.accountId,
                        toAccountId = if (txType == TransactionType.TRANSFER) current.toAccountId else null,
                        timestamp = current.nextDueAt,
                        notes = current.notes.ifBlank { "Auto-paid scheduled transaction" },
                        attachmentUri = null,
                        updatedAt = nowMillis,
                        isDeleted = false
                    )
                    if (transactionDao.getById(tx.id) == null) {
                        transactionDao.upsert(tx)
                        applyBalanceEffect(tx, multiplier = 1.0, now = nowMillis)
                        postedCount++
                    }
                }
                val freq = runCatching { RecurrenceFrequency.valueOf(current.recurrence) }
                    .getOrDefault(RecurrenceFrequency.ONCE)
                val nextDue = freq.advanceMillis(current.nextDueAt)
                current = current.copy(
                    nextDueAt = nextDue ?: current.nextDueAt,
                    isActive = nextDue != null,
                    lastPaidAt = current.nextDueAt,
                    updatedAt = nowMillis
                )
                scheduledTransactionDao.upsert(current)
                safety++
            }
        }
        if (postedCount > 0) onLocalDataChanged()
        return postedCount
    }

    suspend fun getUpcomingScheduledTransactions(fromMs: Long, toMs: Long): List<ScheduledTransactionEntity> {
        return scheduledTransactionDao.getUpcomingActive(fromMs, toMs)
    }

    // Pinned Transactions
    suspend fun savePinnedTransaction(
        existingId: String?,
        title: String,
        amount: Double,
        type: TransactionType,
        categoryId: String,
        accountId: String,
        toAccountId: String?,
        notes: String,
        sortOrder: Int = 99
    ) {
        val now = System.currentTimeMillis()
        pinnedTransactionDao.upsert(
            PinnedTransactionEntity(
                id = existingId ?: "pin_${UUID.randomUUID().toString().take(8)}",
                title = title.trim().ifEmpty { type.label },
                amount = amount.coerceAtLeast(0.0),
                type = type.name,
                categoryId = categoryId,
                accountId = accountId,
                toAccountId = if (type == TransactionType.TRANSFER) toAccountId else null,
                notes = notes.trim(),
                sortOrder = sortOrder,
                updatedAt = now,
                isDeleted = false
            )
        )
        onLocalDataChanged()
    }

    suspend fun deletePinnedTransaction(id: String) {
        pinnedTransactionDao.softDelete(id, System.currentTimeMillis())
        onLocalDataChanged()
    }

    suspend fun reorderPinnedTransactions(orderedIds: List<String>) {
        val now = System.currentTimeMillis()
        val current = pinnedTransactionDao.getAllIncludingDeleted().filterNot { it.isDeleted }
        val byId = current.associateBy { it.id }
        val updated = orderedIds.mapIndexedNotNull { idx, id ->
            byId[id]?.copy(sortOrder = idx, updatedAt = now)
        }
        if (updated.isNotEmpty()) {
            pinnedTransactionDao.upsertAll(updated)
            onLocalDataChanged()
        }
    }

    suspend fun logPinnedTransaction(pinned: PinnedTransactionEntity) {
        val txType = runCatching { TransactionType.valueOf(pinned.type) }.getOrDefault(TransactionType.EXPENSE)
        saveTransaction(
            existingId = null,
            title = pinned.title,
            amount = pinned.amount,
            type = txType,
            categoryId = pinned.categoryId,
            accountId = pinned.accountId,
            toAccountId = pinned.toAccountId,
            timestamp = System.currentTimeMillis(),
            notes = pinned.notes,
            attachmentUri = null,
            autoAddTitle = true
        )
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
