package com.ariexpense.app.ui.state

import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.util.DateUtils
import java.time.ZoneId
import java.util.Locale

/** A previously entered title, with details of the entry it was last used on. */
data class TitleSuggestion(
    val title: String,
    val type: String,
    val categoryId: String,
    val lastAmount: Double,
    val lastTimestamp: Long,
    val useCount: Int
)

data class TransactionTotals(val expense: Double, val income: Double) {
    val net: Double get() = income - expense
}

fun filterTransactionsByMonth(
    transactions: List<TransactionEntity>,
    monthKey: String,
    zoneId: ZoneId = ZoneId.systemDefault()
): List<TransactionEntity> {
    val start = DateUtils.startOfMonthMillis(monthKey, zoneId)
    val endExclusive = DateUtils.endOfMonthMillisExclusive(monthKey, zoneId)
    return transactions.filter { it.timestamp in start until endExclusive }
}

fun computeTransactionTotals(transactions: List<TransactionEntity>): TransactionTotals {
    var expense = 0.0
    var income = 0.0
    transactions.forEach { tx ->
        when (tx.type) {
            TransactionType.EXPENSE.name -> expense += tx.amount
            TransactionType.INCOME.name -> income += tx.amount
        }
    }
    return TransactionTotals(expense = expense, income = income)
}

/**
 * Previously entered titles matching [query], one per distinct title (ignoring case).
 *
 * Titles used on the [type] being entered come first, then titles starting with the query, then titles
 * with a later word starting with it, then any other match; ties go to the most recently used.
 */
fun suggestTitles(
    query: String,
    transactions: List<TransactionEntity>,
    type: TransactionType,
    excludeTransactionId: String? = null,
    limit: Int = 5
): List<TitleSuggestion> {
    val needle = query.trim().lowercase(Locale.ROOT)
    if (needle.isEmpty()) return emptyList()

    fun matchRank(title: String): Int {
        val candidate = title.lowercase(Locale.ROOT)
        return when {
            candidate.startsWith(needle) -> 0
            candidate.contains(" $needle") -> 1
            else -> 2
        }
    }

    return transactions
        .filter {
            !it.isDeleted && it.id != excludeTransactionId && it.title.contains(needle, ignoreCase = true)
        }
        .groupBy { it.title.trim().lowercase(Locale.ROOT) }
        .values
        .map { entries ->
            val latest = entries.filter { it.type == type.name }.maxByOrNull { it.timestamp }
                ?: entries.maxBy { it.timestamp }
            TitleSuggestion(
                title = latest.title.trim(),
                type = latest.type,
                categoryId = latest.categoryId,
                lastAmount = latest.amount,
                lastTimestamp = latest.timestamp,
                useCount = entries.size
            )
        }
        .sortedWith(
            compareByDescending<TitleSuggestion> { it.type == type.name }
                .thenBy { matchRank(it.title) }
                .thenByDescending { it.lastTimestamp }
        )
        .take(limit)
}
