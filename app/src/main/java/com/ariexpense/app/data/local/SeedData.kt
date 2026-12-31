package com.ariexpense.app.data.local

import com.ariexpense.app.data.model.WealthBucketType

/**
 * Keeps AriExpense completely blank on first launch — no prefilled accounts,
 * transactions, balances, budgets, wealth valuations, or user name.
 * Only initializes structural empty category labels (with 0.0 budget) so users
 * can log their first expense immediately after adding an account or importing data.
 */
object SeedData {
    object PrefKeys {
        const val DISPLAY_NAME = "display_name"
        const val THEME_STYLE = "theme_style"
        const val AUTO_SYNC = "auto_sync_enabled"
        const val LAST_SYNC_AT = "last_sync_at"
        const val GOOGLE_EMAIL = "google_account_email"
        const val GOOGLE_NAME = "google_account_name"
        const val DRIVE_FILE_ID = "drive_sync_file_id"
        const val DRIVE_FOLDER_ID = "drive_sync_folder_id"
        const val SEEDED = "initial_seed_done"
        const val SORT_FIELD = "budget_sort_field"
        const val SORT_ASCENDING = "budget_sort_ascending"
        const val LIMIT_TOTAL_TYPE = "spending_limit_total_type"
        const val SPENDING_LIMIT_MODE = "spending_limit_mode"
    }

    suspend fun seedIfEmpty(db: AriExpenseDatabase) {
        val prefDao = db.preferenceDao()
        if (prefDao.getValue(PrefKeys.SEEDED) == "true") return

        val now = System.currentTimeMillis()

        // Structural category definitions ONLY (zero monetary values / zero budgets)
        val categories = listOf(
            CategoryEntity("cat_food", "Food & Dining", "restaurant", 0xFFF6D096, false, 0.0, 1, now),
            CategoryEntity("cat_groceries", "Groceries", "shopping_basket", 0xFF8EC18B, false, 0.0, 2, now),
            CategoryEntity("cat_housing", "Housing & Bills", "home", 0xFF9AC5F4, false, 0.0, 3, now),
            CategoryEntity("cat_transport", "Transport / Fuel", "directions_car", 0xFFC5A3FF, false, 0.0, 4, now),
            CategoryEntity("cat_shopping", "Shopping", "shopping_bag", 0xFFF4A8D4, false, 0.0, 5, now),
            CategoryEntity("cat_entertainment", "Entertainment", "movie", 0xFFFFB48A, false, 0.0, 6, now),
            CategoryEntity("cat_health", "Health & Insurance", "medical_services", 0xFF7CD4C8, false, 0.0, 7, now),
            CategoryEntity("cat_salary", "Salary & Income", "payments", 0xFFA7D8A4, true, 0.0, 8, now),
            CategoryEntity("cat_transfer", "Transfer", "swap_horiz", 0xFFB5BEB3, false, 0.0, 9, now)
        )
        db.categoryDao().upsertAll(categories)

        // Blank default preferences — no prefilled display name
        prefDao.upsertAll(
            listOf(
                UserPreferenceEntity(PrefKeys.DISPLAY_NAME, "", now),
                UserPreferenceEntity(PrefKeys.THEME_STYLE, "SAGE_GREEN", now),
                UserPreferenceEntity(PrefKeys.AUTO_SYNC, "true", now),
                UserPreferenceEntity(PrefKeys.SEEDED, "true", now)
            )
        )
    }

    /**
     * Non-destructive startup cleanup that merges duplicate category rows sharing
     * the same normalized name (e.g. duplicate "Transit" rows imported from Cashew).
     */
    suspend fun deduplicateExistingCategories(db: AriExpenseDatabase) {
        val allCats = db.categoryDao().getAllIncludingDeleted().filterNot { it.isDeleted }
        if (allCats.size <= 1) return

        val groups = allCats.groupBy { com.ariexpense.app.data.model.normalizeCategoryName(it.name) }
        val remap = mutableMapOf<String, String>()
        val catsToUpdate = mutableListOf<CategoryEntity>()
        val now = System.currentTimeMillis()

        groups.values.filter { it.size > 1 }.forEach { dupes ->
            val sorted = dupes.sortedWith(
                compareBy<CategoryEntity> { if (it.id.startsWith("cat_sql_") || it.id.startsWith("cat_imp_")) 1 else 0 }
                    .thenBy { it.sortOrder }
                    .thenBy { it.id }
            )
            val canonical = sorted.first()
            sorted.drop(1).forEach { dup ->
                remap[dup.id] = canonical.id
                catsToUpdate.add(dup.copy(isDeleted = true, updatedAt = now))
            }
        }
        if (remap.isEmpty()) return

        val allTxs = db.transactionDao().getAllIncludingDeleted()
        val txsToUpdate = allTxs.mapNotNull { tx ->
            val targetId = remap[tx.categoryId] ?: return@mapNotNull null
            tx.copy(categoryId = targetId, updatedAt = now)
        }
        if (txsToUpdate.isNotEmpty()) db.transactionDao().upsertAll(txsToUpdate)

        val allBudgets = db.budgetDao().getAllIncludingDeleted()
        val budgetsToUpdate = allBudgets.mapNotNull { bud ->
            val cid = bud.categoryId ?: return@mapNotNull null
            val targetId = remap[cid] ?: return@mapNotNull null
            bud.copy(categoryId = targetId, updatedAt = now)
        }
        if (budgetsToUpdate.isNotEmpty()) db.budgetDao().upsertAll(budgetsToUpdate)

        db.categoryDao().upsertAll(catsToUpdate)
    }

    /**
     * Standard Indian wealth bucket suggestions shown ONLY when the user taps
     * "+ Add Asset / Liability" in the Wealth tab. Never auto-inserted.
     */
    data class WealthSuggestion(
        val name: String,
        val subtitle: String,
        val bucketType: WealthBucketType,
        val iconKey: String,
        val colorHex: Long
    )

    val wealthSuggestions = listOf(
        WealthSuggestion("Savings & Cash", "Bank, UPI & Wallet", WealthBucketType.ASSET, "savings", 0xFF8EC18B),
        WealthSuggestion("FD / RD", "Fixed & Recurring Deposits", WealthBucketType.ASSET, "account_balance", 0xFFF6D096),
        WealthSuggestion("Stocks", "Direct Equity Holdings", WealthBucketType.ASSET, "trending_up", 0xFF9AC5F4),
        WealthSuggestion("Equity Mutual Funds", "SIP & Index Funds", WealthBucketType.ASSET, "pie_chart", 0xFFA7D8A4),
        WealthSuggestion("PPF / EPF / NPS", "Long-term Retirement", WealthBucketType.ASSET, "shield", 0xFFC5A3FF),
        WealthSuggestion("Gold / Real Estate", "SGB, Gold & Property", WealthBucketType.ASSET, "workspace_premium", 0xFFFFE2B3),
        WealthSuggestion("Credit Card Bill", "Outstanding dues", WealthBucketType.LIABILITY, "credit_card", 0xFFF26E84),
        WealthSuggestion("Loan / EMI", "Personal, Home or Auto Loan", WealthBucketType.LIABILITY, "receipt_long", 0xFFFF98A8)
    )
}
