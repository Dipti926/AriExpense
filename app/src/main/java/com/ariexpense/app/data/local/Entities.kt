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
    val sortOrder: Int = 0,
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
    val isDeleted: Boolean = false,
    val parentCategoryId: String? = null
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
    val type: String, // EXPENSE, INCOME, TRANSFER, SAVINGS
    val categoryId: String,
    val accountId: String,
    val toAccountId: String? = null,
    val timestamp: Long,
    val notes: String = "",
    val attachmentUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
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
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val name: String = "Budget",
    val colorHex: Long = 0xFF8EC18BL,
    val limitTotalType: String = "BUDGET",
    val limitInputMode: String = "AMOUNT"
)

@Entity(
    tableName = "subscriptions",
    indices = [Index(value = ["nextBillingDate"])]
)
data class SubscriptionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Double,
    val categoryId: String,
    val accountId: String,
    val billingCycle: String, // WEEKLY, MONTHLY, QUARTERLY, YEARLY
    val nextBillingDate: Long,
    val autoPay: Boolean = false,
    val isActive: Boolean = true,
    val notes: String = "",
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val targetAmount: Double,
    val savedAmount: Double,
    val targetDate: Long? = null,
    val iconName: String = "savings",
    val colorHex: Long = 0xFF6BB595L,
    val transactionCount: Int = 0,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey val id: String,
    val title: String,
    val personOrLender: String,
    val loanCategory: String, // ONE_TIME, LONG_TERM
    val direction: String, // LENT, BORROWED
    val principalAmount: Double,
    val paidAmount: Double,
    val interestRate: Double = 0.0,
    val startDate: Long,
    val dueDate: Long? = null,
    val isSettled: Boolean = false,
    val notes: String = "",
    val sortOrder: Int = 0,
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
