package com.ariexpense.app.data.sync

import com.ariexpense.app.data.model.AccountType
import com.ariexpense.app.data.model.CloudSyncSnapshot
import com.ariexpense.app.data.model.SyncAccountDto
import com.ariexpense.app.data.model.SyncBudgetDto
import com.ariexpense.app.data.model.SyncCategoryDto
import com.ariexpense.app.data.model.SyncTransactionDto
import com.ariexpense.app.data.model.SyncWealthItemDto
import com.ariexpense.app.data.model.SyncWealthSnapshotDto
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.model.WealthBucketType
import com.ariexpense.app.data.model.isNonExpenseCategory
import com.ariexpense.app.data.model.normalizeCategoryName
import com.ariexpense.app.util.DateUtils
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.temporal.ChronoField
import java.util.Locale
import kotlin.math.abs

data class ImportSummary(
    val sourceFormat: String,
    val transactionsImported: Int = 0,
    val accountsImported: Int = 0,
    val categoriesImported: Int = 0,
    val budgetsImported: Int = 0,
    val wealthItemsImported: Int = 0,
    val wealthSnapshotsImported: Int = 0,
    val duplicatesSkipped: Int = 0,
    val invalidRowsSkipped: Int = 0
) {
    fun toUserMessage(): String = buildString {
        append("Imported from $sourceFormat: ")
        val parts = mutableListOf<String>()
        if (transactionsImported > 0) parts.add("$transactionsImported transactions")
        if (accountsImported > 0) parts.add("$accountsImported accounts")
        if (categoriesImported > 0) parts.add("$categoriesImported categories")
        if (budgetsImported > 0) parts.add("$budgetsImported budgets")
        if (wealthItemsImported > 0) parts.add("$wealthItemsImported wealth items")
        if (wealthSnapshotsImported > 0) parts.add("$wealthSnapshotsImported snapshots")
        if (duplicatesSkipped > 0) parts.add("$duplicatesSkipped duplicates skipped")
        if (invalidRowsSkipped > 0) parts.add("$invalidRowsSkipped invalid skipped")
        append(if (parts.isEmpty()) "no records found" else parts.joinToString(", "))
    }
}

/**
 * Pure Kotlin parsers for importing CSV exports and plain-text SQL dumps
 * from budgeting apps like Cashew, as well as AriExpense's own CSV format.
 */
object ExternalDataParsers {

    private val zone: ZoneId = ZoneId.systemDefault()
    private val defaultPalette = listOf(
        0xFF8EC18B, 0xFFF6D096, 0xFF9AC5F4, 0xFFC5A3FF,
        0xFFF4A8D4, 0xFFFFB48A, 0xFF7CD4C8, 0xFFA7D8A4
    )

    fun parseCsvToSnapshot(
        csvContent: String,
        now: Long = System.currentTimeMillis()
    ): Pair<CloudSyncSnapshot, ImportSummary> {
        val cleaned = csvContent.removePrefix("\uFEFF")
        val rows = parseRfc4180Csv(cleaned)
        require(rows.size >= 2) { "CSV file is empty or missing data rows." }

        val headers = rows.first().map { it.trim().lowercase(Locale.ENGLISH) }
        fun colIndex(vararg names: String): Int {
            return headers.indexOfFirst { h -> names.any { it == h } }
        }

        val amountIdx = colIndex("amount", "amount_inr", "value", "cost", "sum")
        val titleIdx = colIndex("title", "name", "description", "merchant", "payee", "memo")
        val noteIdx = colIndex("note", "notes", "comment", "comments", "details")
        val dateIdx = colIndex("date", "date_created", "timestamp", "time", "transaction date")
        val accountIdx = colIndex("account", "wallet", "account name", "wallet name", "payment method")
        val categoryIdx = colIndex("category name", "category", "cat", "group")
        val subcategoryIdx = colIndex("subcategory name", "subcategory", "sub category")
        val incomeIdx = colIndex("income", "is_income", "isincome")
        val typeIdx = colIndex("type", "transaction type", "tx_type")
        val colorIdx = colIndex("color", "colour")

        require(amountIdx >= 0) { "CSV is missing an 'amount' column." }

        val accountsByName = linkedMapOf<String, SyncAccountDto>()
        val categoriesByName = linkedMapOf<String, SyncCategoryDto>()
        val accountBalances = mutableMapOf<String, Double>()
        val transactions = mutableListOf<SyncTransactionDto>()
        var invalidRows = 0

        for (i in 1 until rows.size) {
            val row = rows[i]
            if (row.all { it.isBlank() }) continue

            val rawAmountStr = row.getOrNull(amountIdx)?.trim().orEmpty()
                .replace(",", "")
                .replace("₹", "")
                .replace("$", "")
                .replace("€", "")
                .replace("£", "")
                .trim()
            val rawAmount = rawAmountStr.toDoubleOrNull()
            if (rawAmount == null) {
                invalidRows++
                continue
            }
            val absAmount = abs(rawAmount)
            if (absAmount <= 0.0) {
                invalidRows++
                continue
            }

            val rawType = typeIdx.takeIf { it >= 0 }?.let { row.getOrNull(it)?.trim()?.lowercase(Locale.ENGLISH) }.orEmpty()
            val rawIncome = incomeIdx.takeIf { it >= 0 }?.let { row.getOrNull(it)?.trim()?.lowercase(Locale.ENGLISH) }.orEmpty()

            val catNameRaw = categoryIdx.takeIf { it >= 0 }?.let { row.getOrNull(it)?.trim() }.orEmpty()
            val subCatRaw = subcategoryIdx.takeIf { it >= 0 }?.let { row.getOrNull(it)?.trim() }.orEmpty()

            val baseTxType = when {
                rawType.contains("saving") || catNameRaw.trim().equals("savings", true) || catNameRaw.trim().equals("saving", true) -> TransactionType.SAVINGS
                rawType == "transfer" || rawType.contains("transfer") || rawType.contains("balance correction") -> TransactionType.TRANSFER
                rawIncome in setOf("true", "1", "yes", "income") -> TransactionType.INCOME
                rawType == "income" || rawType == "credit" || rawType == "deposit" -> TransactionType.INCOME
                rawIncome in setOf("false", "0", "no") -> TransactionType.EXPENSE
                rawType == "expense" || rawType == "debit" || rawType == "withdrawal" -> TransactionType.EXPENSE
                rawAmount > 0 && rawType.isEmpty() && rawIncome.isEmpty() -> TransactionType.INCOME
                else -> TransactionType.EXPENSE
            }
            val txType = if (baseTxType == TransactionType.EXPENSE && isNonExpenseCategory(catNameRaw)) {
                val lowerCat = normalizeCategoryName(catNameRaw)
                when {
                    lowerCat.contains("saving") -> TransactionType.SAVINGS
                    lowerCat.contains("transfer") || lowerCat.contains("balance correction") -> TransactionType.TRANSFER
                    lowerCat.contains("income") || lowerCat.contains("salary") -> TransactionType.INCOME
                    else -> TransactionType.EXPENSE
                }
            } else {
                baseTxType
            }

            val accountName = accountIdx.takeIf { it >= 0 }
                ?.let { row.getOrNull(it)?.trim() }
                ?.takeIf { it.isNotBlank() }
                ?: "Imported Account"

            val account = accountsByName.getOrPut(normalizeCategoryName(accountName)) {
                val id = slugId("acc_imp", accountName)
                SyncAccountDto(
                    id = id,
                    name = accountName,
                    institution = "Imported from CSV",
                    accountType = guessAccountType(accountName),
                    initialBalance = 0.0,
                    currentBalance = 0.0,
                    colorHex = colorForIndex(accountsByName.size),
                    isDefault = accountsByName.isEmpty(),
                    updatedAt = now
                )
            }

            val categoryName = when {
                catNameRaw.isNotBlank() -> catNameRaw.replace(Regex("\\s+"), " ").trim()
                txType == TransactionType.INCOME -> "Salary & Income"
                txType == TransactionType.TRANSFER -> "Transfer"
                txType == TransactionType.SAVINGS -> "Savings"
                else -> "Uncategorized"
            }

            val categoryColor = colorIdx.takeIf { it >= 0 }
                ?.let { parseColorHex(row.getOrNull(it)) }
                ?: colorForIndex(categoriesByName.size)

            val normCatKey = normalizeCategoryName(categoryName)
            val category = categoriesByName.getOrPut(normCatKey) {
                val id = matchStandardCategoryId(categoryName, txType) ?: slugId("cat_imp", categoryName)
                SyncCategoryDto(
                    id = id,
                    name = categoryName,
                    iconKey = guessCategoryIcon(categoryName, txType),
                    colorHex = categoryColor,
                    isIncome = txType == TransactionType.INCOME,
                    defaultBudget = 0.0,
                    sortOrder = 20 + categoriesByName.size,
                    updatedAt = now
                )
            }

            val rawTitle = titleIdx.takeIf { it >= 0 }?.let { row.getOrNull(it)?.trim() }.orEmpty()
            val rawNote = noteIdx.takeIf { it >= 0 }?.let { row.getOrNull(it)?.trim() }.orEmpty()
            val combinedNote = listOf(subCatRaw, rawNote).filter { it.isNotBlank() }.joinToString(" • ")
            val title = rawTitle.ifBlank { if (subCatRaw.isNotBlank()) subCatRaw else categoryName }

            val rawDate = dateIdx.takeIf { it >= 0 }?.let { row.getOrNull(it)?.trim() }.orEmpty()
            // Preserve original transaction date; never stamp unparsed historical rows with `now`.
            val timestamp = parseFlexibleDate(rawDate)
            if (timestamp == null) {
                invalidRows++
                continue
            }

            val txId = "tx_csv_${stableHash("$timestamp|$title|$absAmount|$accountName|$i")}"
            transactions.add(
                SyncTransactionDto(
                    id = txId,
                    title = title,
                    amount = absAmount,
                    type = txType.name,
                    categoryId = category.id,
                    accountId = account.id,
                    toAccountId = null,
                    timestamp = timestamp,
                    notes = combinedNote,
                    updatedAt = now
                )
            )

            val delta = when (txType) {
                TransactionType.INCOME -> absAmount
                TransactionType.EXPENSE -> -absAmount
                TransactionType.TRANSFER -> -absAmount
                TransactionType.SAVINGS -> -absAmount
            }
            accountBalances[account.id] = (accountBalances[account.id] ?: 0.0) + delta
        }

        val finalAccounts = accountsByName.values.map { acc ->
            acc.copy(currentBalance = accountBalances[acc.id] ?: 0.0)
        }

        val isCashew = headers.contains("category name") || headers.contains("subcategory name") || headers.contains("income")
        val formatLabel = if (isCashew) "Cashew CSV" else "CSV"

        val snapshot = CloudSyncSnapshot(
            schemaVersion = 2,
            appName = "AriExpense",
            exportedAt = now,
            accounts = finalAccounts,
            categories = categoriesByName.values.toList(),
            transactions = transactions
        )
        return snapshot to ImportSummary(
            sourceFormat = formatLabel,
            transactionsImported = transactions.size,
            accountsImported = finalAccounts.size,
            categoriesImported = categoriesByName.size,
            budgetsImported = 0,
            invalidRowsSkipped = invalidRows
        )
    }

    /**
     * Parses plain-text SQL dumps containing `INSERT INTO ... VALUES (...);` statements,
     * supporting Cashew table schemas (`wallets`, `categories`, `transactions`, `budgets`).
     */
    fun parseSqlDumpToSnapshot(
        sqlText: String,
        now: Long = System.currentTimeMillis()
    ): Pair<CloudSyncSnapshot, ImportSummary> {
        val inserts = parseInsertStatements(sqlText)
        require(inserts.isNotEmpty()) {
            "No SQL INSERT statements found. Ensure the .sql file is a valid SQLite backup or SQL dump."
        }

        val walletRows = inserts.filter { it.table in setOf("wallets", "accounts", "wallet", "account") }
        val categoryRows = inserts.filter { it.table in setOf("categories", "category") }
        val txRows = inserts.filter { it.table in setOf("transactions", "transaction", "expenses", "records") }
        val budgetRows = inserts.filter { it.table in setOf("budgets", "budget") }

        return mapRawTablesToSnapshot(
            walletRows = walletRows.map { it.values },
            categoryRows = categoryRows.map { it.values },
            txRows = txRows.map { it.values },
            budgetRows = budgetRows.map { it.values },
            sourceFormat = "Cashew SQL",
            now = now
        )
    }

    fun mapRawTablesToSnapshot(
        walletRows: List<Map<String, String?>>,
        categoryRows: List<Map<String, String?>>,
        txRows: List<Map<String, String?>>,
        budgetRows: List<Map<String, String?>>,
        sourceFormat: String,
        now: Long = System.currentTimeMillis()
    ): Pair<CloudSyncSnapshot, ImportSummary> {
        val accountsByPk = linkedMapOf<String, SyncAccountDto>()
        walletRows.forEachIndexed { idx, row ->
            val pk = row.pick("wallet_pk", "id", "pk") ?: "w_$idx"
            val name = row.pick("name", "title", "wallet_name")?.takeIf { it.isNotBlank() } ?: "Wallet ${idx + 1}"
            val color = parseColorHex(row.pick("colour", "color")) ?: colorForIndex(idx)
            val id = slugId("acc_sql", pk)
            accountsByPk[pk] = SyncAccountDto(
                id = id,
                name = name,
                institution = "Imported ($sourceFormat)",
                accountType = guessAccountType(name),
                initialBalance = 0.0,
                currentBalance = 0.0,
                colorHex = color,
                isDefault = idx == 0,
                updatedAt = now
            )
        }

        val categoriesByPk = linkedMapOf<String, SyncCategoryDto>()
        val canonicalCategoriesByNormName = linkedMapOf<String, SyncCategoryDto>()
        categoryRows.forEachIndexed { idx, row ->
            val pk = row.pick("category_pk", "id", "pk") ?: "c_$idx"
            val name = row.pick("name", "title", "category_name")
                ?.replace(Regex("\\s+"), " ")
                ?.trim()
                ?.takeIf { it.isNotBlank() } ?: "Category ${idx + 1}"
            val normName = normalizeCategoryName(name)
            val isIncome = row.pick("income", "is_income")?.toBoolFlexible() ?: false
            val color = parseColorHex(row.pick("colour", "color")) ?: colorForIndex(idx)
            val guessedType = when {
                isIncome -> TransactionType.INCOME
                normName == "savings" || normName == "saving" -> TransactionType.SAVINGS
                normName == "transfer" || normName == "transfers" -> TransactionType.TRANSFER
                else -> TransactionType.EXPENSE
            }
            val canonical = canonicalCategoriesByNormName.getOrPut(normName) {
                val stdId = matchStandardCategoryId(name, guessedType)
                val id = stdId ?: slugId("cat_sql", normName)
                SyncCategoryDto(
                    id = id,
                    name = name,
                    iconKey = guessCategoryIcon(name, guessedType),
                    colorHex = color,
                    isIncome = isIncome,
                    defaultBudget = 0.0,
                    sortOrder = 20 + canonicalCategoriesByNormName.size,
                    updatedAt = now
                )
            }
            categoriesByPk[pk] = canonical
        }

        val extraAccounts = linkedMapOf<String, SyncAccountDto>()
        val extraCategories = linkedMapOf<String, SyncCategoryDto>()
        val balanceByAccountId = mutableMapOf<String, Double>()
        val transactions = mutableListOf<SyncTransactionDto>()

        txRows.forEachIndexed { idx, row ->
            val rawAmtStr = row.pick("amount", "value", "cost") ?: return@forEachIndexed
            val rawAmt = rawAmtStr.replace(",", "").toDoubleOrNull() ?: return@forEachIndexed
            val absAmt = abs(rawAmt)
            if (absAmt <= 0.0) return@forEachIndexed

            val walletFk = row.pick("wallet_fk", "account_id", "account", "wallet") ?: "default"
            val account = accountsByPk[walletFk] ?: extraAccounts.getOrPut(walletFk) {
                val accName = if (walletFk == "default") "Imported Account" else walletFk
                SyncAccountDto(
                    id = slugId("acc_sql", walletFk),
                    name = accName,
                    institution = "Imported ($sourceFormat)",
                    accountType = guessAccountType(accName),
                    initialBalance = 0.0,
                    currentBalance = 0.0,
                    colorHex = colorForIndex(accountsByPk.size + extraAccounts.size),
                    isDefault = accountsByPk.isEmpty() && extraAccounts.isEmpty(),
                    updatedAt = now
                )
            }

            val incomeFlag = row.pick("income", "is_income")?.toBoolFlexible()
            val rawType = row.pick("type", "tx_type")?.lowercase(Locale.ENGLISH).orEmpty()
            val catFk = row.pick("category_fk", "category_id", "category") ?: "other"
            val knownCat = categoriesByPk[catFk]
            val resolvedCatName = knownCat?.name ?: catFk

            val baseTxType = when {
                rawType.contains("saving") -> TransactionType.SAVINGS
                rawType.contains("transfer") || rawType.contains("balance correction") -> TransactionType.TRANSFER
                incomeFlag == true || rawType == "income" -> TransactionType.INCOME
                incomeFlag == false || rawType == "expense" -> TransactionType.EXPENSE
                rawAmt > 0 -> TransactionType.INCOME
                else -> TransactionType.EXPENSE
            }
            val txType = if (baseTxType == TransactionType.EXPENSE && isNonExpenseCategory(resolvedCatName, knownCat?.isIncome ?: false, knownCat?.id.orEmpty())) {
                val norm = normalizeCategoryName(resolvedCatName)
                when {
                    norm.contains("saving") -> TransactionType.SAVINGS
                    norm.contains("transfer") || norm.contains("balance correction") -> TransactionType.TRANSFER
                    norm.contains("income") || norm.contains("salary") -> TransactionType.INCOME
                    else -> TransactionType.EXPENSE
                }
            } else {
                baseTxType
            }

            val category = knownCat ?: run {
                val cName = when {
                    catFk != "other" -> catFk.replace(Regex("\\s+"), " ").trim()
                    txType == TransactionType.INCOME -> "Salary & Income"
                    txType == TransactionType.TRANSFER -> "Transfer"
                    txType == TransactionType.SAVINGS -> "Savings"
                    else -> "Uncategorized"
                }
                val normC = normalizeCategoryName(cName)
                canonicalCategoriesByNormName[normC] ?: extraCategories.getOrPut(normC) {
                    SyncCategoryDto(
                        id = matchStandardCategoryId(cName, txType) ?: slugId("cat_sql", normC),
                        name = cName,
                        iconKey = guessCategoryIcon(cName, txType),
                        colorHex = colorForIndex(canonicalCategoriesByNormName.size + extraCategories.size),
                        isIncome = txType == TransactionType.INCOME,
                        defaultBudget = 0.0,
                        sortOrder = 50 + extraCategories.size,
                        updatedAt = now
                    )
                }
            }

            val pk = row.pick("transaction_pk", "id", "pk") ?: "sql_$idx"
            val name = row.pick("name", "title", "description")?.takeIf { it.isNotBlank() } ?: category.name
            val note = row.pick("note", "notes", "comment").orEmpty()
            val rawDate = row.pick("date_created", "date", "timestamp", "created_at").orEmpty()
            // Preserve original transaction date; never default unparsed historical rows to `now`.
            val timestamp = parseFlexibleDate(rawDate) ?: return@forEachIndexed

            transactions.add(
                SyncTransactionDto(
                    id = slugId("tx_sql", pk),
                    title = name,
                    amount = absAmt,
                    type = txType.name,
                    categoryId = category.id,
                    accountId = account.id,
                    toAccountId = null,
                    timestamp = timestamp,
                    notes = note,
                    updatedAt = now
                )
            )

            val delta = when (txType) {
                TransactionType.INCOME -> absAmt
                TransactionType.EXPENSE -> -absAmt
                TransactionType.TRANSFER -> -absAmt
                TransactionType.SAVINGS -> -absAmt
            }
            balanceByAccountId[account.id] = (balanceByAccountId[account.id] ?: 0.0) + delta
        }

        val currentMonth = DateUtils.currentMonthKey()
        val budgets = mutableListOf<SyncBudgetDto>()
        budgetRows.forEachIndexed { idx, row ->
            val rawAmt = row.pick("amount", "limit", "limit_amount")?.replace(",", "")?.toDoubleOrNull()
                ?: return@forEachIndexed
            if (rawAmt <= 0.0) return@forEachIndexed
            val pk = row.pick("budget_pk", "id", "pk") ?: "b_$idx"
            val catFk = row.pick("category_fks", "category_fk", "category_id")
            val mappedCatId = catFk?.let { categoriesByPk[it]?.id }
            budgets.add(
                SyncBudgetDto(
                    id = if (mappedCatId == null && idx == 0) "bud_${currentMonth}_overall" else slugId("bud_sql", pk),
                    monthKey = currentMonth,
                    categoryId = mappedCatId,
                    limitAmount = abs(rawAmt),
                    updatedAt = now
                )
            )
        }

        val allAccounts = (accountsByPk.values + extraAccounts.values).map { acc ->
            acc.copy(currentBalance = balanceByAccountId[acc.id] ?: acc.currentBalance)
        }
        val allCategories = (canonicalCategoriesByNormName.values + extraCategories.values)
            .distinctBy { it.id }
            .distinctBy { normalizeCategoryName(it.name) }

        val snapshot = CloudSyncSnapshot(
            schemaVersion = 1,
            appName = "AriExpense",
            exportedAt = now,
            accounts = allAccounts,
            categories = allCategories,
            transactions = transactions,
            budgets = budgets
        )
        return snapshot to ImportSummary(
            sourceFormat = sourceFormat,
            transactionsImported = transactions.size,
            accountsImported = allAccounts.size,
            categoriesImported = allCategories.size,
            budgetsImported = budgets.size
        )
    }

    internal data class ParsedInsert(
        val table: String,
        val values: Map<String, String?>
    )

    internal fun parseInsertStatements(sql: String): List<ParsedInsert> {
        val results = mutableListOf<ParsedInsert>()
        val regex = Regex(
            pattern = """INSERT\s+(?:OR\s+\w+\s+)?INTO\s+[`"'\[]?(\w+)[`"'\]]?\s*\(([^)]+)\)\s*VALUES\s*(.+?);""",
            options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        regex.findAll(sql).forEach { match ->
            val table = match.groupValues[1].lowercase(Locale.ENGLISH)
            val cols = match.groupValues[2].split(",").map {
                it.trim().trim('`', '"', '\'', '[', ']').lowercase(Locale.ENGLISH)
            }
            val tuplesBlock = match.groupValues[3]
            val tuples = splitSqlValueTuples(tuplesBlock)
            tuples.forEach { tuple ->
                val rawVals = splitSqlRowValues(tuple)
                if (rawVals.size == cols.size) {
                    val map = linkedMapOf<String, String?>()
                    cols.forEachIndexed { idx, col ->
                        map[col] = rawVals[idx]
                    }
                    results.add(ParsedInsert(table, map))
                }
            }
        }
        return results
    }

    private fun splitSqlValueTuples(block: String): List<String> {
        val tuples = mutableListOf<String>()
        var inQuote = false
        var depth = 0
        var start = -1
        var i = 0
        while (i < block.length) {
            val c = block[i]
            if (c == '\'') {
                if (inQuote && i + 1 < block.length && block[i + 1] == '\'') {
                    i += 2
                    continue
                }
                inQuote = !inQuote
            } else if (!inQuote) {
                if (c == '(') {
                    if (depth == 0) start = i + 1
                    depth++
                } else if (c == ')') {
                    depth--
                    if (depth == 0 && start >= 0) {
                        tuples.add(block.substring(start, i))
                        start = -1
                    }
                }
            }
            i++
        }
        return tuples
    }

    private fun splitSqlRowValues(tuple: String): List<String?> {
        val vals = mutableListOf<String?>()
        val sb = StringBuilder()
        var inQuote = false
        var wasQuoted = false
        var i = 0
        while (i < tuple.length) {
            val c = tuple[i]
            if (c == '\'') {
                if (!inQuote) {
                    sb.clear()
                    inQuote = true
                    wasQuoted = true
                } else if (i + 1 < tuple.length && tuple[i + 1] == '\'') {
                    sb.append('\'')
                    i += 2
                    continue
                } else {
                    inQuote = false
                }
            } else if (c == ',' && !inQuote) {
                val raw = sb.toString()
                vals.add(if (!wasQuoted && raw.trim().equals("NULL", ignoreCase = true)) null else if (wasQuoted) raw else raw.trim())
                sb.clear()
                wasQuoted = false
            } else if (!inQuote && wasQuoted && c.isWhitespace()) {
                // Skip trailing whitespace after closing quote
            } else {
                sb.append(c)
            }
            i++
        }
        val last = sb.toString()
        vals.add(if (!wasQuoted && last.trim().equals("NULL", ignoreCase = true)) null else if (wasQuoted) last else last.trim())
        return vals
    }

    internal fun parseRfc4180Csv(content: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < content.length) {
            val c = content[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < content.length && content[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                c == ',' && !inQuotes -> {
                    currentRow.add(field.toString())
                    field.clear()
                }
                (c == '\n' || c == '\r') && !inQuotes -> {
                    if (c == '\r' && i + 1 < content.length && content[i + 1] == '\n') i++
                    currentRow.add(field.toString())
                    field.clear()
                    if (currentRow.any { it.isNotBlank() }) rows.add(currentRow)
                    currentRow = mutableListOf()
                }
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            if (currentRow.any { it.isNotBlank() }) rows.add(currentRow)
        }
        return rows
    }

    internal fun parseFlexibleDate(raw: String, zoneId: ZoneId = ZoneId.systemDefault()): Long? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null

        // 1. Unix epoch integer seconds or milliseconds
        trimmed.toLongOrNull()?.let { num ->
            return if (abs(num) < 10_000_000_000L) num * 1000L else num
        }

        // 2. Unix epoch float or scientific notation (e.g. "1734700000.0" or "1.7347E9")
        trimmed.toDoubleOrNull()?.let { num ->
            if (num > 1_000_000_000.0 && num < 100_000_000_000_000.0) {
                return if (num < 10_000_000_000.0) (num * 1000.0).toLong() else num.toLong()
            }
        }

        // 3. ISO-8601 Instant / OffsetDateTime (handles Z, +05:30, -05:00)
        runCatching { return Instant.parse(trimmed).toEpochMilli() }
        runCatching { return OffsetDateTime.parse(trimmed).toInstant().toEpochMilli() }
        if (trimmed.contains(' ') && (trimmed.contains('+') || trimmed.endsWith("Z"))) {
            runCatching { return OffsetDateTime.parse(trimmed.replaceFirst(' ', 'T')).toInstant().toEpochMilli() }
        }

        // 4. LocalDateTime with variable fractional seconds (1 to 9 digits)
        val normalized = trimmed
            .replace('T', ' ')
            .substringBefore('Z')
            .substringBefore('+')
            .replace(Regex("\\s+-\\d{2}:?\\d{2}$"), "")
            .trim()

        val isoFractionFormatter = DateTimeFormatterBuilder()
            .appendPattern("yyyy-MM-dd HH:mm:ss")
            .optionalStart()
            .appendFraction(ChronoField.NANO_OF_SECOND, 1, 9, true)
            .optionalEnd()
            .toFormatter(Locale.ENGLISH)
        runCatching {
            return LocalDateTime.parse(normalized, isoFractionFormatter).atZone(zoneId).toInstant().toEpochMilli()
        }

        val dateTimePatterns = listOf(
            "yyyy-MM-dd HH:mm",
            "yyyy/MM/dd HH:mm:ss",
            "yyyy/MM/dd HH:mm",
            "dd/MM/yyyy HH:mm:ss",
            "dd/MM/yyyy HH:mm",
            "dd-MM-yyyy HH:mm:ss",
            "dd-MM-yyyy HH:mm",
            "MM/dd/yyyy HH:mm:ss",
            "MM/dd/yyyy HH:mm",
            "d MMM yyyy, h:mm a",
            "MMM d, yyyy h:mm a"
        )
        for (p in dateTimePatterns) {
            runCatching {
                val ldt = LocalDateTime.parse(normalized, DateTimeFormatter.ofPattern(p, Locale.ENGLISH))
                return ldt.atZone(zoneId).toInstant().toEpochMilli()
            }
        }

        // 5. Date-only formats
        val dateOnly = normalized.substringBefore(' ').trim()
        val datePatterns = listOf(
            "yyyy-MM-dd",
            "yyyy/MM/dd",
            "dd/MM/yyyy",
            "dd-MM-yyyy",
            "MM/dd/yyyy",
            "d MMM yyyy",
            "MMM d, yyyy"
        )
        for (p in datePatterns) {
            val candidate = if (p.contains(' ')) normalized else dateOnly
            runCatching {
                val ld = LocalDate.parse(candidate, DateTimeFormatter.ofPattern(p, Locale.ENGLISH))
                return ld.atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli()
            }
        }
        return null
    }

    private fun Map<String, String?>.pick(vararg keys: String): String? {
        for (k in keys) {
            val found = this[k] ?: entries.firstOrNull { it.key.equals(k, ignoreCase = true) }?.value
            if (!found.isNullOrBlank()) return found
        }
        return null
    }

    private fun String.toBoolFlexible(): Boolean {
        val v = trim().lowercase(Locale.ENGLISH)
        return v == "true" || v == "1" || v == "yes"
    }

    private fun matchStandardCategoryId(name: String, type: TransactionType): String? {
        if (type == TransactionType.TRANSFER) return "cat_transfer"
        if (type == TransactionType.SAVINGS) return "cat_savings"
        val n = normalizeCategoryName(name)
        return when {
            n == "savings" || n == "saving" || n.startsWith("savings ") -> "cat_savings"
            n.contains("food") || n.contains("dining") || n.contains("restaurant") || n.contains("coffee") -> "cat_food"
            n.contains("grocer") || n.contains("supermarket") -> "cat_groceries"
            n.contains("hous") || n.contains("rent") || n.contains("bill") || n.contains("utilit") -> "cat_housing"
            n.contains("transport") || n.contains("transit") || n.contains("fuel") || n.contains("petrol") || n.contains("travel") || n.contains("cab") -> "cat_transport"
            n.contains("shop") || n.contains("cloth") || n.contains("amazon") -> "cat_shopping"
            n.contains("entertain") || n.contains("movie") || n.contains("subscri") -> "cat_entertainment"
            n.contains("health") || n.contains("medic") || n.contains("insur") || n.contains("pharma") -> "cat_health"
            type == TransactionType.INCOME || n.contains("salary") || n.contains("income") -> "cat_salary"
            else -> null
        }
    }

    private fun guessCategoryIcon(name: String, type: TransactionType): String {
        val std = matchStandardCategoryId(name, type)
        return when (std) {
            "cat_food" -> "restaurant"
            "cat_groceries" -> "shopping_basket"
            "cat_housing" -> "home"
            "cat_transport" -> "directions_car"
            "cat_shopping" -> "shopping_bag"
            "cat_entertainment" -> "movie"
            "cat_health" -> "medical_services"
            "cat_salary" -> "payments"
            "cat_transfer" -> "swap_horiz"
            "cat_savings" -> "savings"
            else -> if (type == TransactionType.INCOME) "payments" else "shopping_bag"
        }
    }

    private fun guessAccountType(name: String): String {
        val n = name.lowercase(Locale.ENGLISH)
        return when {
            n.contains("credit") || n.contains("card") -> AccountType.CREDIT_CARD.name
            n.contains("upi") || n.contains("cash") || n.contains("wallet") || n.contains("gpay") -> AccountType.UPI_CASH.name
            n.contains("fd") || n.contains("rd") || n.contains("deposit") -> AccountType.FD_RD.name
            n.contains("stock") || n.contains("zerodha") || n.contains("equity") -> AccountType.STOCKS.name
            n.contains("mutual") || n.contains("sip") -> AccountType.MUTUAL_FUNDS.name
            n.contains("ppf") || n.contains("epf") || n.contains("nps") -> AccountType.RETIREMENT.name
            n.contains("gold") -> AccountType.GOLD.name
            else -> AccountType.SAVINGS.name
        }
    }

    private fun parseColorHex(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
        if (cleaned.length == 6 && cleaned.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
            return ("FF$cleaned").toLongOrNull(16)
        }
        if (cleaned.length == 8 && cleaned.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
            return cleaned.toLongOrNull(16)
        }
        return cleaned.toLongOrNull()?.let { num ->
            if (num in 0..0xFFFFFFFFL) num or 0xFF000000L else null
        }
    }

    private fun colorForIndex(idx: Int): Long = defaultPalette[idx % defaultPalette.size]

    private fun slugId(prefix: String, raw: String): String {
        val slug = raw.lowercase(Locale.ENGLISH)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(28)
            .ifEmpty { stableHash(raw) }
        return "${prefix}_$slug"
    }

    private fun stableHash(value: String): String {
        return abs(value.hashCode()).toString(16)
    }

    /**
     * Detects a WorthFlow net-worth JSON backup (contains `snapshots` object and
     * `categories` array whose items use `"type": "asset" | "liability"`).
     */
    fun isWorthFlowJson(jsonText: String): Boolean {
        val root = runCatching { Json.parseToJsonElement(jsonText).jsonObject }.getOrNull() ?: return false
        val snapshots = root["snapshots"] as? JsonObject ?: return false
        val categories = root["categories"] as? JsonArray ?: return false
        if (categories.isEmpty()) return snapshots.isNotEmpty()
        val firstCat = categories.firstOrNull() as? JsonObject ?: return false
        val typeVal = (firstCat["type"] as? JsonPrimitive)?.contentOrNull?.lowercase(Locale.ENGLISH)
        return typeVal == "asset" || typeVal == "liability"
    }

    /**
     * Parses a WorthFlow net-worth JSON backup into an AriExpense [CloudSyncSnapshot]
     * containing `wealthItems` and `wealthSnapshots`.
     */
    fun parseWorthFlowJsonToSnapshot(
        jsonText: String,
        now: Long = System.currentTimeMillis()
    ): Pair<CloudSyncSnapshot, ImportSummary> {
        val root = Json.parseToJsonElement(jsonText).jsonObject
        val categoriesArray = root["categories"] as? JsonArray ?: JsonArray(emptyList())
        val snapshotsObj = root["snapshots"] as? JsonObject ?: JsonObject(emptyMap())

        val wealthItems = mutableListOf<SyncWealthItemDto>()
        val itemIdByRawId = linkedMapOf<String, String>()

        categoriesArray.forEachIndexed { idx, el ->
            val obj = el as? JsonObject ?: return@forEachIndexed
            val rawId = (obj["id"] as? JsonPrimitive)?.contentOrNull?.trim()
                ?.takeIf { it.isNotEmpty() } ?: "item_$idx"
            val name = (obj["name"] as? JsonPrimitive)?.contentOrNull?.trim()
                ?.takeIf { it.isNotEmpty() } ?: rawId
            val typeStr = (obj["type"] as? JsonPrimitive)?.contentOrNull?.lowercase(Locale.ENGLISH) ?: "asset"
            val bucketType = if (typeStr == "liability") WealthBucketType.LIABILITY else WealthBucketType.ASSET
            val bucketLabel = (obj["bucket"] as? JsonPrimitive)?.contentOrNull?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: if (bucketType == WealthBucketType.LIABILITY) "Liability" else "Asset"

            val mappedId = "wf_${rawId.lowercase(Locale.ENGLISH).replace(Regex("[^a-z0-9_]+"), "_")}"
            itemIdByRawId[rawId] = mappedId

            val (iconKey, colorHex) = worthFlowIconAndColor(rawId, name, bucketType, idx)
            wealthItems.add(
                SyncWealthItemDto(
                    id = mappedId,
                    name = name,
                    subtitle = bucketLabel,
                    bucketType = bucketType.name,
                    iconKey = iconKey,
                    colorHex = colorHex,
                    sortOrder = idx + 1,
                    updatedAt = now,
                    isDeleted = false
                )
            )
        }

        val wealthSnapshots = mutableListOf<SyncWealthSnapshotDto>()
        snapshotsObj.entries.forEach { (monthKey, monthEl) ->
            val monthObj = monthEl as? JsonObject ?: return@forEach
            val valuesObj = monthObj["values"] as? JsonObject ?: return@forEach
            valuesObj.entries.forEach { (rawCatId, valEl) ->
                val value = (valEl as? JsonPrimitive)?.doubleOrNull ?: return@forEach
                val mappedItemId = itemIdByRawId[rawCatId] ?: run {
                    val fallbackId = "wf_${rawCatId.lowercase(Locale.ENGLISH).replace(Regex("[^a-z0-9_]+"), "_")}"
                    itemIdByRawId[rawCatId] = fallbackId
                    val isLiab = rawCatId.lowercase(Locale.ENGLISH).let {
                        it.contains("loan") || it.contains("card") || it.contains("liab") || it.contains("edu") || it.contains("emi")
                    }
                    val bucketType = if (isLiab) WealthBucketType.LIABILITY else WealthBucketType.ASSET
                    val (iconKey, colorHex) = worthFlowIconAndColor(rawCatId, rawCatId, bucketType, wealthItems.size)
                    wealthItems.add(
                        SyncWealthItemDto(
                            id = fallbackId,
                            name = rawCatId.replaceFirstChar { it.uppercaseChar() },
                            subtitle = if (isLiab) "Liability" else "Asset",
                            bucketType = bucketType.name,
                            iconKey = iconKey,
                            colorHex = colorHex,
                            sortOrder = wealthItems.size + 1,
                            updatedAt = now,
                            isDeleted = false
                        )
                    )
                    fallbackId
                }
                wealthSnapshots.add(
                    SyncWealthSnapshotDto(
                        id = "ws_${monthKey}_$mappedItemId",
                        monthKey = monthKey,
                        wealthItemId = mappedItemId,
                        value = value,
                        updatedAt = now,
                        isDeleted = false
                    )
                )
            }
        }

        val snapshot = CloudSyncSnapshot(
            schemaVersion = 1,
            appName = "AriExpense",
            exportedAt = now,
            wealthItems = wealthItems,
            wealthSnapshots = wealthSnapshots
        )
        return snapshot to ImportSummary(
            sourceFormat = "WorthFlow JSON",
            wealthItemsImported = wealthItems.size,
            wealthSnapshotsImported = wealthSnapshots.size
        )
    }

    private fun worthFlowIconAndColor(
        rawId: String,
        name: String,
        bucketType: WealthBucketType,
        idx: Int
    ): Pair<String, Long> {
        if (bucketType == WealthBucketType.LIABILITY) {
            val n = "${rawId.lowercase(Locale.ENGLISH)} ${name.lowercase(Locale.ENGLISH)}"
            val icon = when {
                n.contains("card") -> "credit_card"
                n.contains("home") -> "home"
                n.contains("vehicle") || n.contains("car") -> "directions_car"
                else -> "receipt_long"
            }
            return icon to 0xFFF26E84
        }
        val n = "${rawId.lowercase(Locale.ENGLISH)} ${name.lowercase(Locale.ENGLISH)}"
        return when {
            n.contains("saving") || n.contains("cash") -> "savings" to 0xFF8EC18B
            n.contains("fd") || n.contains("rd") -> "account_balance" to 0xFFF6D096
            n.contains("stock") -> "trending_up" to 0xFF9AC5F4
            n.contains("mfeq") || n.contains("mutual") -> "pie_chart" to 0xFFA7D8A4
            n.contains("debt") || n.contains("bond") -> "account_balance" to 0xFF7CD4C8
            n.contains("epf") || n.contains("ppf") || n.contains("nps") -> "shield" to 0xFFC5A3FF
            n.contains("gold") || n.contains("silver") -> "workspace_premium" to 0xFFFFE2B3
            n.contains("property") || n.contains("real estate") -> "home" to 0xFFFFB48A
            else -> "savings" to colorForIndex(idx)
        }
    }
}
