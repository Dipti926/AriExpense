package com.ariexpense.app.di

import android.content.Context
import com.ariexpense.app.data.local.AriExpenseDatabase
import com.ariexpense.app.data.local.SeedData
import com.ariexpense.app.data.repository.ExpenseRepository
import com.ariexpense.app.data.repository.PreferencesRepository
import com.ariexpense.app.data.repository.WealthRepository
import com.ariexpense.app.data.settings.SettingsRepository
import com.ariexpense.app.data.sync.BackupImporter
import com.ariexpense.app.data.sync.CloudSyncManager
import com.ariexpense.app.data.sync.CloudSyncWorker
import com.ariexpense.app.data.sync.GoogleAuthManager
import com.ariexpense.app.data.sync.GoogleDriveSyncClient
import com.ariexpense.app.data.sync.ScheduledTransactionWorker
import com.ariexpense.app.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Lightweight manual dependency injection container for AriExpense.
 */
class AppContainer(private val appContext: Context) {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val database: AriExpenseDatabase = AriExpenseDatabase.getInstance(appContext)

    private val refreshWidgets: () -> Unit = {
        applicationScope.launch {
            WidgetUpdater.refreshAll(appContext)
        }
    }

    private val onLocalDataChanged: () -> Unit = {
        CloudSyncWorker.enqueue(appContext)
        refreshWidgets()
    }

    val settingsRepository: SettingsRepository = SettingsRepository(
        context = appContext,
        scope = applicationScope,
        onWidgetRelevantSettingChanged = refreshWidgets
    )

    val preferencesRepository: PreferencesRepository = PreferencesRepository(
        preferenceDao = database.preferenceDao(),
        onPreferenceChanged = { CloudSyncWorker.enqueue(appContext) }
    )

    val expenseRepository: ExpenseRepository = ExpenseRepository(
        accountDao = database.accountDao(),
        categoryDao = database.categoryDao(),
        transactionDao = database.transactionDao(),
        scheduledTransactionDao = database.scheduledTransactionDao(),
        pinnedTransactionDao = database.pinnedTransactionDao(),
        budgetDao = database.budgetDao(),
        subscriptionDao = database.subscriptionDao(),
        goalDao = database.goalDao(),
        loanDao = database.loanDao(),
        onLocalDataChanged = onLocalDataChanged
    )

    val wealthRepository: WealthRepository = WealthRepository(
        wealthDao = database.wealthDao(),
        onLocalDataChanged = onLocalDataChanged
    )

    val googleAuthManager: GoogleAuthManager = GoogleAuthManager(appContext)
    val googleDriveSyncClient: GoogleDriveSyncClient = GoogleDriveSyncClient()
    val cloudSyncManager: CloudSyncManager = CloudSyncManager(
        db = database,
        authManager = googleAuthManager,
        driveClient = googleDriveSyncClient,
        preferencesRepository = preferencesRepository,
        settingsRepository = settingsRepository
    )
    val backupImporter: BackupImporter = BackupImporter(
        context = appContext,
        cloudSyncManager = cloudSyncManager
    )

    suspend fun ensureSeeded() {
        SeedData.seedIfEmpty(database)
        SeedData.deduplicateExistingCategories(database)
        val legacyPrefs = preferencesRepository.preferences.first()
        settingsRepository.migrateLegacyThemeIfNeeded(legacyPrefs.themeStyle)
    }

    suspend fun runStartupScheduledCheck() {
        val currentSettings = settingsRepository.getCurrentSettings()
        if (currentSettings.autoPayScheduled) {
            val posted = expenseRepository.processOverdueScheduledTransactions(System.currentTimeMillis())
            if (posted > 0) {
                WidgetUpdater.refreshAll(appContext)
            }
        }
    }

    fun triggerScheduledTransactionWorker() {
        ScheduledTransactionWorker.schedulePeriodic(appContext)
        ScheduledTransactionWorker.runNow(appContext)
    }
}
