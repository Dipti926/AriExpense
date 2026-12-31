package com.ariexpense.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        ScheduledTransactionEntity::class,
        PinnedTransactionEntity::class,
        BudgetEntity::class,
        SubscriptionEntity::class,
        GoalEntity::class,
        LoanEntity::class,
        WealthItemEntity::class,
        WealthSnapshotEntity::class,
        UserPreferenceEntity::class
    ],
    version = 5,
    exportSchema = true
)
abstract class AriExpenseDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun scheduledTransactionDao(): ScheduledTransactionDao
    abstract fun pinnedTransactionDao(): PinnedTransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun goalDao(): GoalDao
    abstract fun loanDao(): LoanDao
    abstract fun wealthDao(): WealthDao
    abstract fun preferenceDao(): PreferenceDao

    companion object {
        private const val DB_NAME = "ariexpense.db"

        /**
         * Defensive non-destructive v1 -> v2 baseline migration for legacy installs.
         * Never drops or clears user data.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `wealth_items` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `subtitle` TEXT NOT NULL,
                        `bucketType` TEXT NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        `colorHex` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `wealth_snapshots` (
                        `id` TEXT NOT NULL,
                        `monthKey` TEXT NOT NULL,
                        `wealthItemId` TEXT NOT NULL,
                        `value` REAL NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_wealth_snapshots_monthKey_wealthItemId` ON `wealth_snapshots` (`monthKey`, `wealthItemId`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_preferences` (
                        `key` TEXT NOT NULL,
                        `value` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`key`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `attachmentUri` TEXT DEFAULT NULL")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `scheduled_transactions` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `type` TEXT NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `accountId` TEXT NOT NULL,
                        `toAccountId` TEXT,
                        `nextDueAt` INTEGER NOT NULL,
                        `recurrence` TEXT NOT NULL,
                        `isVariableAmount` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `lastPaidAt` INTEGER,
                        `updatedAt` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_scheduled_transactions_nextDueAt` ON `scheduled_transactions` (`nextDueAt`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pinned_transactions` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `type` TEXT NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `accountId` TEXT NOT NULL,
                        `toAccountId` TEXT,
                        `notes` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `accounts` ADD COLUMN `sortOrder` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `budgets` ADD COLUMN `sortOrder` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `createdAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `transactions` SET `createdAt` = `updatedAt` WHERE `createdAt` = 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `subscriptions` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `accountId` TEXT NOT NULL,
                        `billingCycle` TEXT NOT NULL,
                        `nextBillingDate` INTEGER NOT NULL,
                        `autoPay` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_subscriptions_nextBillingDate` ON `subscriptions` (`nextBillingDate`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `goals` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `targetAmount` REAL NOT NULL,
                        `savedAmount` REAL NOT NULL,
                        `targetDate` INTEGER,
                        `iconName` TEXT NOT NULL,
                        `colorHex` INTEGER NOT NULL,
                        `transactionCount` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `loans` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `personOrLender` TEXT NOT NULL,
                        `loanCategory` TEXT NOT NULL,
                        `direction` TEXT NOT NULL,
                        `principalAmount` REAL NOT NULL,
                        `paidAmount` REAL NOT NULL,
                        `interestRate` REAL NOT NULL,
                        `startDate` INTEGER NOT NULL,
                        `dueDate` INTEGER,
                        `isSettled` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `categories` ADD COLUMN `parentCategoryId` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `budgets` ADD COLUMN `name` TEXT NOT NULL DEFAULT 'Budget'")
                db.execSQL("ALTER TABLE `budgets` ADD COLUMN `colorHex` INTEGER NOT NULL DEFAULT 4287545739")
                db.execSQL("ALTER TABLE `budgets` ADD COLUMN `limitTotalType` TEXT NOT NULL DEFAULT 'BUDGET'")
                db.execSQL("ALTER TABLE `budgets` ADD COLUMN `limitInputMode` TEXT NOT NULL DEFAULT 'AMOUNT'")
            }
        }

        @Volatile
        private var INSTANCE: AriExpenseDatabase? = null

        fun getInstance(context: Context): AriExpenseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AriExpenseDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
