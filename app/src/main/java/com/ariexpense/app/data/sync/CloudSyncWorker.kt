package com.ariexpense.app.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ariexpense.app.AriExpenseApplication
import com.ariexpense.app.data.local.SeedData

/**
 * WorkManager background worker that syncs Room data to Google Drive
 * whenever the device is connected and auto-sync is enabled.
 */
class CloudSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? AriExpenseApplication ?: return Result.failure()
        val container = app.container
        val autoSync = container.preferencesRepository.getString(SeedData.PrefKeys.AUTO_SYNC)
            ?.toBooleanStrictOrNull() ?: true
        val email = container.preferencesRepository.getString(SeedData.PrefKeys.GOOGLE_EMAIL)

        if (!autoSync || email.isNullOrBlank()) {
            return Result.success()
        }

        return when (container.cloudSyncManager.syncNow()) {
            is CloudSyncOutcome.Success -> Result.success()
            is CloudSyncOutcome.NeedsConsent -> Result.success() // Needs interactive user consent in UI
            is CloudSyncOutcome.Error -> if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "ariexpense_drive_sync"

        fun enqueue(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<CloudSyncWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
