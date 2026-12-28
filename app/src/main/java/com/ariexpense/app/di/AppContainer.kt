package com.ariexpense.app.di

import android.content.Context
import com.ariexpense.app.data.local.AriExpenseDatabase
import com.ariexpense.app.data.local.SeedData
import com.ariexpense.app.data.repository.ExpenseRepository
import com.ariexpense.app.data.repository.PreferencesRepository
import com.ariexpense.app.data.repository.WealthRepository
import com.ariexpense.app.data.sync.BackupImporter
import com.ariexpense.app.data.sync.CloudSyncManager
import com.ariexpense.app.data.sync.CloudSyncWorker
import com.ariexpense.app.data.sync.GoogleAuthManager
import com.ariexpense.app.data.sync.GoogleDriveSyncClient

/**
 * Lightweight manual dependency injection container for AriExpense.
 */
class AppContainer(private val appContext: Context) {
    val database: AriExpenseDatabase = AriExpenseDatabase.getInstance(appContext)

    private val scheduleAutoSync: () -> Unit = {
        CloudSyncWorker.enqueue(appContext)
    }

    val preferencesRepository: PreferencesRepository = PreferencesRepository(
        preferenceDao = database.preferenceDao(),
        onPreferenceChanged = scheduleAutoSync
    )

    val expenseRepository: ExpenseRepository = ExpenseRepository(
        accountDao = database.accountDao(),
        categoryDao = database.categoryDao(),
        transactionDao = database.transactionDao(),
        budgetDao = database.budgetDao(),
        onLocalDataChanged = scheduleAutoSync
    )

    val wealthRepository: WealthRepository = WealthRepository(
        wealthDao = database.wealthDao(),
        onLocalDataChanged = scheduleAutoSync
    )

    val googleAuthManager: GoogleAuthManager = GoogleAuthManager(appContext)
    val googleDriveSyncClient: GoogleDriveSyncClient = GoogleDriveSyncClient()
    val cloudSyncManager: CloudSyncManager = CloudSyncManager(
        db = database,
        authManager = googleAuthManager,
        driveClient = googleDriveSyncClient,
        preferencesRepository = preferencesRepository
    )
    val backupImporter: BackupImporter = BackupImporter(
        context = appContext,
        cloudSyncManager = cloudSyncManager
    )

    suspend fun ensureSeeded() {
        SeedData.seedIfEmpty(database)
        SeedData.deduplicateExistingCategories(database)
    }
}
