package com.ariexpense.app.data.sync

import com.ariexpense.app.data.local.AccountEntity
import com.ariexpense.app.data.local.AriExpenseDatabase
import com.ariexpense.app.data.local.BudgetEntity
import com.ariexpense.app.data.local.CategoryEntity
import com.ariexpense.app.data.local.GoalEntity
import com.ariexpense.app.data.local.LoanEntity
import com.ariexpense.app.data.local.PinnedTransactionEntity
import com.ariexpense.app.data.local.ScheduledTransactionEntity
import com.ariexpense.app.data.local.SeedData
import com.ariexpense.app.data.local.SubscriptionEntity
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.local.UserPreferenceEntity
import com.ariexpense.app.data.local.WealthItemEntity
import com.ariexpense.app.data.local.WealthSnapshotEntity
import com.ariexpense.app.data.model.CloudSyncSnapshot
import com.ariexpense.app.data.model.SyncAccountDto
import com.ariexpense.app.data.model.SyncBudgetDto
import com.ariexpense.app.data.model.SyncCategoryDto
import com.ariexpense.app.data.model.SyncGoalDto
import com.ariexpense.app.data.model.SyncLoanDto
import com.ariexpense.app.data.model.SyncPinnedTransactionDto
import com.ariexpense.app.data.model.SyncPreferenceDto
import com.ariexpense.app.data.model.SyncScheduledTransactionDto
import com.ariexpense.app.data.model.SyncSubscriptionDto
import com.ariexpense.app.data.model.SyncTransactionDto
import com.ariexpense.app.data.model.SyncWealthItemDto
import com.ariexpense.app.data.model.SyncWealthSnapshotDto
import com.ariexpense.app.data.model.normalizeCategoryName
import com.ariexpense.app.data.repository.PreferencesRepository
import com.ariexpense.app.data.settings.SettingsRepository
import com.ariexpense.app.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.math.roundToLong

sealed class CloudSyncOutcome {
    data class Success(val syncedAt: Long, val message: String) : CloudSyncOutcome()
    data class NeedsConsent(val message: String, val recoverIntent: android.content.Intent?) : CloudSyncOutcome()
    data class Error(val message: String) : CloudSyncOutcome()
}

data class MergeDedupStats(
    val importedCount: Int,
    val duplicatesSkipped: Int
)

/**
 * Coordinates snapshot serialization, latest-updatedAt conflict resolution per record,
 * duplicate-aware external imports, Google Drive upload/download, and local exports.
 */
class CloudSyncManager(
    private val db: AriExpenseDatabase,
    private val authManager: GoogleAuthManager,
    private val driveClient: GoogleDriveSyncClient,
    private val preferencesRepository: PreferencesRepository,
    private val settingsRepository: SettingsRepository? = null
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

            val download = driveClient.downloadLatestSnapshot(accessToken, cachedFolderId, cachedFileId)
            val remoteSnapshot = download.jsonContent?.let {
                runCatching { json.decodeFromString<CloudSyncSnapshot>(it) }.getOrNull()
            }
            if (remoteSnapshot != null) {
                mergeSnapshotIntoLocal(remoteSnapshot, deduplicateTransactions = false)
            }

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
            mergeSnapshotIntoLocal(snapshot, deduplicateTransactions = false)
            val now = System.currentTimeMillis()
            preferencesRepository.setSyncMetadata(now, download.location.folderId, download.location.fileId)
            CloudSyncOutcome.Success(now, "Restored ${snapshot.transactions.size} transactions & wealth history")
        } catch (e: Exception) {
            CloudSyncOutcome.Error(e.message ?: "Restore from Google Drive failed")
        }
    }

    suspend fun buildSnapshot(): CloudSyncSnapshot = withContext(Dispatchers.IO) {
        val excludedPrefs = setOf(
            SeedData.PrefKeys.GOOGLE_EMAIL,
            SeedData.PrefKeys.GOOGLE_NAME,
            SeedData.PrefKeys.DRIVE_FILE_ID,
            SeedData.PrefKeys.DRIVE_FOLDER_ID,
            SeedData.PrefKeys.LAST_SYNC_AT
        )
        val prefDtos = db.preferenceDao().getAll()
            .filterNot { it.key in excludedPrefs }
            .map { SyncPreferenceDto(it.key, it.value, it.updatedAt) }
            .toMutableList()
        settingsRepository?.let { repo ->
            val serialized = repo.exportSettingsJson()
            prefDtos.add(SyncPreferenceDto(SETTINGS_PREF_KEY, serialized, System.currentTimeMillis()))
        }

        CloudSyncSnapshot(
            schemaVersion = 3,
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
                    sortOrder = it.sortOrder,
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
                    attachmentUri = it.attachmentUri,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                    isDeleted = it.isDeleted
                )
            },
            scheduledTransactions = db.scheduledTransactionDao().getAllIncludingDeleted().map {
                SyncScheduledTransactionDto(
                    id = it.id,
                    title = it.title,
                    amount = it.amount,
                    type = it.type,
                    categoryId = it.categoryId,
                    accountId = it.accountId,
                    toAccountId = it.toAccountId,
                    nextDueAt = it.nextDueAt,
                    recurrence = it.recurrence,
                    isVariableAmount = it.isVariableAmount,
                    notes = it.notes,
                    isActive = it.isActive,
                    lastPaidAt = it.lastPaidAt,
                    updatedAt = it.updatedAt,
                    isDeleted = it.isDeleted
                )
            },
            pinnedTransactions = db.pinnedTransactionDao().getAllIncludingDeleted().map {
                SyncPinnedTransactionDto(
                    id = it.id,
                    title = it.title,
                    amount = it.amount,
                    type = it.type,
                    categoryId = it.categoryId,
                    accountId = it.accountId,
                    toAccountId = it.toAccountId,
                    notes = it.notes,
                    sortOrder = it.sortOrder,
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
                    sortOrder = it.sortOrder,
                    updatedAt = it.updatedAt,
                    isDeleted = it.isDeleted
                )
            },
            subscriptions = db.subscriptionDao().getAllIncludingDeleted().map {
                SyncSubscriptionDto(
                    id = it.id,
                    title = it.title,
                    amount = it.amount,
                    categoryId = it.categoryId,
                    accountId = it.accountId,
                    billingCycle = it.billingCycle,
                    nextBillingDate = it.nextBillingDate,
                    autoPay = it.autoPay,
                    isActive = it.isActive,
                    notes = it.notes,
                    sortOrder = it.sortOrder,
                    updatedAt = it.updatedAt,
                    isDeleted = it.isDeleted
                )
            },
            goals = db.goalDao().getAllIncludingDeleted().map {
                SyncGoalDto(
                    id = it.id,
                    name = it.name,
                    targetAmount = it.targetAmount,
                    savedAmount = it.savedAmount,
                    targetDate = it.targetDate,
                    iconName = it.iconName,
                    colorHex = it.colorHex,
                    transactionCount = it.transactionCount,
                    sortOrder = it.sortOrder,
                    updatedAt = it.updatedAt,
                    isDeleted = it.isDeleted
                )
            },
            loans = db.loanDao().getAllIncludingDeleted().map {
                SyncLoanDto(
                    id = it.id,
                    title = it.title,
                    personOrLender = it.personOrLender,
                    loanCategory = it.loanCategory,
                    direction = it.direction,
                    principalAmount = it.principalAmount,
                    paidAmount = it.paidAmount,
                    interestRate = it.interestRate,
                    startDate = it.startDate,
                    dueDate = it.dueDate,
                    isSettled = it.isSettled,
                    notes = it.notes,
                    sortOrder = it.sortOrder,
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
            preferences = prefDtos
        )
    }

    suspend fun exportSnapshotJson(): String = withContext(Dispatchers.IO) {
        json.encodeToString(buildSnapshot())
    }

    suspend fun importSnapshotJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val snapshot = json.decodeFromString<CloudSyncSnapshot>(rawJson)
            mergeSnapshotIntoLocal(snapshot, deduplicateTransactions = false)
            snapshot.transactions.size
        }
    }

    suspend fun mergeSnapshot(snapshot: CloudSyncSnapshot) = withContext(Dispatchers.IO) {
        mergeSnapshotIntoLocal(snapshot, deduplicateTransactions = false)
    }

    suspend fun mergeSnapshotWithDuplicateCheck(snapshot: CloudSyncSnapshot): MergeDedupStats = withContext(Dispatchers.IO) {
        mergeSnapshotIntoLocal(snapshot, deduplicateTransactions = true)
    }

    suspend fun exportTransactionsCsv(
        startMillis: Long? = null,
        endMillis: Long? = null
    ): String = withContext(Dispatchers.IO) {
        ExternalDataExporters.exportTransactionsCsv(
            transactions = db.transactionDao().getAllIncludingDeleted(),
            accounts = db.accountDao().getAllIncludingDeleted(),
            categories = db.categoryDao().getAllIncludingDeleted(),
            startMillis = startMillis,
            endMillis = endMillis
        )
    }

    suspend fun exportCashewSqlBackup(): String = withContext(Dispatchers.IO) {
        ExternalDataExporters.exportCashewSqlDump(
            accounts = db.accountDao().getAllIncludingDeleted(),
            categories = db.categoryDao().getAllIncludingDeleted(),
            transactions = db.transactionDao().getAllIncludingDeleted(),
            budgets = db.budgetDao().getAllIncludingDeleted()
        )
    }

    private fun txDuplicateSignature(
        timestamp: Long,
        title: String,
        amount: Double,
        type: String
    ): String {
        val dateStr = DateUtils.toLocalDate(timestamp).toString()
        val normTitle = title.trim().lowercase(Locale.ENGLISH).replace(Regex("\\s+"), " ")
        val amtPaise = (amount * 100.0).roundToLong()
        return "$dateStr|$normTitle|$amtPaise|$type"
    }

    private suspend fun mergeSnapshotIntoLocal(
        remote: CloudSyncSnapshot,
        deduplicateTransactions: Boolean
    ): MergeDedupStats {
        val localAccounts = db.accountDao().getAllIncludingDeleted().associateBy { it.id }
        val accountsToUpsert = remote.accounts.filter { dto ->
            val local = localAccounts[dto.id]
            local == null || dto.updatedAt > local.updatedAt
        }.map {
            AccountEntity(
                it.id, it.name, it.institution, it.accountType, it.initialBalance,
                it.currentBalance, it.colorHex, it.isDefault, it.sortOrder, it.updatedAt, it.isDeleted
            )
        }
        if (accountsToUpsert.isNotEmpty()) db.accountDao().upsertAll(accountsToUpsert)

        val localCategories = db.categoryDao().getAllIncludingDeleted().associateBy { it.id }
        val canonicalIdByNormName = mutableMapOf<String, String>()
        localCategories.values.filterNot { it.isDeleted }.forEach { cat ->
            canonicalIdByNormName.putIfAbsent(normalizeCategoryName(cat.name), cat.id)
        }
        val categoryIdRemap = mutableMapOf<String, String>()
        val catsToUpsert = mutableListOf<CategoryEntity>()
        remote.categories.forEach { dto ->
            val normName = normalizeCategoryName(dto.name)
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

        val localTxs = db.transactionDao().getAllIncludingDeleted()
        val localTxById = localTxs.associateBy { it.id }
        val existingSignatures = if (deduplicateTransactions) {
            localTxs.filterNot { it.isDeleted }.map { tx ->
                txDuplicateSignature(tx.timestamp, tx.title, tx.amount, tx.type)
            }.toMutableSet()
        } else mutableSetOf()

        var duplicatesSkipped = 0
        val txsToUpsert = mutableListOf<TransactionEntity>()
        remote.transactions.forEach { dto ->
            val local = localTxById[dto.id]
            if (deduplicateTransactions && local == null && !dto.isDeleted) {
                val sig = txDuplicateSignature(dto.timestamp, dto.title, dto.amount, dto.type)
                if (!existingSignatures.add(sig)) {
                    duplicatesSkipped++
                    return@forEach
                }
            }
            if (local == null || dto.updatedAt > local.updatedAt) {
                val mappedCatId = categoryIdRemap[dto.categoryId] ?: dto.categoryId
                val resolvedCreatedAt = if (dto.createdAt > 0L) dto.createdAt else (local?.createdAt ?: dto.updatedAt)
                txsToUpsert.add(
                    TransactionEntity(
                        dto.id, dto.title, dto.amount, dto.type, mappedCatId, dto.accountId,
                        dto.toAccountId, dto.timestamp, dto.notes, dto.attachmentUri,
                        resolvedCreatedAt, dto.updatedAt, dto.isDeleted
                    )
                )
            }
        }
        if (txsToUpsert.isNotEmpty()) db.transactionDao().upsertAll(txsToUpsert)

        // Scheduled transactions
        val localScheduled = db.scheduledTransactionDao().getAllIncludingDeleted().associateBy { it.id }
        val scheduledToUpsert = remote.scheduledTransactions.filter { dto ->
            val local = localScheduled[dto.id]
            local == null || dto.updatedAt > local.updatedAt
        }.map { dto ->
            ScheduledTransactionEntity(
                id = dto.id,
                title = dto.title,
                amount = dto.amount,
                type = dto.type,
                categoryId = categoryIdRemap[dto.categoryId] ?: dto.categoryId,
                accountId = dto.accountId,
                toAccountId = dto.toAccountId,
                nextDueAt = dto.nextDueAt,
                recurrence = dto.recurrence,
                isVariableAmount = dto.isVariableAmount,
                notes = dto.notes,
                isActive = dto.isActive,
                lastPaidAt = dto.lastPaidAt,
                updatedAt = dto.updatedAt,
                isDeleted = dto.isDeleted
            )
        }
        if (scheduledToUpsert.isNotEmpty()) db.scheduledTransactionDao().upsertAll(scheduledToUpsert)

        // Pinned transactions
        val localPinned = db.pinnedTransactionDao().getAllIncludingDeleted().associateBy { it.id }
        val pinnedToUpsert = remote.pinnedTransactions.filter { dto ->
            val local = localPinned[dto.id]
            local == null || dto.updatedAt > local.updatedAt
        }.map { dto ->
            PinnedTransactionEntity(
                id = dto.id,
                title = dto.title,
                amount = dto.amount,
                type = dto.type,
                categoryId = categoryIdRemap[dto.categoryId] ?: dto.categoryId,
                accountId = dto.accountId,
                toAccountId = dto.toAccountId,
                notes = dto.notes,
                sortOrder = dto.sortOrder,
                updatedAt = dto.updatedAt,
                isDeleted = dto.isDeleted
            )
        }
        if (pinnedToUpsert.isNotEmpty()) db.pinnedTransactionDao().upsertAll(pinnedToUpsert)

        val localBudgets = db.budgetDao().getAllIncludingDeleted().associateBy { it.id }
        val budgetsToUpsert = remote.budgets.filter { dto ->
            val local = localBudgets[dto.id]
            local == null || dto.updatedAt > local.updatedAt
        }.map {
            val mappedCatId = it.categoryId?.let { cid -> categoryIdRemap[cid] ?: cid }
            BudgetEntity(it.id, it.monthKey, mappedCatId, it.limitAmount, it.sortOrder, it.updatedAt, it.isDeleted)
        }
        if (budgetsToUpsert.isNotEmpty()) db.budgetDao().upsertAll(budgetsToUpsert)

        // Subscriptions (v3+)
        val localSubs = db.subscriptionDao().getAllIncludingDeleted().associateBy { it.id }
        val subsToUpsert = remote.subscriptions.filter { dto ->
            val local = localSubs[dto.id]
            local == null || dto.updatedAt > local.updatedAt
        }.map { dto ->
            SubscriptionEntity(
                id = dto.id,
                title = dto.title,
                amount = dto.amount,
                categoryId = categoryIdRemap[dto.categoryId] ?: dto.categoryId,
                accountId = dto.accountId,
                billingCycle = dto.billingCycle,
                nextBillingDate = dto.nextBillingDate,
                autoPay = dto.autoPay,
                isActive = dto.isActive,
                notes = dto.notes,
                sortOrder = dto.sortOrder,
                updatedAt = dto.updatedAt,
                isDeleted = dto.isDeleted
            )
        }
        if (subsToUpsert.isNotEmpty()) db.subscriptionDao().upsertAll(subsToUpsert)

        // Goals (v3+)
        val localGoals = db.goalDao().getAllIncludingDeleted().associateBy { it.id }
        val goalsToUpsert = remote.goals.filter { dto ->
            val local = localGoals[dto.id]
            local == null || dto.updatedAt > local.updatedAt
        }.map { dto ->
            GoalEntity(
                id = dto.id,
                name = dto.name,
                targetAmount = dto.targetAmount,
                savedAmount = dto.savedAmount,
                targetDate = dto.targetDate,
                iconName = dto.iconName,
                colorHex = dto.colorHex,
                transactionCount = dto.transactionCount,
                sortOrder = dto.sortOrder,
                updatedAt = dto.updatedAt,
                isDeleted = dto.isDeleted
            )
        }
        if (goalsToUpsert.isNotEmpty()) db.goalDao().upsertAll(goalsToUpsert)

        // Loans (v3+)
        val localLoans = db.loanDao().getAllIncludingDeleted().associateBy { it.id }
        val loansToUpsert = remote.loans.filter { dto ->
            val local = localLoans[dto.id]
            local == null || dto.updatedAt > local.updatedAt
        }.map { dto ->
            LoanEntity(
                id = dto.id,
                title = dto.title,
                personOrLender = dto.personOrLender,
                loanCategory = dto.loanCategory,
                direction = dto.direction,
                principalAmount = dto.principalAmount,
                paidAmount = dto.paidAmount,
                interestRate = dto.interestRate,
                startDate = dto.startDate,
                dueDate = dto.dueDate,
                isSettled = dto.isSettled,
                notes = dto.notes,
                sortOrder = dto.sortOrder,
                updatedAt = dto.updatedAt,
                isDeleted = dto.isDeleted
            )
        }
        if (loansToUpsert.isNotEmpty()) db.loanDao().upsertAll(loansToUpsert)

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
        if (prefsToUpsert.isNotEmpty()) {
            db.preferenceDao().upsertAll(prefsToUpsert)
            prefsToUpsert.firstOrNull { it.key == SETTINGS_PREF_KEY }?.let { pref ->
                settingsRepository?.importSettingsJson(pref.value)
            }
        }

        return MergeDedupStats(
            importedCount = txsToUpsert.size,
            duplicatesSkipped = duplicatesSkipped
        )
    }

    companion object {
        const val SETTINGS_PREF_KEY = "app_settings_v2"
    }
}
