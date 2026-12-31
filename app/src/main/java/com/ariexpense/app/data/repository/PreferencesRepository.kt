package com.ariexpense.app.data.repository

import com.ariexpense.app.data.local.PreferenceDao
import com.ariexpense.app.data.local.SeedData
import com.ariexpense.app.data.local.UserPreferenceEntity
import com.ariexpense.app.data.model.LimitTotalType
import com.ariexpense.app.data.model.SortField
import com.ariexpense.app.data.model.SpendingLimitMode
import com.ariexpense.app.ui.theme.ThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class AppPreferences(
    val displayName: String = "",
    val themeStyle: ThemeStyle = ThemeStyle.SAGE_GREEN,
    val autoSyncEnabled: Boolean = true,
    val lastSyncAt: Long? = null,
    val googleEmail: String? = null,
    val googleName: String? = null,
    val driveFileId: String? = null,
    val driveFolderId: String? = null,
    val sortField: SortField = SortField.DATE_CREATED,
    val sortAscending: Boolean = false,
    val limitTotalType: LimitTotalType = LimitTotalType.BUDGET,
    val spendingLimitMode: SpendingLimitMode = SpendingLimitMode.AMOUNT
)

class PreferencesRepository(
    private val preferenceDao: PreferenceDao,
    private val onPreferenceChanged: () -> Unit
) {
    val preferences: Flow<AppPreferences> = preferenceDao.observeAll().map { rows ->
        val map = rows.associateBy({ it.key }, { it.value })
        AppPreferences(
            displayName = map[SeedData.PrefKeys.DISPLAY_NAME].orEmpty(),
            themeStyle = map[SeedData.PrefKeys.THEME_STYLE]?.let {
                runCatching { ThemeStyle.valueOf(it) }.getOrNull()
            } ?: ThemeStyle.SAGE_GREEN,
            autoSyncEnabled = map[SeedData.PrefKeys.AUTO_SYNC]?.toBooleanStrictOrNull() ?: true,
            lastSyncAt = map[SeedData.PrefKeys.LAST_SYNC_AT]?.toLongOrNull(),
            googleEmail = map[SeedData.PrefKeys.GOOGLE_EMAIL]?.takeIf { it.isNotBlank() },
            googleName = map[SeedData.PrefKeys.GOOGLE_NAME]?.takeIf { it.isNotBlank() },
            driveFileId = map[SeedData.PrefKeys.DRIVE_FILE_ID]?.takeIf { it.isNotBlank() },
            driveFolderId = map[SeedData.PrefKeys.DRIVE_FOLDER_ID]?.takeIf { it.isNotBlank() },
            sortField = map[SeedData.PrefKeys.SORT_FIELD]?.let {
                runCatching { SortField.valueOf(it) }.getOrNull()
            } ?: SortField.DATE_CREATED,
            sortAscending = map[SeedData.PrefKeys.SORT_ASCENDING]?.toBooleanStrictOrNull() ?: false,
            limitTotalType = map[SeedData.PrefKeys.LIMIT_TOTAL_TYPE]?.let {
                runCatching { LimitTotalType.valueOf(it) }.getOrNull()
            } ?: LimitTotalType.BUDGET,
            spendingLimitMode = map[SeedData.PrefKeys.SPENDING_LIMIT_MODE]?.let {
                runCatching { SpendingLimitMode.valueOf(it) }.getOrNull()
            } ?: SpendingLimitMode.AMOUNT
        )
    }

    suspend fun setDisplayName(name: String) {
        save(SeedData.PrefKeys.DISPLAY_NAME, name.trim(), notifySync = true)
    }

    suspend fun setThemeStyle(style: ThemeStyle) {
        save(SeedData.PrefKeys.THEME_STYLE, style.name, notifySync = true)
    }

    suspend fun setAutoSyncEnabled(enabled: Boolean) {
        save(SeedData.PrefKeys.AUTO_SYNC, enabled.toString(), notifySync = false)
    }

    suspend fun setSortPreference(field: SortField, ascending: Boolean) {
        val now = System.currentTimeMillis()
        preferenceDao.upsert(UserPreferenceEntity(SeedData.PrefKeys.SORT_FIELD, field.name, now))
        preferenceDao.upsert(UserPreferenceEntity(SeedData.PrefKeys.SORT_ASCENDING, ascending.toString(), now))
    }

    suspend fun setLimitTotalType(type: LimitTotalType) {
        save(SeedData.PrefKeys.LIMIT_TOTAL_TYPE, type.name, notifySync = false)
    }

    suspend fun setSpendingLimitMode(mode: SpendingLimitMode) {
        save(SeedData.PrefKeys.SPENDING_LIMIT_MODE, mode.name, notifySync = false)
    }

    suspend fun setGoogleAccount(email: String?, name: String?) {
        val now = System.currentTimeMillis()
        preferenceDao.upsert(UserPreferenceEntity(SeedData.PrefKeys.GOOGLE_EMAIL, email.orEmpty(), now))
        preferenceDao.upsert(UserPreferenceEntity(SeedData.PrefKeys.GOOGLE_NAME, name.orEmpty(), now))
    }

    suspend fun setSyncMetadata(lastSyncAt: Long, folderId: String?, fileId: String?) {
        val now = System.currentTimeMillis()
        preferenceDao.upsert(UserPreferenceEntity(SeedData.PrefKeys.LAST_SYNC_AT, lastSyncAt.toString(), now))
        if (!folderId.isNullOrBlank()) {
            preferenceDao.upsert(UserPreferenceEntity(SeedData.PrefKeys.DRIVE_FOLDER_ID, folderId, now))
        }
        if (!fileId.isNullOrBlank()) {
            preferenceDao.upsert(UserPreferenceEntity(SeedData.PrefKeys.DRIVE_FILE_ID, fileId, now))
        }
    }

    suspend fun getString(key: String): String? = preferenceDao.getValue(key)

    private suspend fun save(key: String, value: String, notifySync: Boolean) {
        preferenceDao.upsert(UserPreferenceEntity(key, value, System.currentTimeMillis()))
        if (notifySync) onPreferenceChanged()
    }
}
