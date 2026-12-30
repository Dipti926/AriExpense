package com.ariexpense.app.data.sync

import com.ariexpense.app.data.local.AccountEntity
import com.ariexpense.app.data.local.BudgetEntity
import com.ariexpense.app.data.local.CategoryEntity
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.ChartPoint
import com.ariexpense.app.data.model.CloudSyncSnapshot
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.settings.AppSettings
import com.ariexpense.app.util.DateUtils
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Serializable
data class MonthlyNetWorthExportPoint(
    val label: String,
    val netWorth: Double
)

@Serializable
data class ExternalToolsExportPayload(
    val format: String = "AriExpense External Export v1",
    val exportedAt: Long,
    val primaryCurrency: String,
    val summary: ExternalExportSummary,
    val monthlyNetWorth: List<MonthlyNetWorthExportPoint>,
    val settings: AppSettings,
    val snapshot: CloudSyncSnapshot
)

@Serializable
data class ExternalExportSummary(
    val accountCount: Int,
    val categoryCount: Int,
    val transactionCount: Int,
    val budgetCount: Int,
    val wealthItemCount: Int,
    val wealthSnapshotCount: Int,
    val scheduledTransactionCount: Int,
    val pinnedTransactionCount: Int,
    val subscriptionCount: Int = 0,
    val goalCount: Int = 0,
    val loanCount: Int = 0
)

/**
 * Pure Kotlin exporters for CSV spreadsheets, CSV templates, Google Sheets helpers,
 * Cashew-compatible SQL dumps, and rich external analytics JSON exports.
 */
object ExternalDataExporters {
    private val prettyJson = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    private val sqlDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH)

    fun csvTemplateContent(): String = buildString {
        appendLine("Date,Title,Amount,Type,Category,Account,Notes")
        appendLine("2026-12-29,Swiggy Lunch,420.00,EXPENSE,Food & Dining,HDFC Savings,Office meal")
        appendLine("2026-12-01,Monthly Salary,85000.00,INCOME,Salary & Income,HDFC Savings,December payroll")
        appendLine("2026-12-15,SIP Mutual Fund,10000.00,SAVINGS,Savings,HDFC Savings,Nifty 50 index SIP")
    }

    fun googleSheetHeaderTsv(): String =
        "Date\tTitle\tAmount\tType\tCategory\tAccount\tNotes"

    fun googleSheetGuideText(): String = buildString {
        appendLine("AriExpense Google Sheet Template Columns (Row 1):")
        appendLine("Date | Title | Amount | Type | Category | Account | Notes")
        appendLine()
        appendLine("Accepted Type values: EXPENSE, INCOME, TRANSFER, SAVINGS")
        appendLine("Accepted Date format: YYYY-MM-DD (e.g. 2026-12-29)")
        appendLine("Share setting for direct URL import: Anyone with the link (Viewer)")
    }

    /**
     * Converts a standard Google Sheets edit/view URL into a direct CSV export URL.
     */
    fun convertGoogleSheetUrlToCsvExportUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        val idMatch = Regex("""docs\.google\.com/spreadsheets/d/([a-zA-Z0-9\-_]+)""").find(trimmed)
            ?: return null
        val sheetId = idMatch.groupValues[1]
        val gidMatch = Regex("""[?&#]gid=([0-9]+)""").find(trimmed)
        val gidParam = gidMatch?.let { "&gid=${it.groupValues[1]}" }.orEmpty()
        return "https://docs.google.com/spreadsheets/d/$sheetId/export?format=csv$gidParam"
    }

    fun exportTransactionsCsv(
        transactions: List<TransactionEntity>,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        startMillis: Long? = null,
        endMillis: Long? = null
    ): String {
        val accountMap = accounts.associateBy { it.id }
        val categoryMap = categories.associateBy { it.id }
        val filtered = transactions
            .filterNot { it.isDeleted }
            .filter { tx ->
                (startMillis == null || tx.timestamp >= startMillis) &&
                    (endMillis == null || tx.timestamp <= endMillis)
            }
            .sortedByDescending { it.timestamp }

        return buildString {
            appendLine("Date,Title,Amount,Type,Category,Account,Notes")
            filtered.forEach { tx ->
                val date = DateUtils.toLocalDate(tx.timestamp).toString()
                val title = escapeCsv(tx.title)
                val cat = escapeCsv(categoryMap[tx.categoryId]?.name ?: "Uncategorized")
                val acc = escapeCsv(accountMap[tx.accountId]?.name ?: "Account")
                val notes = escapeCsv(tx.notes)
                val amtStr = String.format(Locale.US, "%.2f", tx.amount)
                appendLine("$date,$title,$amtStr,${tx.type},$cat,$acc,$notes")
            }
        }
    }

    /**
     * Generates a clean, Cashew-compatible plain-text SQL backup script that can also
     * round-trip cleanly back into AriExpense via ExternalDataParsers.parseSqlDumpToSnapshot().
     */
    fun exportCashewSqlDump(
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val activeAccounts = accounts.filterNot { it.isDeleted }
        val activeCategories = categories.filterNot { it.isDeleted }
        val activeTxs = transactions.filterNot { it.isDeleted }.sortedBy { it.timestamp }
        val activeBudgets = budgets.filterNot { it.isDeleted }

        return buildString {
            appendLine("-- AriExpense Cashew-Compatible SQL Backup")
            appendLine("-- Generated at: ${Instant.now()}")
            appendLine("CREATE TABLE IF NOT EXISTS wallets (wallet_pk TEXT PRIMARY KEY, name TEXT, colour TEXT);")
            appendLine("CREATE TABLE IF NOT EXISTS categories (category_pk TEXT PRIMARY KEY, name TEXT, income INTEGER, colour TEXT);")
            appendLine("CREATE TABLE IF NOT EXISTS transactions (transaction_pk TEXT PRIMARY KEY, name TEXT, amount REAL, note TEXT, date_created TEXT, income INTEGER, type TEXT, wallet_fk TEXT, category_fk TEXT);")
            appendLine("CREATE TABLE IF NOT EXISTS budgets (budget_pk TEXT PRIMARY KEY, amount REAL, category_fks TEXT);")
            appendLine()

            if (activeAccounts.isNotEmpty()) {
                activeAccounts.forEach { acc ->
                    appendLine(
                        "INSERT INTO wallets (wallet_pk, name, colour) VALUES (${sqlStr(acc.id)}, ${sqlStr(acc.name)}, ${sqlStr(hexColor(acc.colorHex))});"
                    )
                }
                appendLine()
            }

            if (activeCategories.isNotEmpty()) {
                activeCategories.forEach { cat ->
                    appendLine(
                        "INSERT INTO categories (category_pk, name, income, colour) VALUES (${sqlStr(cat.id)}, ${sqlStr(cat.name)}, ${if (cat.isIncome) 1 else 0}, ${sqlStr(hexColor(cat.colorHex))});"
                    )
                }
                appendLine()
            }

            if (activeTxs.isNotEmpty()) {
                activeTxs.forEach { tx ->
                    val signedAmt = if (tx.type == TransactionType.INCOME.name) tx.amount else -tx.amount
                    val isIncome = if (tx.type == TransactionType.INCOME.name) 1 else 0
                    val dateStr = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDateTime().format(sqlDateFormatter)
                    appendLine(
                        "INSERT INTO transactions (transaction_pk, name, amount, note, date_created, income, type, wallet_fk, category_fk) VALUES " +
                            "(${sqlStr(tx.id)}, ${sqlStr(tx.title)}, ${String.format(Locale.US, "%.2f", signedAmt)}, ${sqlStr(tx.notes)}, ${sqlStr(dateStr)}, $isIncome, ${sqlStr(tx.type)}, ${sqlStr(tx.accountId)}, ${sqlStr(tx.categoryId)});"
                    )
                }
                appendLine()
            }

            if (activeBudgets.isNotEmpty()) {
                activeBudgets.forEach { bud ->
                    val catFkSql = bud.categoryId?.let(::sqlStr) ?: "NULL"
                    appendLine(
                        "INSERT INTO budgets (budget_pk, amount, category_fks) VALUES (${sqlStr(bud.id)}, ${String.format(Locale.US, "%.2f", bud.limitAmount)}, $catFkSql);"
                    )
                }
            }
        }
    }

    fun exportExternalToolsJson(
        snapshot: CloudSyncSnapshot,
        settings: AppSettings,
        monthlyNetWorth: List<ChartPoint>
    ): String {
        val payload = ExternalToolsExportPayload(
            exportedAt = System.currentTimeMillis(),
            primaryCurrency = settings.primaryCurrencyCode,
            summary = ExternalExportSummary(
                accountCount = snapshot.accounts.count { !it.isDeleted },
                categoryCount = snapshot.categories.count { !it.isDeleted },
                transactionCount = snapshot.transactions.count { !it.isDeleted },
                budgetCount = snapshot.budgets.count { !it.isDeleted },
                wealthItemCount = snapshot.wealthItems.count { !it.isDeleted },
                wealthSnapshotCount = snapshot.wealthSnapshots.count { !it.isDeleted },
                scheduledTransactionCount = snapshot.scheduledTransactions.count { !it.isDeleted },
                pinnedTransactionCount = snapshot.pinnedTransactions.count { !it.isDeleted },
                subscriptionCount = snapshot.subscriptions.count { !it.isDeleted },
                goalCount = snapshot.goals.count { !it.isDeleted },
                loanCount = snapshot.loans.count { !it.isDeleted }
            ),
            monthlyNetWorth = monthlyNetWorth.map { MonthlyNetWorthExportPoint(it.label, it.value) },
            settings = settings,
            snapshot = snapshot
        )
        return prettyJson.encodeToString(payload)
    }

    private fun escapeCsv(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun sqlStr(raw: String): String {
        return "'${raw.replace("'", "''")}'"
    }

    private fun hexColor(colorHex: Long): String {
        return String.format(Locale.US, "#%06X", colorHex and 0xFFFFFFL)
    }
}
