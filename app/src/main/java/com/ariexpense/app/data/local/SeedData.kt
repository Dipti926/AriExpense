package com.ariexpense.app.data.local

import com.ariexpense.app.data.model.AccountType
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.model.WealthBucketType
import com.ariexpense.app.util.DateUtils

/**
 * Pre-seeds realistic Indian personal finance accounts, categories, transactions,
 * budgets, and 6-month historical net worth snapshots on first launch.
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
    }

    suspend fun seedIfEmpty(db: AriExpenseDatabase) {
        val prefDao = db.preferenceDao()
        if (prefDao.getValue(PrefKeys.SEEDED) == "true") return

        val now = System.currentTimeMillis()
        val currentMonth = DateUtils.currentMonthKey()

        // 1. Accounts
        val accounts = listOf(
            AccountEntity(
                id = "acc_bank",
                name = "Bank",
                institution = "HDFC Savings ••4821",
                accountType = AccountType.SAVINGS.name,
                initialBalance = 128000.0,
                currentBalance = 142397.65,
                colorHex = 0xFF8EC18B,
                isDefault = true,
                updatedAt = now
            ),
            AccountEntity(
                id = "acc_upi_cash",
                name = "UPI / Cash",
                institution = "GPay • Wallet",
                accountType = AccountType.UPI_CASH.name,
                initialBalance = 12000.0,
                currentBalance = 14850.0,
                colorHex = 0xFFA7D8A4,
                isDefault = false,
                updatedAt = now
            ),
            AccountEntity(
                id = "acc_credit",
                name = "Credit Card",
                institution = "ICICI Amazon Pay",
                accountType = AccountType.CREDIT_CARD.name,
                initialBalance = 0.0,
                currentBalance = -12000.0,
                colorHex = 0xFFF26E84,
                isDefault = false,
                updatedAt = now
            ),
            AccountEntity(
                id = "acc_fd",
                name = "FD / RD",
                institution = "SBI Fixed Deposit",
                accountType = AccountType.FD_RD.name,
                initialBalance = 125000.0,
                currentBalance = 125000.0,
                colorHex = 0xFFF6D096,
                isDefault = false,
                updatedAt = now
            )
        )
        db.accountDao().upsertAll(accounts)

        // 2. Categories
        val categories = listOf(
            CategoryEntity("cat_food", "Food & Dining", "restaurant", 0xFFF6D096, false, 8000.0, 1, now),
            CategoryEntity("cat_groceries", "Groceries", "shopping_basket", 0xFF8EC18B, false, 7000.0, 2, now),
            CategoryEntity("cat_housing", "Housing & Bills", "home", 0xFF9AC5F4, false, 22000.0, 3, now),
            CategoryEntity("cat_transport", "Transport / Fuel", "directions_car", 0xFFC5A3FF, false, 5000.0, 4, now),
            CategoryEntity("cat_shopping", "Shopping", "shopping_bag", 0xFFF4A8D4, false, 6000.0, 5, now),
            CategoryEntity("cat_entertainment", "Entertainment", "movie", 0xFFFFB48A, false, 3000.0, 6, now),
            CategoryEntity("cat_health", "Health & Insurance", "medical_services", 0xFF7CD4C8, false, 4000.0, 7, now),
            CategoryEntity("cat_salary", "Salary & Income", "payments", 0xFFA7D8A4, true, 0.0, 8, now),
            CategoryEntity("cat_transfer", "Transfer", "swap_horiz", 0xFFB5BEB3, false, 0.0, 9, now)
        )
        db.categoryDao().upsertAll(categories)

        // 3. Budgets for current month (overall + category limits)
        val budgets = mutableListOf(
            BudgetEntity("bud_${currentMonth}_overall", currentMonth, null, 55000.0, now)
        )
        categories.filter { !it.isIncome && it.defaultBudget > 0 }.forEach { cat ->
            budgets.add(
                BudgetEntity(
                    id = "bud_${currentMonth}_${cat.id}",
                    monthKey = currentMonth,
                    categoryId = cat.id,
                    limitAmount = cat.defaultBudget,
                    updatedAt = now
                )
            )
        }
        db.budgetDao().upsertAll(budgets)

        // 4. Sample Transactions over the last 30 days (grouped naturally across Today, Yesterday, etc.)
        val transactions = listOf(
            TransactionEntity("tx_01", "Swiggy Lunch Bowl", 485.0, TransactionType.EXPENSE.name, "cat_food", "acc_bank", null, DateUtils.daysAgoMillis(0, 13, 15), "Office lunch", now),
            TransactionEntity("tx_02", "Metro & Auto", 160.0, TransactionType.EXPENSE.name, "cat_transport", "acc_upi_cash", null, DateUtils.daysAgoMillis(0, 9, 40), "Commute", now),
            TransactionEntity("tx_03", "Blinkit Groceries", 1240.0, TransactionType.EXPENSE.name, "cat_groceries", "acc_bank", null, DateUtils.daysAgoMillis(1, 19, 20), "Fruits & milk", now),
            TransactionEntity("tx_04", "Third Wave Coffee", 380.0, TransactionType.EXPENSE.name, "cat_food", "acc_upi_cash", null, DateUtils.daysAgoMillis(1, 16, 10), "Catch up", now),
            TransactionEntity("tx_05", "Apollo Pharmacy", 920.0, TransactionType.EXPENSE.name, "cat_health", "acc_bank", null, DateUtils.daysAgoMillis(2, 18, 5), "Vitamins & meds", now),
            TransactionEntity("tx_06", "BookMyShow IMAX", 780.0, TransactionType.EXPENSE.name, "cat_entertainment", "acc_credit", null, DateUtils.daysAgoMillis(3, 20, 30), "Weekend movie", now),
            TransactionEntity("tx_07", "IndianOil Petrol", 2200.0, TransactionType.EXPENSE.name, "cat_transport", "acc_bank", null, DateUtils.daysAgoMillis(4, 10, 45), "Full tank", now),
            TransactionEntity("tx_08", "House Rent", 16500.0, TransactionType.EXPENSE.name, "cat_housing", "acc_bank", null, DateUtils.daysAgoMillis(5, 8, 15), "December rent via UPI", now),
            TransactionEntity("tx_09", "JioFiber Broadband", 1178.82, TransactionType.EXPENSE.name, "cat_housing", "acc_bank", null, DateUtils.daysAgoMillis(6, 11, 20), "Monthly plan", now),
            TransactionEntity("tx_10", "BigBasket Monthly", 3650.0, TransactionType.EXPENSE.name, "cat_groceries", "acc_bank", null, DateUtils.daysAgoMillis(7, 17, 50), "Pantry restock", now),
            TransactionEntity("tx_11", "Myntra Winter Jacket", 3299.0, TransactionType.EXPENSE.name, "cat_shopping", "acc_credit", null, DateUtils.daysAgoMillis(8, 21, 15), "End of season sale", now),
            TransactionEntity("tx_12", "Electricity Bill (CESC)", 2460.0, TransactionType.EXPENSE.name, "cat_housing", "acc_bank", null, DateUtils.daysAgoMillis(10, 14, 10), "Auto-pay", now),
            TransactionEntity("tx_13", "Zomato Dinner", 1190.0, TransactionType.EXPENSE.name, "cat_food", "acc_bank", null, DateUtils.daysAgoMillis(11, 21, 5), "Family dinner", now),
            TransactionEntity("tx_14", "Self Transfer to UPI", 5000.0, TransactionType.TRANSFER.name, "cat_transfer", "acc_bank", "acc_upi_cash", DateUtils.daysAgoMillis(12, 9, 0), "Monthly wallet top-up", now),
            TransactionEntity("tx_15", "Monthly Salary", 92500.0, TransactionType.INCOME.name, "cat_salary", "acc_bank", null, DateUtils.daysAgoMillis(15, 10, 0), "December payroll credit", now),
            TransactionEntity("tx_16", "Health Insurance EMI", 1850.0, TransactionType.EXPENSE.name, "cat_health", "acc_bank", null, DateUtils.daysAgoMillis(17, 12, 0), "Star Health policy", now),
            TransactionEntity("tx_17", "Spotify & YouTube", 368.0, TransactionType.EXPENSE.name, "cat_entertainment", "acc_credit", null, DateUtils.daysAgoMillis(19, 15, 45), "Subscriptions", now),
            TransactionEntity("tx_18", "DMart Run", 1890.0, TransactionType.EXPENSE.name, "cat_groceries", "acc_bank", null, DateUtils.daysAgoMillis(21, 18, 25), "Household supplies", now),
            TransactionEntity("tx_19", "Amazon Electronics", 1740.0, TransactionType.EXPENSE.name, "cat_shopping", "acc_credit", null, DateUtils.daysAgoMillis(23, 13, 30), "USB-C hub", now),
            TransactionEntity("tx_20", "Freelance UI Project", 18000.0, TransactionType.INCOME.name, "cat_salary", "acc_bank", null, DateUtils.daysAgoMillis(26, 16, 40), "Design consultation", now),
            TransactionEntity("tx_21", "Uber Airport Ride", 940.0, TransactionType.EXPENSE.name, "cat_transport", "acc_upi_cash", null, DateUtils.daysAgoMillis(28, 7, 20), "Cab fare", now)
        )
        db.transactionDao().upsertAll(transactions)

        // 5. Wealth Asset & Liability Items
        val wealthItems = listOf(
            WealthItemEntity("w_savings", "Savings & Cash", "HDFC, UPI & Wallet", WealthBucketType.ASSET.name, "savings", 0xFF8EC18B, 1, now),
            WealthItemEntity("w_fdrd", "FD / RD", "SBI & Post Office", WealthBucketType.ASSET.name, "account_balance", 0xFFF6D096, 2, now),
            WealthItemEntity("w_stocks", "Stocks", "Zerodha Equity", WealthBucketType.ASSET.name, "trending_up", 0xFF9AC5F4, 3, now),
            WealthItemEntity("w_mf", "Equity Mutual Funds", "Nifty 50 & Flexi Cap", WealthBucketType.ASSET.name, "pie_chart", 0xFFA7D8A4, 4, now),
            WealthItemEntity("w_ppf", "PPF / EPF / NPS", "Long-term Retirement", WealthBucketType.ASSET.name, "shield", 0xFFC5A3FF, 5, now),
            WealthItemEntity("w_gold", "Gold / Real Estate", "SGB & Digital Gold", WealthBucketType.ASSET.name, "workspace_premium", 0xFFFFE2B3, 6, now),
            WealthItemEntity("w_cc", "Credit Card Bill", "ICICI Amazon Pay", WealthBucketType.LIABILITY.name, "credit_card", 0xFFF26E84, 7, now),
            WealthItemEntity("w_emi", "Personal EMI", "No-cost electronics", WealthBucketType.LIABILITY.name, "receipt_long", 0xFFFF98A8, 8, now)
        )
        db.wealthDao().upsertItems(wealthItems)

        // 6. 6-month historical snapshots ending on current month (Net Worth = ₹5,04,710, MoM = +₹19.5K / +4.0%)
        val monthlyValues: List<Pair<Int, Map<String, Double>>> = listOf(
            -5 to mapOf(
                "w_savings" to 118000.0, "w_fdrd" to 115000.0, "w_stocks" to 58000.0,
                "w_mf" to 72000.0, "w_ppf" to 36000.0, "w_gold" to 21000.0,
                "w_cc" to 14500.0, "w_emi" to 12000.0
            ),
            -4 to mapOf(
                "w_savings" to 125500.0, "w_fdrd" to 117000.0, "w_stocks" to 62000.0,
                "w_mf" to 77000.0, "w_ppf" to 37300.0, "w_gold" to 22000.0,
                "w_cc" to 13500.0, "w_emi" to 11200.0
            ),
            -3 to mapOf(
                "w_savings" to 132000.0, "w_fdrd" to 119000.0, "w_stocks" to 66500.0,
                "w_mf" to 81500.0, "w_ppf" to 38600.0, "w_gold" to 22800.0,
                "w_cc" to 15000.0, "w_emi" to 10400.0
            ),
            -2 to mapOf(
                "w_savings" to 139000.0, "w_fdrd" to 121000.0, "w_stocks" to 71000.0,
                "w_mf" to 86000.0, "w_ppf" to 39900.0, "w_gold" to 23500.0,
                "w_cc" to 12800.0, "w_emi" to 9600.0
            ),
            -1 to mapOf(
                "w_savings" to 149500.0, "w_fdrd" to 123500.0, "w_stocks" to 75210.0,
                "w_mf" to 91500.0, "w_ppf" to 41200.0, "w_gold" to 24300.0,
                "w_cc" to 11200.0, "w_emi" to 8800.0
            ),
            0 to mapOf(
                "w_savings" to 157248.0, "w_fdrd" to 125000.0, "w_stocks" to 78462.0,
                "w_mf" to 96500.0, "w_ppf" to 42500.0, "w_gold" to 25000.0,
                "w_cc" to 12000.0, "w_emi" to 8000.0
            )
        )

        val snapshots = mutableListOf<WealthSnapshotEntity>()
        monthlyValues.forEach { (offset, map) ->
            val mk = DateUtils.shiftMonthKey(currentMonth, offset.toLong())
            map.forEach { (itemId, value) ->
                snapshots.add(
                    WealthSnapshotEntity(
                        id = "ws_${mk}_${itemId}",
                        monthKey = mk,
                        wealthItemId = itemId,
                        value = value,
                        updatedAt = now
                    )
                )
            }
        }
        db.wealthDao().upsertSnapshots(snapshots)

        // 7. Default Preferences
        prefDao.upsertAll(
            listOf(
                UserPreferenceEntity(PrefKeys.DISPLAY_NAME, "Aritra Nandy", now),
                UserPreferenceEntity(PrefKeys.THEME_STYLE, "SAGE_GREEN", now),
                UserPreferenceEntity(PrefKeys.AUTO_SYNC, "true", now),
                UserPreferenceEntity(PrefKeys.SEEDED, "true", now)
            )
        )
    }
}
