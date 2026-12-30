package com.ariexpense.app.data.repository

import com.ariexpense.app.data.local.AccountDao
import com.ariexpense.app.data.local.AccountEntity
import com.ariexpense.app.data.local.BudgetDao
import com.ariexpense.app.data.local.BudgetEntity
import com.ariexpense.app.data.local.CategoryDao
import com.ariexpense.app.data.local.CategoryEntity
import com.ariexpense.app.data.local.GoalDao
import com.ariexpense.app.data.local.GoalEntity
import com.ariexpense.app.data.local.LoanDao
import com.ariexpense.app.data.local.LoanEntity
import com.ariexpense.app.data.local.PinnedTransactionDao
import com.ariexpense.app.data.local.PinnedTransactionEntity
import com.ariexpense.app.data.local.ScheduledTransactionDao
import com.ariexpense.app.data.local.ScheduledTransactionEntity
import com.ariexpense.app.data.local.SubscriptionDao
import com.ariexpense.app.data.local.SubscriptionEntity
import com.ariexpense.app.data.local.TransactionDao
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.LoanCategory
import com.ariexpense.app.data.model.LoanDirection
import com.ariexpense.app.data.model.RecurrenceFrequency
import com.ariexpense.app.data.model.SubscriptionBillingCycle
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
    private val subscriptionDao: SubscriptionDao,
    private val goalDao: GoalDao,
    private val loanDao: LoanDao,
    private val onLocalDataChanged: () -> Unit
) {
    val accounts: Flow<List<AccountEntity>> = accountDao.observeActive()
    val categories: Flow<List<CategoryEntity>> = categoryDao.observeActive()
    val transactions: Flow<List<TransactionEntity>> = transactionDao.observeActive()
    val scheduledTransactions: Flow<List<ScheduledTransactionEntity>> = scheduledTransactionDao.observeActive()
    val pinnedTransactions: Flow<List<PinnedTransactionEntity>> = pinnedTransactionDao.observeActive()
    val budgets: Flow<List<BudgetEntity>> = budgetDao.observeActive()
    val subscriptions: Flow<List<SubscriptionEntity>> = subscriptionDao.observeActive()
    val goals: Flow<List<GoalEntity>> = goalDao.observeActive()
    val loans: Flow<List<LoanEntity>> = loanDao.observeActive()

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
        val nextSortOrder = accountDao.getAllIncludingDeleted().filterNot { it.isDeleted }.size
        val account = AccountEntity(
            id = "acc_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            institution = institution.trim().ifEmpty { accountType },
            accountType = accountType,
            initialBalance = initialBalance,
            currentBalance = initialBalance,
            colorHex = colorHex,
            isDefault = nextSortOrder == 0,
            sortOrder = nextSortOrder,
            updatedAt = now,
            isDeleted = false
        )
        accountDao.upsert(account)
        onLocalDataChanged()
    }

    suspend fun updateAccount(
        accountId: String,
        name: String,
        institution: String,
        accountType: String,
        colorHex: Long
    ) {
        val existing = accountDao.getById(accountId) ?: return
        accountDao.upsert(
            existing.copy(
                name = name.trim().ifEmpty { existing.name },
                institution = institution.trim().ifEmpty { existing.institution },
                accountType = accountType,
                colorHex = colorHex,
                updatedAt = System.currentTimeMillis()
            )
        )
        onLocalDataChanged()
    }

    suspend fun setPrimaryAccount(accountId: String) {
        accountDao.setPrimary(accountId, System.currentTimeMillis())
        onLocalDataChanged()
    }

    suspend fun adjustAccountBalance(accountId: String, newBalance: Double) {
        val now = System.currentTimeMillis()
        val existing = accountDao.getById(accountId) ?: return
        val delta = newBalance - existing.currentBalance
        accountDao.updateBalance(accountId, newBalance, now)
        if (kotlin.math.abs(delta) > 0.005) {
            val cats = categoryDao.getAllIncludingDeleted().filterNot { it.isDeleted }
            val fallbackCatId = if (delta >= 0) {
                cats.firstOrNull { it.name.equals("Balance Correction", ignoreCase = true) }?.id
                    ?: cats.firstOrNull { it.isIncome }?.id
                    ?: "cat_salary"
            } else {
                cats.firstOrNull { it.name.equals("Balance Correction", ignoreCase = true) }?.id
                    ?: cats.firstOrNull { !it.isIncome }?.id
                    ?: "cat_other"
            }
            transactionDao.upsert(
                TransactionEntity(
                    id = "tx_adj_${UUID.randomUUID().toString().take(8)}",
                    title = "Balance Correction",
                    amount = kotlin.math.abs(delta),
                    type = if (delta >= 0) TransactionType.INCOME.name else TransactionType.EXPENSE.name,
                    categoryId = fallbackCatId,
                    accountId = accountId,
                    timestamp = now,
                    notes = "Adjusted balance for ${existing.name}",
                    createdAt = now,
                    updatedAt = now,
                    isDeleted = false
                )
            )
        }
        onLocalDataChanged()
    }

    suspend fun reorderAccounts(orderedIds: List<String>) {
        val now = System.currentTimeMillis()
        val byId = accountDao.getAllIncludingDeleted().filterNot { it.isDeleted }.associateBy { it.id }
        val updated = orderedIds.mapIndexedNotNull { idx, id ->
            byId[id]?.copy(sortOrder = idx, updatedAt = now)
        }
        if (updated.isNotEmpty()) {
            accountDao.upsertAll(updated)
            onLocalDataChanged()
        }
    }

    suspend fun deleteAccount(accountId: String) {
        val now = System.currentTimeMillis()
        val existing = accountDao.getById(accountId) ?: return
        accountDao.softDelete(accountId, now)
        if (existing.isDefault) {
            val replacement = accountDao.getAllIncludingDeleted()
                .firstOrNull { !it.isDeleted && it.id != accountId }
            if (replacement != null) {
                accountDao.setPrimary(replacement.id, now)
            }
        }
        onLocalDataChanged()
    }

    // Categories CRUD & Reorder
    suspend fun saveCategory(
        existingId: String?,
        name: String,
        iconKey: String,
        colorHex: Long,
        isIncome: Boolean,
        defaultBudget: Double
    ) {
        val now = System.currentTimeMillis()
        val existing = existingId?.let { categoryDao.getById(it) }
        val nextSortOrder = existing?.sortOrder
            ?: categoryDao.getAllIncludingDeleted().filterNot { it.isDeleted }.size
        categoryDao.upsert(
            CategoryEntity(
                id = existingId ?: "cat_${UUID.randomUUID().toString().take(8)}",
                name = name.trim().ifEmpty { existing?.name ?: "Category" },
                iconKey = iconKey,
                colorHex = colorHex,
                isIncome = isIncome,
                defaultBudget = defaultBudget.coerceAtLeast(0.0),
                sortOrder = nextSortOrder,
                updatedAt = now,
                isDeleted = false
            )
        )
        onLocalDataChanged()
    }

    suspend fun reorderCategories(orderedIds: List<String>) {
        val now = System.currentTimeMillis()
        val byId = categoryDao.getAllIncludingDeleted().filterNot { it.isDeleted }.associateBy { it.id }
        val updated = orderedIds.mapIndexedNotNull { idx, id ->
            byId[id]?.copy(sortOrder = idx, updatedAt = now)
        }
        if (updated.isNotEmpty()) {
            categoryDao.upsertAll(updated)
            onLocalDataChanged()
        }
    }

    suspend fun deleteCategory(categoryId: String) {
        categoryDao.softDelete(categoryId, System.currentTimeMillis())
        onLocalDataChanged()
    }

    // Titles bulk rename & delete
    suspend fun renameTransactionTitle(oldTitle: String, newTitle: String) {
        val trimmedNew = newTitle.trim()
        if (trimmedNew.isEmpty() || oldTitle == trimmedNew) return
        val now = System.currentTimeMillis()
        val matches = transactionDao.getAllIncludingDeleted()
            .filter { !it.isDeleted && it.title.equals(oldTitle, ignoreCase = true) }
            .map { it.copy(title = trimmedNew, updatedAt = now) }
        if (matches.isNotEmpty()) {
            transactionDao.upsertAll(matches)
            onLocalDataChanged()
        }
    }

    suspend fun deleteTransactionsByTitle(title: String) {
        val now = System.currentTimeMillis()
        val matches = transactionDao.getAllIncludingDeleted()
            .filter { !it.isDeleted && it.title.equals(title, ignoreCase = true) }
        if (matches.isNotEmpty()) {
            matches.forEach { applyBalanceEffect(it, multiplier = -1.0, now = now) }
            transactionDao.upsertAll(matches.map { it.copy(isDeleted = true, updatedAt = now) })
            onLocalDataChanged()
        }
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
            createdAt = previous?.createdAt ?: now,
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
                        createdAt = nowMillis,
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
        val existing = budgetDao.getById("bud_${monthKey}_overall")
        budgetDao.upsert(
            BudgetEntity(
                id = "bud_${monthKey}_overall",
                monthKey = monthKey,
                categoryId = null,
                limitAmount = limitAmount.coerceAtLeast(0.0),
                sortOrder = existing?.sortOrder ?: 0,
                updatedAt = now,
                isDeleted = false
            )
        )
        onLocalDataChanged()
    }

    suspend fun setCategoryBudget(monthKey: String, categoryId: String, limitAmount: Double) {
        val now = System.currentTimeMillis()
        val existing = budgetDao.getById("bud_${monthKey}_${categoryId}")
        val nextSortOrder = existing?.sortOrder
            ?: budgetDao.getAllIncludingDeleted().count { !it.isDeleted && it.monthKey == monthKey }
        budgetDao.upsert(
            BudgetEntity(
                id = "bud_${monthKey}_${categoryId}",
                monthKey = monthKey,
                categoryId = categoryId,
                limitAmount = limitAmount.coerceAtLeast(0.0),
                sortOrder = nextSortOrder,
                updatedAt = now,
                isDeleted = false
            )
        )
        onLocalDataChanged()
    }

    suspend fun deleteBudget(budgetId: String) {
        budgetDao.softDelete(budgetId, System.currentTimeMillis())
        onLocalDataChanged()
    }

    suspend fun reorderBudgets(orderedIds: List<String>) {
        val now = System.currentTimeMillis()
        val byId = budgetDao.getAllIncludingDeleted().filterNot { it.isDeleted }.associateBy { it.id }
        val updated = orderedIds.mapIndexedNotNull { idx, id ->
            byId[id]?.copy(sortOrder = idx, updatedAt = now)
        }
        if (updated.isNotEmpty()) {
            budgetDao.upsertAll(updated)
            onLocalDataChanged()
        }
    }

    // Subscriptions
    suspend fun saveSubscription(
        existingId: String?,
        title: String,
        amount: Double,
        categoryId: String,
        accountId: String,
        billingCycle: SubscriptionBillingCycle,
        nextBillingDate: Long,
        autoPay: Boolean,
        isActive: Boolean = true,
        notes: String = ""
    ) {
        val now = System.currentTimeMillis()
        val existing = existingId?.let { subscriptionDao.getById(it) }
        val sortOrder = existing?.sortOrder
            ?: subscriptionDao.getAllIncludingDeleted().count { !it.isDeleted }
        subscriptionDao.upsert(
            SubscriptionEntity(
                id = existingId ?: "sub_${UUID.randomUUID().toString().take(8)}",
                title = title.trim().ifEmpty { "Subscription" },
                amount = amount.coerceAtLeast(0.0),
                categoryId = categoryId,
                accountId = accountId,
                billingCycle = billingCycle.name,
                nextBillingDate = nextBillingDate,
                autoPay = autoPay,
                isActive = isActive,
                notes = notes.trim(),
                sortOrder = sortOrder,
                updatedAt = now,
                isDeleted = false
            )
        )
        onLocalDataChanged()
    }

    suspend fun toggleSubscriptionActive(id: String) {
        val existing = subscriptionDao.getById(id) ?: return
        subscriptionDao.upsert(existing.copy(isActive = !existing.isActive, updatedAt = System.currentTimeMillis()))
        onLocalDataChanged()
    }

    suspend fun logSubscriptionPayment(subscription: SubscriptionEntity) {
        val now = System.currentTimeMillis()
        saveTransaction(
            existingId = null,
            title = subscription.title,
            amount = subscription.amount,
            type = TransactionType.EXPENSE,
            categoryId = subscription.categoryId,
            accountId = subscription.accountId,
            toAccountId = null,
            timestamp = now,
            notes = subscription.notes.ifBlank { "${subscription.billingCycle.lowercase().replaceFirstChar { it.uppercase() }} subscription" },
            attachmentUri = null,
            autoAddTitle = true
        )
        val cycle = runCatching { SubscriptionBillingCycle.valueOf(subscription.billingCycle) }
            .getOrDefault(SubscriptionBillingCycle.MONTHLY)
        subscriptionDao.upsert(
            subscription.copy(
                nextBillingDate = cycle.advanceMillis(subscription.nextBillingDate),
                updatedAt = now
            )
        )
        onLocalDataChanged()
    }

    suspend fun reorderSubscriptions(orderedIds: List<String>) {
        val now = System.currentTimeMillis()
        val byId = subscriptionDao.getAllIncludingDeleted().filterNot { it.isDeleted }.associateBy { it.id }
        val updated = orderedIds.mapIndexedNotNull { idx, id ->
            byId[id]?.copy(sortOrder = idx, updatedAt = now)
        }
        if (updated.isNotEmpty()) {
            subscriptionDao.upsertAll(updated)
            onLocalDataChanged()
        }
    }

    suspend fun deleteSubscription(id: String) {
        subscriptionDao.softDelete(id, System.currentTimeMillis())
        onLocalDataChanged()
    }

    // Goals
    suspend fun saveGoal(
        existingId: String?,
        name: String,
        targetAmount: Double,
        savedAmount: Double,
        targetDate: Long?,
        iconName: String,
        colorHex: Long
    ) {
        val now = System.currentTimeMillis()
        val existing = existingId?.let { goalDao.getById(it) }
        val sortOrder = existing?.sortOrder
            ?: goalDao.getAllIncludingDeleted().count { !it.isDeleted }
        goalDao.upsert(
            GoalEntity(
                id = existingId ?: "goal_${UUID.randomUUID().toString().take(8)}",
                name = name.trim().ifEmpty { "Goal" },
                targetAmount = targetAmount.coerceAtLeast(1.0),
                savedAmount = savedAmount.coerceAtLeast(0.0),
                targetDate = targetDate,
                iconName = iconName,
                colorHex = colorHex,
                transactionCount = existing?.transactionCount ?: 0,
                sortOrder = sortOrder,
                updatedAt = now,
                isDeleted = false
            )
        )
        onLocalDataChanged()
    }

    suspend fun contributeToGoal(goalId: String, deltaAmount: Double, postToAccountId: String?) {
        val existing = goalDao.getById(goalId) ?: return
        val now = System.currentTimeMillis()
        val newSaved = (existing.savedAmount + deltaAmount).coerceAtLeast(0.0)
        goalDao.upsert(
            existing.copy(
                savedAmount = newSaved,
                transactionCount = existing.transactionCount + 1,
                updatedAt = now
            )
        )
        if (!postToAccountId.isNullOrBlank() && kotlin.math.abs(deltaAmount) > 0.0) {
            val cats = categoryDao.getAllIncludingDeleted().filterNot { it.isDeleted }
            val catId = if (deltaAmount >= 0) {
                cats.firstOrNull { it.id == "cat_savings" }?.id
                    ?: cats.firstOrNull { it.name.equals("Savings", ignoreCase = true) }?.id
                    ?: cats.firstOrNull()?.id ?: "cat_savings"
            } else {
                cats.firstOrNull { it.isIncome }?.id ?: cats.firstOrNull()?.id ?: "cat_salary"
            }
            saveTransaction(
                existingId = null,
                title = if (deltaAmount >= 0) "${existing.name} Contribution" else "${existing.name} Withdrawal",
                amount = kotlin.math.abs(deltaAmount),
                type = if (deltaAmount >= 0) TransactionType.SAVINGS else TransactionType.INCOME,
                categoryId = catId,
                accountId = postToAccountId,
                toAccountId = null,
                timestamp = now,
                notes = "Goal update: ${existing.name}",
                attachmentUri = null,
                autoAddTitle = true
            )
        } else {
            onLocalDataChanged()
        }
    }

    suspend fun reorderGoals(orderedIds: List<String>) {
        val now = System.currentTimeMillis()
        val byId = goalDao.getAllIncludingDeleted().filterNot { it.isDeleted }.associateBy { it.id }
        val updated = orderedIds.mapIndexedNotNull { idx, id ->
            byId[id]?.copy(sortOrder = idx, updatedAt = now)
        }
        if (updated.isNotEmpty()) {
            goalDao.upsertAll(updated)
            onLocalDataChanged()
        }
    }

    suspend fun deleteGoal(id: String) {
        goalDao.softDelete(id, System.currentTimeMillis())
        onLocalDataChanged()
    }

    // Loans
    suspend fun saveLoan(
        existingId: String?,
        title: String,
        personOrLender: String,
        loanCategory: LoanCategory,
        direction: LoanDirection,
        principalAmount: Double,
        paidAmount: Double,
        interestRate: Double,
        startDate: Long,
        dueDate: Long?,
        notes: String
    ) {
        val now = System.currentTimeMillis()
        val existing = existingId?.let { loanDao.getById(it) }
        val sortOrder = existing?.sortOrder
            ?: loanDao.getAllIncludingDeleted().count { !it.isDeleted }
        val safePrincipal = principalAmount.coerceAtLeast(0.0)
        val safePaid = paidAmount.coerceIn(0.0, safePrincipal.coerceAtLeast(paidAmount))
        val settled = safePrincipal > 0.0 && safePaid >= safePrincipal - 0.01
        loanDao.upsert(
            LoanEntity(
                id = existingId ?: "loan_${UUID.randomUUID().toString().take(8)}",
                title = title.trim().ifEmpty { "Loan" },
                personOrLender = personOrLender.trim().ifEmpty { "Contact" },
                loanCategory = loanCategory.name,
                direction = direction.name,
                principalAmount = safePrincipal,
                paidAmount = safePaid,
                interestRate = interestRate.coerceAtLeast(0.0),
                startDate = startDate,
                dueDate = dueDate,
                isSettled = settled,
                notes = notes.trim(),
                sortOrder = sortOrder,
                updatedAt = now,
                isDeleted = false
            )
        )
        onLocalDataChanged()
    }

    suspend fun recordLoanRepayment(
        loanId: String,
        amount: Double,
        markSettled: Boolean,
        postToAccountId: String?
    ) {
        val existing = loanDao.getById(loanId) ?: return
        val now = System.currentTimeMillis()
        val effectivePayment = if (markSettled) {
            (existing.principalAmount - existing.paidAmount).coerceAtLeast(0.0)
        } else {
            amount.coerceAtLeast(0.0)
        }
        val newPaid = if (markSettled) existing.principalAmount else (existing.paidAmount + effectivePayment)
        val settled = markSettled || (existing.principalAmount > 0.0 && newPaid >= existing.principalAmount - 0.01)
        loanDao.upsert(
            existing.copy(
                paidAmount = newPaid,
                isSettled = settled,
                updatedAt = now
            )
        )
        if (!postToAccountId.isNullOrBlank() && effectivePayment > 0.0) {
            val isLent = existing.direction == LoanDirection.LENT.name
            val cats = categoryDao.getAllIncludingDeleted().filterNot { it.isDeleted }
            val catId = if (isLent) {
                cats.firstOrNull { it.isIncome }?.id ?: cats.firstOrNull()?.id ?: "cat_salary"
            } else {
                cats.firstOrNull { !it.isIncome }?.id ?: cats.firstOrNull()?.id ?: "cat_other"
            }
            saveTransaction(
                existingId = null,
                title = "${existing.title} Repayment",
                amount = effectivePayment,
                type = if (isLent) TransactionType.INCOME else TransactionType.EXPENSE,
                categoryId = catId,
                accountId = postToAccountId,
                toAccountId = null,
                timestamp = now,
                notes = if (isLent) "Received from ${existing.personOrLender}" else "Paid to ${existing.personOrLender}",
                attachmentUri = null,
                autoAddTitle = true
            )
        } else {
            onLocalDataChanged()
        }
    }

    suspend fun reorderLoans(orderedIds: List<String>) {
        val now = System.currentTimeMillis()
        val byId = loanDao.getAllIncludingDeleted().filterNot { it.isDeleted }.associateBy { it.id }
        val updated = orderedIds.mapIndexedNotNull { idx, id ->
            byId[id]?.copy(sortOrder = idx, updatedAt = now)
        }
        if (updated.isNotEmpty()) {
            loanDao.upsertAll(updated)
            onLocalDataChanged()
        }
    }

    suspend fun deleteLoan(id: String) {
        loanDao.softDelete(id, System.currentTimeMillis())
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
