package com.ariexpense.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val institution: String,
    val accountType: String,
    val initialBalance: Double,
    val currentBalance: Double,
    val colorHex: Long,
    val isDefault: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val isIncome: Boolean = false,
    val defaultBudget: Double = 0.0,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["categoryId"]),
        Index(value = ["accountId"])
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Double,
    val type: String, // EXPENSE, INCOME, TRANSFER
    val categoryId: String,
    val accountId: String,
    val toAccountId: String? = null,
    val timestamp: Long,
    val notes: String = "",
    val attachmentUri: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "scheduled_transactions",
    indices = [Index(value = ["nextDueAt"])]
)
data class ScheduledTransactionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Double,
    val type: String, // EXPENSE, INCOME, TRANSFER, SAVINGS
    val categoryId: String,
    val accountId: String,
    val toAccountId: String? = null,
    val nextDueAt: Long,
    val recurrence: String, // ONCE, DAILY, WEEKLY, MONTHLY, YEARLY
    val isVariableAmount: Boolean = false,
    val notes: String = "",
    val isActive: Boolean = true,
    val lastPaidAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "pinned_transactions")
data class PinnedTransactionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Double,
    val type: String, // EXPENSE, INCOME, TRANSFER, SAVINGS
    val categoryId: String,
    val accountId: String,
    val toAccountId: String? = null,
    val notes: String = "",
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "budgets",
    indices = [Index(value = ["monthKey", "categoryId"])]
)
data class BudgetEntity(
    @PrimaryKey val id: String,
    val monthKey: String,
    val categoryId: String?, // null represents overall monthly budget
    val limitAmount: Double,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "wealth_items")
data class WealthItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val subtitle: String,
    val bucketType: String, // ASSET or LIABILITY
    val iconKey: String,
    val colorHex: Long,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(
    tableName = "wealth_snapshots",
    indices = [Index(value = ["monthKey", "wealthItemId"], unique = true)]
)
data class WealthSnapshotEntity(
    @PrimaryKey val id: String,
    val monthKey: String,
    val wealthItemId: String,
    val value: Double,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "user_preferences")
data class UserPreferenceEntity(
    @PrimaryKey val key: String,
    val value: String,
    val updatedAt: Long = System.currentTimeMillis()
)
