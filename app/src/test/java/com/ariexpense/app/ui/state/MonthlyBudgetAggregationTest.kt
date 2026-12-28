package com.ariexpense.app.ui.state

import com.ariexpense.app.data.local.BudgetEntity
import com.ariexpense.app.data.local.CategoryEntity
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.sync.ExternalDataParsers
import com.ariexpense.app.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class MonthlyBudgetAggregationTest {

    private val ist: ZoneId = ZoneId.of("Asia/Kolkata")

    private fun istMillis(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0, sec: Int = 0): Long {
        return LocalDateTime.of(year, month, day, hour, minute, sec).atZone(ist).toInstant().toEpochMilli()
    }

    @Test
    fun monthBoundary_filtersStrictlyInAsiaKolkataAndResetsOnRollover() {
        val categories = listOf(
            CategoryEntity("cat_food", "Food", "restaurant", 0xFFF6D096),
            CategoryEntity("cat_salary", "Salary", "payments", 0xFFA7D8A4, isIncome = true)
        )
        val txs = listOf(
            // Just before Dec 1 00:00:00 IST -> belongs to Nov 2026
            TransactionEntity("t_nov", "Late Nov Dinner", 900.0, TransactionType.EXPENSE.name, "cat_food", "a1", null, istMillis(2026, 11, 30, 23, 59, 59)),
            // Exact start of Dec 2026 IST -> included in Dec 2026
            TransactionEntity("t_dec_start", "Dec Breakfast", 300.0, TransactionType.EXPENSE.name, "cat_food", "a1", null, istMillis(2026, 12, 1, 0, 0, 0)),
            // Late Dec 31 23:59:59 IST -> included in Dec 2026
            TransactionEntity("t_dec_end", "NYE Dinner", 1200.0, TransactionType.EXPENSE.name, "cat_food", "a1", null, istMillis(2026, 12, 31, 23, 59, 59)),
            // Exact start of Jan 1 2027 00:00:00 IST -> excluded from Dec 2026, included in Jan 2027
            TransactionEntity("t_jan_start", "Jan Coffee", 200.0, TransactionType.EXPENSE.name, "cat_food", "a1", null, istMillis(2027, 1, 1, 0, 0, 0))
        )
        val budgets = listOf(
            BudgetEntity("b_dec", "2026-12", null, 30000.0)
        )

        val dec = computeMonthlyBudgetAggregation(categories, txs, budgets, "2026-12", ist)
        assertEquals(1500.0, dec.currentMonthExpense, 0.01)
        assertEquals(900.0, dec.lastMonthExpense, 0.01)
        assertEquals(30000.0, dec.overallBudgetLimit, 0.01)

        // Rollover to Jan 2027: Dec totals move to lastMonthExpense, Jan only counts Jan tx
        val jan = computeMonthlyBudgetAggregation(categories, txs, budgets, "2027-01", ist)
        assertEquals(200.0, jan.currentMonthExpense, 0.01)
        assertEquals(1500.0, jan.lastMonthExpense, 0.01)
        assertEquals(0.0, jan.overallBudgetLimit, 0.01)

        // Empty future month Feb 2027 resets completely to ₹0
        val feb = computeMonthlyBudgetAggregation(categories, txs, budgets, "2027-02", ist)
        assertEquals(0.0, feb.currentMonthExpense, 0.01)
        assertEquals(200.0, feb.lastMonthExpense, 0.01)
    }

    @Test
    fun duplicateTransitCategories_mergeIntoSinglePill() {
        val categories = listOf(
            CategoryEntity("cat_t1", "Transit", "directions_car", 0xFFC5A3FF),
            CategoryEntity("cat_t2", "transit ", "directions_car", 0xFFC5A3FF)
        )
        val txs = listOf(
            TransactionEntity("t1", "Metro", 1000.0, TransactionType.EXPENSE.name, "cat_t1", "a1", null, istMillis(2026, 12, 5)),
            TransactionEntity("t2", "Bus Pass", 500.0, TransactionType.EXPENSE.name, "cat_t2", "a1", null, istMillis(2026, 12, 10))
        )
        val agg = computeMonthlyBudgetAggregation(categories, txs, emptyList(), "2026-12", ist)
        assertEquals(1, agg.categorySummaries.size)
        assertEquals("Transit", agg.categorySummaries.first().categoryName)
        assertEquals(1500.0, agg.categorySummaries.first().spent, 0.01)
        assertEquals(1500.0, agg.currentMonthExpense, 0.01)
    }

    @Test
    fun savingsIncomeAndTransfer_excludedFromMonthlyExpensesAndDonut() {
        val categories = listOf(
            CategoryEntity("cat_food", "Food", "restaurant", 0xFFF6D096),
            CategoryEntity("cat_sav", "Savings", "savings", 0xFF8EC18B),
            CategoryEntity("cat_transfer", "Transfer", "swap_horiz", 0xFFB5BEB3),
            CategoryEntity("cat_salary", "Salary", "payments", 0xFFA7D8A4, isIncome = true)
        )
        val txs = listOf(
            TransactionEntity("t1", "Lunch", 400.0, TransactionType.EXPENSE.name, "cat_food", "a1", null, istMillis(2026, 12, 10)),
            // Even if imported with type=EXPENSE, a "Savings" category must be excluded
            TransactionEntity("t2", "Emergency Fund", 15000.0, TransactionType.EXPENSE.name, "cat_sav", "a1", null, istMillis(2026, 12, 11)),
            TransactionEntity("t3", "SIP", 10000.0, TransactionType.SAVINGS.name, "cat_sav", "a1", null, istMillis(2026, 12, 12)),
            TransactionEntity("t4", "Wallet Topup", 5000.0, TransactionType.TRANSFER.name, "cat_transfer", "a1", "a2", istMillis(2026, 12, 13)),
            TransactionEntity("t5", "Salary", 80000.0, TransactionType.INCOME.name, "cat_salary", "a1", null, istMillis(2026, 12, 1))
        )

        val agg = computeMonthlyBudgetAggregation(categories, txs, emptyList(), "2026-12", ist)
        assertEquals(400.0, agg.currentMonthExpense, 0.01)
        assertEquals(80000.0, agg.currentMonthIncome, 0.01)
        assertEquals(1, agg.categorySummaries.size)
        assertEquals("Food", agg.categorySummaries.first().categoryName)
    }

    @Test
    fun parseFlexibleDate_preservesHistoricalCashewDatesAndRejectsGarbage() {
        val unixSec = ExternalDataParsers.parseFlexibleDate("1734700000", ist)
        assertEquals(1734700000_000L, unixSec)

        val unixFloat = ExternalDataParsers.parseFlexibleDate("1734700000.0", ist)
        assertEquals(1734700000_000L, unixFloat)

        val isoOffset = ExternalDataParsers.parseFlexibleDate("2026-08-14T09:20:00.123456+05:30", ist)
        assertNotNull(isoOffset)
        assertTrue(DateUtils.isInMonth(isoOffset!!, "2026-08", ist))
        assertFalse(DateUtils.isInMonth(isoOffset, "2026-12", ist))

        val singleFrac = ExternalDataParsers.parseFlexibleDate("2026-05-03 14:30:00.5", ist)
        assertNotNull(singleFrac)
        assertTrue(DateUtils.isInMonth(singleFrac!!, "2026-05", ist))

        assertNull(ExternalDataParsers.parseFlexibleDate("not-a-date", ist))
        assertNull(ExternalDataParsers.parseFlexibleDate("", ist))
    }

    @Test
    fun cashewSql_deduplicatesCategoriesAndSkipsSavingsFromExpenses() {
        val sqlDump = """
            INSERT INTO wallets (wallet_pk, name, colour) VALUES ('w1', 'HDFC', '#8EC18B');
            INSERT INTO categories (category_pk, name, income, colour) VALUES
              ('c1', 'Transit', 0, '#C5A3FF'),
              ('c2', 'transit ', 0, '#C5A3FF'),
              ('c3', 'Savings', 0, '#8EC18B');
            INSERT INTO transactions (transaction_pk, name, amount, note, date_created, income, wallet_fk, category_fk) VALUES
              ('t1', 'Metro', -500.0, '', '2026-12-05 10:00:00.000', 0, 'w1', 'c1'),
              ('t2', 'Cab', -1000.0, '', '2026-12-06 10:00:00.000', 0, 'w1', 'c2'),
              ('t3', 'FD', -20000.0, '', '2026-12-07 10:00:00.000', 0, 'w1', 'c3'),
              ('t4', 'Old Aug Lunch', -800.0, '', '2026-08-12 12:00:00.000', 0, 'w1', 'c1');
        """.trimIndent()

        val (snapshot, _) = ExternalDataParsers.parseSqlDumpToSnapshot(sqlDump, now = istMillis(2026, 12, 28))
        assertEquals(2, snapshot.categories.size) // Transit (deduped) + Savings
        val transitCats = snapshot.categories.filter { it.name.trim().equals("Transit", true) }
        assertEquals(1, transitCats.size)

        val savingsTx = snapshot.transactions.first { it.title == "FD" }
        assertEquals(TransactionType.SAVINGS.name, savingsTx.type)

        val augTx = snapshot.transactions.first { it.title == "Old Aug Lunch" }
        assertTrue(DateUtils.isInMonth(augTx.timestamp, "2026-08", ist))
        assertFalse(DateUtils.isInMonth(augTx.timestamp, "2026-12", ist))
    }
}
