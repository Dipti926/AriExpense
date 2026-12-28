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
    val budgetLimit: Double
)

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
    val isDeleted: Boolean = false
)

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
    val updatedAt: Long,
    val isDeleted: Boolean = false
)

@Serializable
data class SyncBudgetDto(
    val id: String,
    val monthKey: String,
    val categoryId: String?,
    val limitAmount: Double,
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
    val schemaVersion: Int = 1,
    val appName: String = "AriExpense",
    val exportedAt: Long = System.currentTimeMillis(),
    val accounts: List<SyncAccountDto> = emptyList(),
    val categories: List<SyncCategoryDto> = emptyList(),
    val transactions: List<SyncTransactionDto> = emptyList(),
    val budgets: List<SyncBudgetDto> = emptyList(),
    val wealthItems: List<SyncWealthItemDto> = emptyList(),
    val wealthSnapshots: List<SyncWealthSnapshotDto> = emptyList(),
    val preferences: List<SyncPreferenceDto> = emptyList()
)
