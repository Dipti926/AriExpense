package com.ariexpense.app.data.repository

import com.ariexpense.app.data.local.WealthDao
import com.ariexpense.app.data.local.WealthItemEntity
import com.ariexpense.app.data.local.WealthSnapshotEntity
import com.ariexpense.app.data.model.WealthBucketType
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class WealthRepository(
    private val wealthDao: WealthDao,
    private val onLocalDataChanged: () -> Unit
) {
    val wealthItems: Flow<List<WealthItemEntity>> = wealthDao.observeActiveItems()
    val wealthSnapshots: Flow<List<WealthSnapshotEntity>> = wealthDao.observeActiveSnapshots()

    suspend fun updateValuation(monthKey: String, wealthItemId: String, newValue: Double) {
        val now = System.currentTimeMillis()
        val existing = wealthDao.getSnapshot(monthKey, wealthItemId)
        val snapshot = WealthSnapshotEntity(
            id = existing?.id ?: "ws_${monthKey}_${wealthItemId}",
            monthKey = monthKey,
            wealthItemId = wealthItemId,
            value = newValue.coerceAtLeast(0.0),
            updatedAt = now,
            isDeleted = false
        )
        wealthDao.upsertSnapshot(snapshot)
        onLocalDataChanged()
    }

    suspend fun addWealthItem(
        name: String,
        subtitle: String,
        bucketType: WealthBucketType,
        iconKey: String,
        colorHex: Long,
        initialMonthKey: String,
        initialValue: Double
    ) {
        val now = System.currentTimeMillis()
        val id = "w_${UUID.randomUUID().toString().take(8)}"
        val item = WealthItemEntity(
            id = id,
            name = name.trim(),
            subtitle = subtitle.trim().ifEmpty {
                if (bucketType == WealthBucketType.ASSET) "Custom Asset" else "Custom Liability"
            },
            bucketType = bucketType.name,
            iconKey = iconKey,
            colorHex = colorHex,
            sortOrder = 99,
            updatedAt = now,
            isDeleted = false
        )
        wealthDao.upsertItem(item)
        if (initialValue > 0.0) {
            wealthDao.upsertSnapshot(
                WealthSnapshotEntity(
                    id = "ws_${initialMonthKey}_${id}",
                    monthKey = initialMonthKey,
                    wealthItemId = id,
                    value = initialValue,
                    updatedAt = now,
                    isDeleted = false
                )
            )
        }
        onLocalDataChanged()
    }
}
