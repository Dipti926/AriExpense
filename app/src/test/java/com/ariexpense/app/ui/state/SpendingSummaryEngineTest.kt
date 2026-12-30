package com.ariexpense.app.ui.state

import com.ariexpense.app.data.local.AccountEntity
import com.ariexpense.app.data.local.CategoryEntity
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.settings.SummaryCycleUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class SpendingSummaryEngineTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val today = LocalDate.of(2026, 12, 29)

    private fun ms(date: LocalDate, hour: Int = 12): Long =
        date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    private fun cat(id: String, name: String, isIncome: Boolean = false) = CategoryEntity(
        id = id,
        name = name,
        iconKey = "payments",
        colorHex = 0xFF8EC18BL,
        isIncome = isIncome,
        defaultBudget = 0.0,
        sortOrder = 0,
        updatedAt = 0L
    )

    private fun tx(
        id: String,
        title: String,
        amount: Double,
        type: TransactionType,
        categoryId: String,
        date: LocalDate,
        accountId: String = "acc_1",
        notes: String = ""
    ) = TransactionEntity(
        id = id,
        title = title,
        amount = amount,
        type = type.name,
        categoryId = categoryId,
        accountId = accountId,
        toAccountId = if (type == TransactionType.TRANSFER) "acc_2" else null,
        timestamp = ms(date),
        notes = notes,
        updatedAt = 0L
    )

    @Test
    fun `monthly cycle window computes exact bounds when anchor is before today`() {
        val anchor = LocalDate.of(2025, 6, 1)
        val current = SpendingSummaryEngine.computeCurrentPeriodWindow(
            cycleCount = 1,
            cycleUnit = SummaryCycleUnit.MONTH,
            anchorDate = anchor,
            today = today,
            zoneId = zone
        )
        assertEquals(LocalDate.of(2026, 12, 1), current.startDate)
        assertEquals(LocalDate.of(2026, 12, 31), current.endInclusiveDate)
        assertEquals("Current Period", current.title)
        assertTrue(current.isCurrent)
    }

    @Test
    fun `cycle window handles anchor after today and multi-month cycles`() {
        val futureAnchor = LocalDate.of(2027, 2, 1)
        val quarterly = SpendingSummaryEngine.computeCurrentPeriodWindow(
            cycleCount = 3,
            cycleUnit = SummaryCycleUnit.MONTH,
            anchorDate = futureAnchor,
            today = today,
            zoneId = zone
        )
        assertEquals(LocalDate.of(2026, 11, 1), quarterly.startDate)
        assertEquals(LocalDate.of(2027, 1, 31), quarterly.endInclusiveDate)
    }

    @Test
    fun `weekly and daily and yearly cycle windows compute accurately`() {
        val anchor = LocalDate.of(2026, 12, 1)
        val weekly = SpendingSummaryEngine.computeCurrentPeriodWindow(1, SummaryCycleUnit.WEEK, anchor, today, zone)
        assertEquals(LocalDate.of(2026, 12, 29), weekly.startDate)
        assertEquals(LocalDate.of(2027, 1, 4), weekly.endInclusiveDate)

        val daily = SpendingSummaryEngine.computeCurrentPeriodWindow(2, SummaryCycleUnit.DAY, anchor, today, zone)
        assertEquals(LocalDate.of(2026, 12, 29), daily.startDate)
        assertEquals(LocalDate.of(2026, 12, 30), daily.endInclusiveDate)

        val yearly = SpendingSummaryEngine.computeCurrentPeriodWindow(
            1, SummaryCycleUnit.YEAR, LocalDate.of(2024, 4, 1), today, zone
        )
        assertEquals(LocalDate.of(2026, 4, 1), yearly.startDate)
        assertEquals(LocalDate.of(2027, 3, 31), yearly.endInclusiveDate)
    }

    @Test
    fun `generateCycleWindows produces reverse chronological labels and month-end safety`() {
        val windows = SpendingSummaryEngine.generateCycleWindows(
            cycleCount = 1,
            cycleUnit = SummaryCycleUnit.MONTH,
            anchorDate = LocalDate.of(2025, 6, 1),
            count = 3,
            today = today,
            zoneId = zone
        )
        assertEquals(3, windows.size)
        assertEquals("Current Period", windows[0].title)
        assertEquals("November 1", windows[1].title)
        assertEquals("October 1", windows[2].title)

        // Month-end anchor Jan 31 must never drift across February
        val endAnchor = SpendingSummaryEngine.computeCurrentPeriodWindow(
            cycleCount = 1,
            cycleUnit = SummaryCycleUnit.MONTH,
            anchorDate = LocalDate.of(2026, 1, 31),
            today = LocalDate.of(2026, 3, 31),
            zoneId = zone
        )
        assertEquals(LocalDate.of(2026, 3, 31), endAnchor.startDate)
        assertEquals(LocalDate.of(2026, 4, 29), endAnchor.endInclusiveDate)
    }

    @Test
    fun `categories are deduplicated case-insensitively and whitespace-normalized`() {
        val cats = listOf(
            cat("c1", "Groceries"),
            cat("c2", "  groceries  "),
            cat("c3", "Dining")
        )
        val txs = listOf(
            tx("t1", "Fresh Mart", 600.0, TransactionType.EXPENSE, "c1", today),
            tx("t2", "Organic Store", 400.0, TransactionType.EXPENSE, "c2", today.minusDays(1)),
            tx("t3", "Cafe", 250.0, TransactionType.EXPENSE, "c3", today.minusDays(2))
        )

        val snap = SpendingSummaryEngine.computeSnapshot(
            transactions = txs,
            categories = cats,
            isAllTime = true,
            cycleCount = 1,
            cycleUnit = SummaryCycleUnit.MONTH,
            anchorDate = LocalDate.of(2025, 6, 1),
            includeSavingsInOutgoing = false,
            includeTransfersInOutgoing = false,
            filter = SummaryFilterState(),
            today = today,
            zoneId = zone
        )

        assertEquals(2, snap.outgoingCategories.size)
        val groceries = snap.outgoingCategories.first()
        assertEquals("groceries", groceries.normalizedKey)
        assertEquals(1000.0, groceries.totalAmount, 0.001)
        assertEquals(2, groceries.txCount)
        assertEquals(80.0, groceries.percentage, 0.01)
    }

    @Test
    fun `savings and transfers respect inclusion toggles in both current and history`() {
        val cats = listOf(
            cat("c_food", "Dining"),
            cat("cat_savings", "Savings"),
            cat("cat_transfer", "Transfers"),
            cat("cat_salary", "Salary", isIncome = true)
        )
        val txs = listOf(
            tx("t1", "Lunch", 500.0, TransactionType.EXPENSE, "c_food", today),
            tx("t2", "SIP", 1500.0, TransactionType.SAVINGS, "cat_savings", today),
            tx("t3", "Card Payment", 2000.0, TransactionType.TRANSFER, "cat_transfer", today),
            tx("t4", "Salary", 10000.0, TransactionType.INCOME, "cat_salary", today)
        )

        val excluded = SpendingSummaryEngine.computeSnapshot(
            transactions = txs,
            categories = cats,
            isAllTime = false,
            cycleCount = 1,
            cycleUnit = SummaryCycleUnit.MONTH,
            anchorDate = LocalDate.of(2025, 6, 1),
            includeSavingsInOutgoing = false,
            includeTransfersInOutgoing = false,
            filter = SummaryFilterState(),
            today = today,
            zoneId = zone
        )
        assertEquals(500.0, excluded.expenseTotal, 0.001)
        assertEquals(9500.0, excluded.netTotal, 0.001)
        assertEquals(500.0, excluded.historyPeriods.first().expenseTotal, 0.001)

        val included = SpendingSummaryEngine.computeSnapshot(
            transactions = txs,
            categories = cats,
            isAllTime = false,
            cycleCount = 1,
            cycleUnit = SummaryCycleUnit.MONTH,
            anchorDate = LocalDate.of(2025, 6, 1),
            includeSavingsInOutgoing = true,
            includeTransfersInOutgoing = true,
            filter = SummaryFilterState(),
            today = today,
            zoneId = zone
        )
        assertEquals(4000.0, included.expenseTotal, 0.001)
        assertEquals(6000.0, included.netTotal, 0.001)
        assertEquals(4000.0, included.historyPeriods.first().expenseTotal, 0.001)
    }

    @Test
    fun `formatSharePercentage displays less than 1 percent cleanly`() {
        assertEquals("< 1% of outgoing", SpendingSummaryEngine.formatSharePercentage(0.42, "outgoing"))
        assertEquals("0% of outgoing", SpendingSummaryEngine.formatSharePercentage(0.0, "outgoing"))
        assertEquals("32% of outgoing", SpendingSummaryEngine.formatSharePercentage(32.2, "outgoing"))
        assertEquals("1% of incoming", SpendingSummaryEngine.formatSharePercentage(1.0, "incoming"))
    }

    @Test
    fun `multi-filter, history pagination, and cumulative balance series integrity`() {
        val cats = listOf(
            cat("c_groc", "Groceries"),
            cat("c_sal", "Salary", isIncome = true)
        )
        val txs = listOf(
            tx("t1", "Salary Dec", 50000.0, TransactionType.INCOME, "c_sal", LocalDate.of(2026, 12, 1), "acc_1"),
            tx("t2", "Big Basket", 3000.0, TransactionType.EXPENSE, "c_groc", LocalDate.of(2026, 12, 5), "acc_1"),
            tx("t3", "Cash Snacks", 500.0, TransactionType.EXPENSE, "c_groc", LocalDate.of(2026, 12, 8), "acc_2"),
            tx("t4", "Old Expense", 1000.0, TransactionType.EXPENSE, "c_groc", LocalDate.of(2026, 5, 10), "acc_1")
        )

        val snap = SpendingSummaryEngine.computeSnapshot(
            transactions = txs,
            categories = cats,
            isAllTime = true,
            cycleCount = 1,
            cycleUnit = SummaryCycleUnit.MONTH,
            anchorDate = LocalDate.of(2025, 6, 1),
            includeSavingsInOutgoing = false,
            includeTransfersInOutgoing = false,
            filter = SummaryFilterState(
                selectedAccountIds = setOf("acc_1"),
                searchQuery = ""
            ),
            historyLimit = 6,
            today = today,
            zoneId = zone
        )

        assertEquals(50000.0, snap.incomeTotal, 0.001)
        assertEquals(4000.0, snap.expenseTotal, 0.001)
        assertEquals(46000.0, snap.netTotal, 0.001)
        assertEquals(46000.0, snap.balanceSeries.last().value, 0.001)
        assertTrue(snap.hasMoreHistory)

        val snapMore = SpendingSummaryEngine.computeSnapshot(
            transactions = txs,
            categories = cats,
            isAllTime = true,
            cycleCount = 1,
            cycleUnit = SummaryCycleUnit.MONTH,
            anchorDate = LocalDate.of(2025, 6, 1),
            includeSavingsInOutgoing = false,
            includeTransfersInOutgoing = false,
            filter = SummaryFilterState(selectedAccountIds = setOf("acc_1")),
            historyLimit = 12,
            today = today,
            zoneId = zone
        )
        assertFalse(snapMore.hasMoreHistory)

        // quickTypeFilter preserves both Expense & Income summary totals while scoping netTotal/series
        val expOnly = SpendingSummaryEngine.computeSnapshot(
            transactions = txs,
            categories = cats,
            isAllTime = true,
            cycleCount = 1,
            cycleUnit = SummaryCycleUnit.MONTH,
            anchorDate = LocalDate.of(2025, 6, 1),
            includeSavingsInOutgoing = false,
            includeTransfersInOutgoing = false,
            filter = SummaryFilterState(
                selectedAccountIds = setOf("acc_1"),
                quickTypeFilter = SummaryQuickTypeFilter.EXPENSE_ONLY
            ),
            today = today,
            zoneId = zone
        )
        assertEquals(50000.0, expOnly.incomeTotal, 0.001)
        assertEquals(4000.0, expOnly.expenseTotal, 0.001)
        assertEquals(-4000.0, expOnly.netTotal, 0.001)
        assertEquals(-4000.0, expOnly.balanceSeries.last().value, 0.001)
    }

    @Test
    fun `multi-year all-time balance series uses month-year axis labels`() {
        val cats = listOf(cat("c_groc", "Groceries"), cat("c_sal", "Salary", isIncome = true))
        val txs = listOf(
            tx("t1", "Initial Salary", 25000.0, TransactionType.INCOME, "c_sal", LocalDate.of(2025, 6, 1)),
            tx("t2", "Mid Expense", 5000.0, TransactionType.EXPENSE, "c_groc", LocalDate.of(2026, 2, 15)),
            tx("t3", "Recent Expense", 3000.0, TransactionType.EXPENSE, "c_groc", LocalDate.of(2026, 12, 20))
        )

        val snap = SpendingSummaryEngine.computeSnapshot(
            transactions = txs,
            categories = cats,
            isAllTime = true,
            cycleCount = 1,
            cycleUnit = SummaryCycleUnit.MONTH,
            anchorDate = LocalDate.of(2025, 6, 1),
            includeSavingsInOutgoing = false,
            includeTransfersInOutgoing = false,
            filter = SummaryFilterState(),
            today = today,
            zoneId = zone
        )

        assertEquals("Jun '25", snap.balanceSeries.first().axisLabel)
        assertEquals("Dec '26", snap.balanceSeries.last().axisLabel)
    }

    @Test
    fun `search query matches account name in addition to title notes and category`() {
        val cats = listOf(cat("c_groc", "Groceries"))
        val accounts = listOf(
            AccountEntity(
                id = "acc_hdfc",
                name = "HDFC Savings",
                institution = "HDFC",
                accountType = "SAVINGS",
                initialBalance = 0.0,
                currentBalance = 0.0,
                colorHex = 0xFF8EC18BL,
                isDefault = true,
                updatedAt = 0L
            ),
            AccountEntity(
                id = "acc_cash",
                name = "Cash Wallet",
                institution = "Cash",
                accountType = "UPI_CASH",
                initialBalance = 0.0,
                currentBalance = 0.0,
                colorHex = 0xFFF6D096L,
                isDefault = false,
                updatedAt = 0L
            )
        )
        val txs = listOf(
            tx("t1", "Fresh Mart", 800.0, TransactionType.EXPENSE, "c_groc", today, accountId = "acc_hdfc"),
            tx("t2", "Tea Stall", 120.0, TransactionType.EXPENSE, "c_groc", today, accountId = "acc_cash")
        )

        val snap = SpendingSummaryEngine.computeSnapshot(
            transactions = txs,
            categories = cats,
            isAllTime = true,
            cycleCount = 1,
            cycleUnit = SummaryCycleUnit.MONTH,
            anchorDate = LocalDate.of(2025, 6, 1),
            includeSavingsInOutgoing = false,
            includeTransfersInOutgoing = false,
            filter = SummaryFilterState(searchQuery = "hdfc"),
            today = today,
            zoneId = zone,
            accounts = accounts
        )

        assertEquals(1, snap.expenseCount)
        assertEquals(800.0, snap.expenseTotal, 0.001)
        assertEquals("Fresh Mart", snap.filteredTransactions.single().title)
    }
}
