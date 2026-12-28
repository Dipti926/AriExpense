package com.ariexpense.app.data.sync

import com.ariexpense.app.data.local.AccountEntity
import com.ariexpense.app.data.local.AriExpenseDatabase
import com.ariexpense.app.data.local.BudgetEntity
import com.ariexpense.app.data.local.CategoryEntity
import com.ariexpense.app.data.local.SeedData
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.local.UserPreferenceEntity
import com.ariexpense.app.data.local.WealthItemEntity
import com.ariexpense.app.data.local.WealthSnapshotEntity
import com.ariexpense.app.data.model.CloudSyncSnapshot
import com.ariexpense.app.data.model.SyncAccountDto
import com.ariexpense.app.data.model.SyncBudgetDto
import com.ariexpense.app.data.model.SyncCategoryDto
import com.ariexpense.app.data.model.SyncPreferenceDto
import com.ariexpense.app.data.model.SyncTransactionDto
import com.ariexpense.app.data.model.SyncWealthItemDto
import com.ariexpense.app.data.model.SyncWealthSnapshotDto
import com.ariexpense.app.data.repository.PreferencesRepository
import com.ariexpense.app.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed class CloudSyncOutcome {
    data class Success(val syncedAt: Long, val message: String) : CloudSyncOutcome()
    data class NeedsConsent(val message: String, val recoverIntent: android.content.Intent?) : CloudSyncOutcome()
    data class Error(val message: String) : CloudSyncOutcome()
}

/**
 * Coordinates snapshot serialization, latest-updatedAt conflict resolution per record,
 * Google Drive upload/download, and local JSON/CSV backup export & import.
 */
class CloudSyncManager(
    private val db: AriExpenseDatabase,
    private val authManager: GoogleAuthManager,
    private val driveClient: GoogleDriveSyncClient,
    private val preferencesRepository: PreferencesRepository
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun syncNow(): CloudSyncOutcome = withContext(Dispatchers.IO) {
        val email = preferencesRepository.getString(SeedData.PrefKeys.GOOGLE_EMAIL)
            ?.takeIf { it.isNotBlank() }
            ?: return@withContext CloudSyncOutcome.Error("Sign in with Google first to enable Drive sync.")

        val tokenResult = authManager.getDriveAccessToken(email)
        val accessToken = when (tokenResult) {
            is TokenResult.Success -> tokenResult.accessToken
            is TokenResult.NeedsConsent -> return@withContext CloudSyncOutcome.NeedsConsent(
                tokenResult.message,
                tokenResult.recoverIntent
            )
            is TokenResult.Error -> return@withContext CloudSyncOutcome.Error(tokenResult.message)
        }

        return@withContext try {
            val cachedFolderId = preferencesRepository.getString(SeedData.PrefKeys.DRIVE_FOLDER_ID)
            val cachedFileId = preferencesRepository.getString(SeedData.PrefKeys.DRIVE_FILE_ID)

            // 1. Download remote snapshot if it exists and merge into local Room DB (latest updatedAt wins)
            val download = driveClient.downloadLatestSnapshot(accessToken, cachedFolderId, cachedFileId)
            val remoteSnapshot = download.jsonContent?.let {
                runCatching { json.decodeFromString<CloudSyncSnapshot>(it) }.getOrNull()
            }
            if (remoteSnapshot != null) {
                mergeSnapshotIntoLocal(remoteSnapshot)
            }

            // 2. Build merged snapshot from local Room DB and upload back to Google Drive
            val mergedLocalJson = exportSnapshotJson()
            val location = driveClient.uploadSnapshot(
                accessToken = accessToken,
                folderId = download.location.folderId,
                existingFileId = download.location.fileId.ifBlank { cachedFileId },
                jsonContent = mergedLocalJson
            )
            val now = System.currentTimeMillis()
            preferencesRepository.setSyncMetadata(now, location.folderId, location.fileId)
            CloudSyncOutcome.Success(now, "Synced to AriExpense Backups on Google Drive")
        } catch (e: Exception) {
            CloudSyncOutcome.Error(e.message ?: "Google Drive sync failed")
        }
    }

    suspend fun restoreFromCloud(): CloudSyncOutcome = withContext(Dispatchers.IO) {
        val email = preferencesRepository.getString(SeedData.PrefKeys.GOOGLE_EMAIL)
            ?.takeIf { it.isNotBlank() }
            ?: return@withContext CloudSyncOutcome.Error("Sign in with Google first to restore from Drive.")

        val tokenResult = authManager.getDriveAccessToken(email)
        val accessToken = when (tokenResult) {
            is TokenResult.Success -> tokenResult.accessToken
            is TokenResult.NeedsConsent -> return@withContext CloudSyncOutcome.NeedsConsent(
                tokenResult.message,
                tokenResult.recoverIntent
            )
            is TokenResult.Error -> return@withContext CloudSyncOutcome.Error(tokenResult.message)
        }

        return@withContext try {
            val cachedFolderId = preferencesRepository.getString(SeedData.PrefKeys.DRIVE_FOLDER_ID)
            val cachedFileId = preferencesRepository.getString(SeedData.PrefKeys.DRIVE_FILE_ID)
            val download = driveClient.downloadLatestSnapshot(accessToken, cachedFolderId, cachedFileId)
            val content = download.jsonContent
                ?: return@withContext CloudSyncOutcome.Error("No backup file found in 'AriExpense Backups' yet.")
            val snapshot = json.decodeFromString<CloudSyncSnapshot>(content)
            mergeSnapshotIntoLocal(snapshot)
            val now = System.currentTimeMillis()
            preferencesRepository.setSyncMetadata(now, download.location.folderId, download.location.fileId)
            CloudSyncOutcome.Success(now, "Restored ${snapshot.transactions.size} transactions & wealth history")
        } catch (e: Exception) {
            CloudSyncOutcome.Error(e.message ?: "Restore from Google Drive failed")
        }
    }

    suspend fun exportSnapshotJson(): String = withContext(Dispatchers.IO) {
        val excludedPrefs = setOf(
            SeedData.PrefKeys.GOOGLE_EMAIL,
            SeedData.PrefKeys.GOOGLE_NAME,
            SeedData.PrefKeys.DRIVE_FILE_ID,
            SeedData.PrefKeys.DRIVE_FOLDER_ID,
            SeedData.PrefKeys.LAST_SYNC_AT
        )
        val snapshot = CloudSyncSnapshot(
            schemaVersion = 1,
            appName = "AriExpense",
            exportedAt = System.currentTimeMillis(),
            accounts = db.accountDao().getAllIncludingDeleted().map {
                SyncAccountDto(
                    id = it.id,
                    name = it.name,
                    institution = it.institution,
                    accountType = it.accountType,
                    initialBalance = it.initialBalance,
                    currentBalance = it.currentBalance,
                    colorHex = it.colorHex,
                    isDefault = it.isDefault,
                    updatedAt = it.updatedAt,
                    isDeleted = it.isDeleted
                )
            },
            categories = db.categoryDao().getAllIncludingDeleted().map {
                SyncCategoryDto(
                    id = it.id,
                    name = it.name,
                    iconKey = it.iconKey,
                    colorHex = it.colorHex,
                    isIncome = it.isIncome,
                    defaultBudget = it.defaultBudget,
                    sortOrder = it.sortOrder,
                    updatedAt = it.updatedAt,
                    isDeleted = it.isDeleted
                )
            },
            transactions = db.transactionDao().getAllIncludingDeleted().map {
                SyncTransactionDto(
                    id = it.id,
                    title = it.title,
                    amount = it.amount,
                    type = it.type,
                    categoryId = it.categoryId,
                    accountId = it.accountId,
                    toAccountId = it.toAccountId,
                    timestamp = it.timestamp,
                    notes = it.notes,
                    updatedAt = it.updatedAt,
                    isDeleted = it.isDeleted
                )
            },
            budgets = db.budgetDao().getAllIncludingDeleted().map {
                SyncBudgetDto(
                    id = it.id,
                    monthKey = it.monthKey,
                    categoryId = it.categoryId,
                    limitAmount = it.limitAmount,
                    updatedAt = it.updatedAt,
                    isDeleted = it.isDeleted
                )
            },
            wealthItems = db.wealthDao().getAllItemsIncludingDeleted().map {
                SyncWealthItemDto(
                    id = it.id,
                    name = it.name,
                    subtitle = it.subtitle,
                    bucketType = it.bucketType,
                    iconKey = it.iconKey,
                    colorHex = it.colorHex,
                    sortOrder = it.sortOrder,
                    updatedAt = it.updatedAt,
                    isDeleted = it.isDeleted
                )
            },
            wealthSnapshots = db.wealthDao().getAllSnapshotsIncludingDeleted().map {
                SyncWealthSnapshotDto(
                    id = it.id,
                    monthKey = it.monthKey,
                    wealthItemId = it.wealthItemId,
                    value = it.value,
                    updatedAt = it.updatedAt,
                    isDeleted = it.isDeleted
                )
            },
            preferences = db.preferenceDao().getAll()
                .filterNot { it.key in excludedPrefs }
                .map { SyncPreferenceDto(it.key, it.value, it.updatedAt) }
        )
        json.encodeToString(snapshot)
    }

    suspend fun importSnapshotJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val snapshot = json.decodeFromString<CloudSyncSnapshot>(rawJson)
            mergeSnapshotIntoLocal(snapshot)
            snapshot.transactions.size
        }
    }

    suspend fun mergeSnapshot(snapshot: CloudSyncSnapshot) = withContext(Dispatchers.IO) {
        mergeSnapshotIntoLocal(snapshot)
    }

    suspend fun exportTransactionsCsv(): String = withContext(Dispatchers.IO) {
        val accounts = db.accountDao().getAllIncludingDeleted().associateBy { it.id }
        val categories = db.categoryDao().getAllIncludingDeleted().associateBy { it.id }
        val txs = db.transactionDao().getAllIncludingDeleted()
            .filterNot { it.isDeleted }
            .sortedByDescending { it.timestamp }

        buildString {
            appendLine("Date,Title,Type,Category,Account,Amount_INR,Notes")
            txs.forEach { tx ->
                val date = DateUtils.toLocalDate(tx.timestamp).toString()
                val cat = categories[tx.categoryId]?.name ?: "Other"
                val acc = accounts[tx.accountId]?.name ?: "Account"
                val safeTitle = tx.title.replace("\"", "\"\"")
                val safeNotes = tx.notes.replace("\"", "\"\"")
                appendLine("$date,\"$safeTitle\",${tx.type},\"$cat\",\"$acc\",${tx.amount},\"$safeNotes\"")
            }
        }
    }

    /**
     * Per-record Last-Write-Wins (LWW) conflict resolution using `updatedAt`.
     * Soft-deleted records (`isDeleted = true`) are preserved during merge so deletions propagate.
     */
    private suspend fun mergeSnapshotIntoLocal(remote: CloudSyncSnapshot) {
        val localAccounts = db.accountDao().getAllIncludingDeleted().associateBy { it.id }
        val accountsToUpsert = remote.accounts.filter { dto ->
            val local = localAccounts[dto.id]
            local == null || dto.updatedAt > local.updatedAt
        }.map {
            AccountEntity(
                it.id, it.name, it.institution, it.accountType, it.initialBalance,
                it.currentBalance, it.colorHex, it.isDefault, it.updatedAt, it.isDeleted
            )
        }
        if (accountsToUpsert.isNotEmpty()) db.accountDao().upsertAll(accountsToUpsert)

        val localCategories = db.categoryDao().getAllIncludingDeleted().associateBy { it.id }
        val canonicalIdByNormName = mutableMapOf<String, String>()
        localCategories.values.filterNot { it.isDeleted }.forEach { cat ->
            canonicalIdByNormName.putIfAbsent(com.ariexpense.app.data.model.normalizeCategoryName(cat.name), cat.id)
        }
        val categoryIdRemap = mutableMapOf<String, String>()
        val catsToUpsert = mutableListOf<CategoryEntity>()
        remote.categories.forEach { dto ->
            val normName = com.ariexpense.app.data.model.normalizeCategoryName(dto.name)
            val existingCanonicalId = canonicalIdByNormName[normName]
            if (existingCanonicalId != null && existingCanonicalId != dto.id) {
                categoryIdRemap[dto.id] = existingCanonicalId
                return@forEach
            }
            canonicalIdByNormName.putIfAbsent(normName, dto.id)
            val local = localCategories[dto.id]
            if (local == null || dto.updatedAt > local.updatedAt) {
                catsToUpsert.add(
                    CategoryEntity(
                        dto.id, dto.name.trim(), dto.iconKey, dto.colorHex, dto.isIncome,
                        dto.defaultBudget, dto.sortOrder, dto.updatedAt, dto.isDeleted
                    )
                )
            }
        }
        if (catsToUpsert.isNotEmpty()) db.categoryDao().upsertAll(catsToUpsert)

        val localTxs = db.transactionDao().getAllIncludingDeleted().associateBy { it.id }
        val txsToUpsert = remote.transactions.filter { dto ->
            val local = localTxs[dto.id]
            local == null || dto.updatedAt > local.updatedAt
        }.map {
            val mappedCatId = categoryIdRemap[it.categoryId] ?: it.categoryId
            TransactionEntity(
                it.id, it.title, it.amount, it.type, mappedCatId, it.accountId,
                it.toAccountId, it.timestamp, it.notes, it.updatedAt, it.isDeleted
            )
        }
        if (txsToUpsert.isNotEmpty()) db.transactionDao().upsertAll(txsToUpsert)

        val localBudgets = db.budgetDao().getAllIncludingDeleted().associateBy { it.id }
        val budgetsToUpsert = remote.budgets.filter { dto ->
            val local = localBudgets[dto.id]
            local == null || dto.updatedAt > local.updatedAt
        }.map {
            val mappedCatId = it.categoryId?.let { cid -> categoryIdRemap[cid] ?: cid }
            BudgetEntity(it.id, it.monthKey, mappedCatId, it.limitAmount, it.updatedAt, it.isDeleted)
        }
        if (budgetsToUpsert.isNotEmpty()) db.budgetDao().upsertAll(budgetsToUpsert)

        val localWealthItems = db.wealthDao().getAllItemsIncludingDeleted().associateBy { it.id }
        val wealthItemsToUpsert = remote.wealthItems.filter { dto ->
            val local = localWealthItems[dto.id]
            local == null || dto.updatedAt > local.updatedAt
        }.map {
            WealthItemEntity(
                it.id, it.name, it.subtitle, it.bucketType, it.iconKey,
                it.colorHex, it.sortOrder, it.updatedAt, it.isDeleted
            )
        }
        if (wealthItemsToUpsert.isNotEmpty()) db.wealthDao().upsertItems(wealthItemsToUpsert)

        val localSnapshots = db.wealthDao().getAllSnapshotsIncludingDeleted().associateBy { it.id }
        val snapshotsToUpsert = remote.wealthSnapshots.filter { dto ->
            val local = localSnapshots[dto.id]
            local == null || dto.updatedAt > local.updatedAt
        }.map {
            WealthSnapshotEntity(it.id, it.monthKey, it.wealthItemId, it.value, it.updatedAt, it.isDeleted)
        }
        if (snapshotsToUpsert.isNotEmpty()) db.wealthDao().upsertSnapshots(snapshotsToUpsert)

        val localPrefs = db.preferenceDao().getAll().associateBy { it.key }
        val prefsToUpsert = remote.preferences.filter { dto ->
            val local = localPrefs[dto.key]
            local == null || dto.updatedAt > local.updatedAt
        }.map {
            UserPreferenceEntity(it.key, it.value, it.updatedAt)
        }
        if (prefsToUpsert.isNotEmpty()) db.preferenceDao().upsertAll(prefsToUpsert)
    }
}
