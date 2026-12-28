package com.ariexpense.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        WealthItemEntity::class,
        WealthSnapshotEntity::class,
        UserPreferenceEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AriExpenseDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun wealthDao(): WealthDao
    abstract fun preferenceDao(): PreferenceDao

    companion object {
        private const val DB_NAME = "ariexpense.db"

        @Volatile
        private var INSTANCE: AriExpenseDatabase? = null

        fun getInstance(context: Context): AriExpenseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AriExpenseDatabase::class.java,
                    DB_NAME
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
