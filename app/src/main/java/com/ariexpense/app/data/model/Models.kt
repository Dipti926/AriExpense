package com.ariexpense.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class TransactionType(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income"),
    TRANSFER("Transfer"),
    SAVINGS("Savings")
}

fun isNonExpenseCategory(name: String, isIncome: Boolean = false, id: String = ""): Boolean {
    if (isIncome || id == "cat_transfer" || id == "cat_salary" || id == "cat_savings") return true
    val n = name.trim().lowercase()
    return n == "savings" ||
        n == "saving" ||
        n.startsWith("savings ") ||
        n.endsWith(" savings") ||
        n == "transfer" ||
        n == "transfers" ||
        n == "income" ||
        n == "salary" ||
        n == "balance correction" ||
        n == "credit" ||
        n == "debt"
}

fun normalizeCategoryName(name: String): String {
    return name.trim().replace(Regex("\\s+"), " ").lowercase()
}

@Serializable
enum class AccountType(val label: String) {
    SAVINGS("Savings"),
    UPI_CASH("UPI / Cash"),
    CREDIT_CARD("Credit Card"),
    FD_RD("FD / RD"),
    STOCKS("Stocks"),
    MUTUAL_FUNDS("Equity Mutual Funds"),
    RETIREMENT("PPF / EPF / NPS"),
    GOLD("Gold")
}

@Serializable
enum class WealthBucketType {
    ASSET,
    LIABILITY
}

@Serializable
enum class SyncState {
    IDLE,
    SYNCING,
    SUCCESS,
    ERROR
}

data class ChartPoint(
    val label: String,
    val value: Double
)

data class CategorySpendingSummary(
    val categoryId: String,
    val categoryName: String,
    val iconKey: String,
    val colorHex: Long,
    val spent: Double,
    val lastMonthSpent: Double,
    val budgetLimit: Double,
    val transactionCount: Int = 0,
    val parentCategoryId: String? = null
)

@Serializable
enum class SortField(val label: String) {
    DATE_CREATED("Date Created"),
    DATE_UPDATED("Date Updated"),
    AMOUNT("Amount"),
    TITLE("Title")
}

@Serializable
enum class LimitTotalType(val label: String) {
    BUDGET("Budget"),
    CONTRIBUTED("Contributed")
}

@Serializable
enum class SpendingLimitMode(val label: String) {
    AMOUNT("Amount"),
    PERCENTAGE("Percentage")
}

data class HeatmapDay(
    val dateMillis: Long,
    val dayLabel: String,
    val expenseTotal: Double,
    val incomeTotal: Double,
    val transactionCount: Int
) {
    val net: Double get() = incomeTotal - expenseTotal
    val date: java.time.LocalDate
        get() = java.time.Instant.ofEpochMilli(dateMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
    val expense: Double get() = expenseTotal
    val income: Double get() = incomeTotal
}

data class BudgetPeriodSummary(
    val monthKey: String,
    val label: String,
    val shortLabel: String,
    val spent: Double,
    val limit: Double,
    val isCurrent: Boolean
) {
    val progress: Float get() = if (limit > 0.0) (spent / limit).toFloat() else 0f
    val ratio: Float get() = progress
    val percent: Int get() = (progress * 100).toInt()
    val remaining: Double get() = limit - spent
    val isOver: Boolean get() = limit > 0.0 && spent > limit
}

data class WealthItemWithDelta(
    val itemId: String,
    val name: String,
    val subtitle: String,
    val bucketType: WealthBucketType,
    val iconKey: String,
    val colorHex: Long,
    val currentValue: Double,
    val previousValue: Double,
    val sortOrder: Int
) {
    val delta: Double get() = currentValue - previousValue
    val deltaPercent: Double
        get() = if (previousValue > 0.01) (delta / previousValue) * 100.0 else 0.0
}

@Serializable
data class SyncAccountDto(
    val id: String,
    val name: String,
    val institution: String,
    val accountType: String,
    val initialBalance: Double,
    val currentBalance: Double,
    val colorHex: Long,
    val isDefault: Boolean,
    val sortOrder: Int = 0,
    val updatedAt: Long,
    val isDeleted: Boolean = false
)

@Serializable
data class SyncCategoryDto(
    val id: String,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val isIncome: Boolean,
    val defaultBudget: Double,
    val sortOrder: Int,
    val updatedAt: Long,
    val isDeleted: Boolean = false,
    val parentCategoryId: String? = null
)

@Serializable
enum class RecurrenceFrequency(val label: String) {
    ONCE("One-time"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly");

    fun advanceMillis(fromMillis: Long, zoneId: java.time.ZoneId = java.time.ZoneId.systemDefault()): Long? {
        if (this == ONCE) return null
        val zdt = java.time.Instant.ofEpochMilli(fromMillis).atZone(zoneId)
        val next = when (this) {
            DAILY -> zdt.plusDays(1)
            WEEKLY -> zdt.plusWeeks(1)
            MONTHLY -> zdt.plusMonths(1)
            YEARLY -> zdt.plusYears(1)
            ONCE -> return null
        }
        return next.toInstant().toEpochMilli()
    }
}

@Serializable
enum class SubscriptionBillingCycle(val label: String, val monthlyMultiplier: Double) {
    WEEKLY("Weekly", 52.0 / 12.0),
    MONTHLY("Monthly", 1.0),
    QUARTERLY("Quarterly", 1.0 / 3.0),
    YEARLY("Yearly", 1.0 / 12.0);

    fun advanceMillis(fromMillis: Long, zoneId: java.time.ZoneId = java.time.ZoneId.systemDefault()): Long {
        val zdt = java.time.Instant.ofEpochMilli(fromMillis).atZone(zoneId)
        val next = when (this) {
            WEEKLY -> zdt.plusWeeks(1)
            MONTHLY -> zdt.plusMonths(1)
            QUARTERLY -> zdt.plusMonths(3)
            YEARLY -> zdt.plusYears(1)
        }
        return next.toInstant().toEpochMilli()
    }
}

@Serializable
enum class LoanCategory(val label: String) {
    ONE_TIME("One Time"),
    LONG_TERM("Long Term")
}

@Serializable
enum class LoanDirection(val label: String) {
    LENT("Lent"),
    BORROWED("Borrowed")
}

@Serializable
data class SyncTransactionDto(
    val id: String,
    val title: String,
    val amount: Double,
    val type: String,
    val categoryId: String,
    val accountId: String,
    val toAccountId: String? = null,
    val timestamp: Long,
    val notes: String = "",
    val attachmentUri: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long,
    val isDeleted: Boolean = false
)

@Serializable
data class SyncScheduledTransactionDto(
    val id: String,
    val title: String,
    val amount: Double,
    val type: String,
    val categoryId: String,
    val accountId: String,
    val toAccountId: String? = null,
    val nextDueAt: Long,
    val recurrence: String,
    val isVariableAmount: Boolean = false,
    val notes: String = "",
    val isActive: Boolean = true,
    val lastPaidAt: Long? = null,
    val updatedAt: Long,
    val isDeleted: Boolean = false
)

@Serializable
data class SyncPinnedTransactionDto(
    val id: String,
    val title: String,
    val amount: Double,
    val type: String,
    val categoryId: String,
    val accountId: String,
    val toAccountId: String? = null,
    val notes: String = "",
    val sortOrder: Int = 0,
    val updatedAt: Long,
    val isDeleted: Boolean = false
)

@Serializable
data class SyncBudgetDto(
    val id: String,
    val monthKey: String,
    val categoryId: String?,
    val limitAmount: Double,
    val sortOrder: Int = 0,
    val updatedAt: Long,
    val isDeleted: Boolean = false
)

@Serializable
data class SyncSubscriptionDto(
    val id: String,
    val title: String,
    val amount: Double,
    val categoryId: String,
    val accountId: String,
    val billingCycle: String,
    val nextBillingDate: Long,
    val autoPay: Boolean = false,
    val isActive: Boolean = true,
    val notes: String = "",
    val sortOrder: Int = 0,
    val updatedAt: Long,
    val isDeleted: Boolean = false
)

@Serializable
data class SyncGoalDto(
    val id: String,
    val name: String,
    val targetAmount: Double,
    val savedAmount: Double,
    val targetDate: Long? = null,
    val iconName: String = "savings",
    val colorHex: Long = 0xFF6BB595L,
    val transactionCount: Int = 0,
    val sortOrder: Int = 0,
    val updatedAt: Long,
    val isDeleted: Boolean = false
)

@Serializable
data class SyncLoanDto(
    val id: String,
    val title: String,
    val personOrLender: String,
    val loanCategory: String,
    val direction: String,
    val principalAmount: Double,
    val paidAmount: Double,
    val interestRate: Double = 0.0,
    val startDate: Long,
    val dueDate: Long? = null,
    val isSettled: Boolean = false,
    val notes: String = "",
    val sortOrder: Int = 0,
    val updatedAt: Long,
    val isDeleted: Boolean = false
)

@Serializable
data class SyncWealthItemDto(
    val id: String,
    val name: String,
    val subtitle: String,
    val bucketType: String,
    val iconKey: String,
    val colorHex: Long,
    val sortOrder: Int,
    val updatedAt: Long,
    val isDeleted: Boolean = false
)

@Serializable
data class SyncWealthSnapshotDto(
    val id: String,
    val monthKey: String,
    val wealthItemId: String,
    val value: Double,
    val updatedAt: Long,
    val isDeleted: Boolean = false
)

@Serializable
data class SyncPreferenceDto(
    val key: String,
    val value: String,
    val updatedAt: Long
)

@Serializable
data class CloudSyncSnapshot(
    val schemaVersion: Int = 3,
    val appName: String = "AriExpense",
    val exportedAt: Long = System.currentTimeMillis(),
    val accounts: List<SyncAccountDto> = emptyList(),
    val categories: List<SyncCategoryDto> = emptyList(),
    val transactions: List<SyncTransactionDto> = emptyList(),
    val scheduledTransactions: List<SyncScheduledTransactionDto> = emptyList(),
    val pinnedTransactions: List<SyncPinnedTransactionDto> = emptyList(),
    val budgets: List<SyncBudgetDto> = emptyList(),
    val subscriptions: List<SyncSubscriptionDto> = emptyList(),
    val goals: List<SyncGoalDto> = emptyList(),
    val loans: List<SyncLoanDto> = emptyList(),
    val wealthItems: List<SyncWealthItemDto> = emptyList(),
    val wealthSnapshots: List<SyncWealthSnapshotDto> = emptyList(),
    val preferences: List<SyncPreferenceDto> = emptyList()
)
