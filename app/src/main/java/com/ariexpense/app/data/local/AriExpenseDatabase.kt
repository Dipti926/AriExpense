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
        WealthItemEntity::class,
        WealthSnapshotEntity::class,
        UserPreferenceEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class AriExpenseDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun scheduledTransactionDao(): ScheduledTransactionDao
    abstract fun pinnedTransactionDao(): PinnedTransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun wealthDao(): WealthDao
    abstract fun preferenceDao(): PreferenceDao

    companion object {
        private const val DB_NAME = "ariexpense.db"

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

        @Volatile
        private var INSTANCE: AriExpenseDatabase? = null

        fun getInstance(context: Context): AriExpenseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AriExpenseDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
