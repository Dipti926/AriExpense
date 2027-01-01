package com.ariexpense.app.ui.state

import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.TransactionType
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionsEngineTest {
    private val ist: ZoneId = ZoneId.of("Asia/Kolkata")

    private fun tx(
        id: String,
        title: String,
        at: String,
        type: TransactionType = TransactionType.EXPENSE,
        amount: Double = 100.0,
        categoryId: String = "cat_food",
        isDeleted: Boolean = false
    ) = TransactionEntity(
        id = id,
        title = title,
        amount = amount,
        type = type.name,
        categoryId = categoryId,
        accountId = "acc",
        timestamp = LocalDateTime.parse(at).atZone(ist).toInstant().toEpochMilli(),
        isDeleted = isDeleted
    )

    @Test
    fun monthFilterIncludesExactlyTheSelectedMonth() {
        val all = listOf(
            tx("before", "A", "2026-11-30T23:59:59"),
            tx("first", "B", "2026-12-01T00:00:00"),
            tx("last", "C", "2026-12-31T23:59:59"),
            tx("after", "D", "2027-01-01T00:00:00")
        )
        assertEquals(listOf("first", "last"), filterTransactionsByMonth(all, "2026-12", ist).map { it.id })
        assertEquals(listOf("after"), filterTransactionsByMonth(all, "2027-01", ist).map { it.id })
        assertTrue(filterTransactionsByMonth(all, "2025-12", ist).isEmpty())
    }

    @Test
    fun totalsIgnoreTransfersAndSavings() {
        val totals = computeTransactionTotals(
            listOf(
                tx("1", "Salary", "2026-12-01T09:00:00", TransactionType.INCOME, amount = 1000.0),
                tx("2", "Rent", "2026-12-02T09:00:00", amount = 400.0),
                tx("3", "Move", "2026-12-03T09:00:00", TransactionType.TRANSFER, amount = 999.0),
                tx("4", "Jar", "2026-12-04T09:00:00", TransactionType.SAVINGS, amount = 999.0)
            )
        )
        assertEquals(400.0, totals.expense, 0.001)
        assertEquals(1000.0, totals.income, 0.001)
        assertEquals(600.0, totals.net, 0.001)
    }

    @Test
    fun suggestionsMatchFromTheFirstLetterIgnoringCaseAndSpaces() {
        val all = listOf(tx("1", "Swiggy", "2026-12-01T09:00:00"), tx("2", "Rent", "2026-12-02T09:00:00"))
        assertEquals(listOf("Swiggy"), suggestTitles(" s", all, TransactionType.EXPENSE).map { it.title })
        assertEquals(listOf("Swiggy"), suggestTitles("WIG", all, TransactionType.EXPENSE).map { it.title })
        assertTrue(suggestTitles("   ", all, TransactionType.EXPENSE).isEmpty())
        assertTrue(suggestTitles("zzz", all, TransactionType.EXPENSE).isEmpty())
    }

    @Test
    fun repeatedTitlesCollapseToTheLatestEntry() {
        val all = listOf(
            tx("1", "swiggy ", "2026-10-01T09:00:00", amount = 50.0),
            tx("2", "Swiggy", "2026-12-01T09:00:00", amount = 250.0, categoryId = "cat_dining")
        )
        val suggestion = suggestTitles("swi", all, TransactionType.EXPENSE).single()
        assertEquals("Swiggy", suggestion.title)
        assertEquals(250.0, suggestion.lastAmount, 0.001)
        assertEquals("cat_dining", suggestion.categoryId)
        assertEquals(2, suggestion.useCount)
    }

    @Test
    fun currentTypeComesFirstThenPrefixThenRecency() {
        val all = listOf(
            tx("1", "Salary", "2026-12-20T09:00:00", TransactionType.INCOME),
            tx("2", "Big Sale", "2026-12-19T09:00:00"),
            tx("3", "Sandwich", "2026-12-01T09:00:00"),
            tx("4", "Salon", "2026-12-05T09:00:00"),
            tx("5", "Visa", "2026-12-21T09:00:00")
        )
        assertEquals(
            listOf("Salon", "Sandwich", "Big Sale", "Visa", "Salary"),
            suggestTitles("sa", all, TransactionType.EXPENSE).map { it.title }
        )
        assertEquals("Salary", suggestTitles("sa", all, TransactionType.INCOME).first().title)
    }

    @Test
    fun sharedTitleUsesTheEntryOfTheCurrentType() {
        val all = listOf(
            tx("1", "Amazon", "2026-12-01T09:00:00", categoryId = "cat_shopping"),
            tx("2", "Amazon", "2026-12-09T09:00:00", TransactionType.INCOME, categoryId = "cat_refund")
        )
        assertEquals("cat_shopping", suggestTitles("ama", all, TransactionType.EXPENSE).single().categoryId)
        assertEquals("cat_refund", suggestTitles("ama", all, TransactionType.INCOME).single().categoryId)
    }

    @Test
    fun deletedAndExcludedEntriesAreNotSuggestedAndLimitApplies() {
        val all = listOf(
            tx("gone", "Metro", "2026-12-01T09:00:00", isDeleted = true),
            tx("self", "Metro Card", "2026-12-02T09:00:00")
        )
        assertTrue(suggestTitles("met", all, TransactionType.EXPENSE, excludeTransactionId = "self").isEmpty())

        val many = (1..9).map { tx("$it", "Metro $it", "2026-12-0${it}T09:00:00") }
        assertEquals(5, suggestTitles("met", many, TransactionType.EXPENSE).size)
    }
}
