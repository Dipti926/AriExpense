package com.ariexpense.app.ui.state

import com.ariexpense.app.data.local.LoanEntity
import com.ariexpense.app.data.local.ScheduledTransactionEntity
import com.ariexpense.app.data.local.SubscriptionEntity
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.CloudSyncSnapshot
import com.ariexpense.app.data.model.LoanCategory
import com.ariexpense.app.data.model.LoanDirection
import com.ariexpense.app.data.model.RecurrenceFrequency
import com.ariexpense.app.data.model.SubscriptionBillingCycle
import com.ariexpense.app.data.model.SyncGoalDto
import com.ariexpense.app.data.model.SyncLoanDto
import com.ariexpense.app.data.model.SyncSubscriptionDto
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.settings.FirstWeekday
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class MoreFeaturesEngineTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    private fun tx(
        id: String,
        title: String,
        amount: Double,
        type: TransactionType,
        date: LocalDate,
        accountId: String = "acc_1"
    ): TransactionEntity {
        val ms = date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        return TransactionEntity(
            id = id,
            title = title,
            amount = amount,
            type = type.name,
            categoryId = "cat_1",
            accountId = accountId,
            timestamp = ms,
            createdAt = ms,
            updatedAt = ms
        )
    }

    @Test
    fun calendarMonthGrid_respectsFirstWeekdayAndFilters() {
        val ym = YearMonth.of(2026, 12)
        val txs = listOf(
            tx("t1", "Salary", 50000.0, TransactionType.INCOME, LocalDate.of(2026, 12, 1), "acc_hdfc"),
            tx("t2", "Groceries", 1200.0, TransactionType.EXPENSE, LocalDate.of(2026, 12, 1), "acc_hdfc"),
            tx("t3", "Cash Tea", 50.0, TransactionType.EXPENSE, LocalDate.of(2026, 12, 2), "acc_cash")
        )

        val sundayGrid = buildCalendarMonthGrid(ym, txs, FirstWeekday.SUNDAY, zoneId = zone)
        assertEquals(DayOfWeek.SUNDAY, sundayGrid.weekdayHeaders.first())
        assertEquals(50000.0, sundayGrid.totalIncome, 0.01)
        assertEquals(1250.0, sundayGrid.totalExpense, 0.01)
        assertEquals(48750.0, sundayGrid.totalNet, 0.01)
        assertEquals(0, sundayGrid.days.size % 7)

        val hdfcGrid = buildCalendarMonthGrid(ym, txs, FirstWeekday.MONDAY, accountFilterId = "acc_hdfc", zoneId = zone)
        assertEquals(DayOfWeek.MONDAY, hdfcGrid.weekdayHeaders.first())
        assertEquals(1200.0, hdfcGrid.totalExpense, 0.01)

        val searchGrid = buildCalendarMonthGrid(ym, txs, FirstWeekday.MONDAY, searchQuery = "tea", zoneId = zone)
        assertEquals(0.0, searchGrid.totalIncome, 0.01)
        assertEquals(50.0, searchGrid.totalExpense, 0.01)
    }

    @Test
    fun subscriptionsTotal_normalizesAcrossBillingCycles() {
        val now = 1_700_000_000_000L
        val subs = listOf(
            SubscriptionEntity("s1", "Netflix", 649.0, "cat", "acc", SubscriptionBillingCycle.MONTHLY.name, now, isActive = true),
            SubscriptionEntity("s2", "Prime", 1200.0, "cat", "acc", SubscriptionBillingCycle.YEARLY.name, now, isActive = true),
            SubscriptionEntity("s3", "Cloud", 300.0, "cat", "acc", SubscriptionBillingCycle.QUARTERLY.name, now, isActive = true),
            SubscriptionEntity("s4", "Paused", 999.0, "cat", "acc", SubscriptionBillingCycle.MONTHLY.name, now, isActive = false)
        )

        // Monthly: 649 + (1200/12 = 100) + (300/3 = 100) = 849
        assertEquals(849.0, computeSubscriptionTotal(subs, SubscriptionPeriodMode.MONTHLY), 0.01)
        assertEquals(849.0 * 12.0, computeSubscriptionTotal(subs, SubscriptionPeriodMode.YEARLY), 0.01)
        assertEquals(2149.0, computeSubscriptionTotal(subs, SubscriptionPeriodMode.TOTAL), 0.01)
    }

    @Test
    fun scheduledFiltersAndTotals_workCorrectly() {
        val now = 1_700_000_000_000L
        val items = listOf(
            ScheduledTransactionEntity("sc1", "Rent", 15000.0, "EXPENSE", "c", "a", null, now - 86_400_000L, RecurrenceFrequency.MONTHLY.name, isActive = true),
            ScheduledTransactionEntity("sc2", "Annual Insurance", 12000.0, "EXPENSE", "c", "a", null, now + 86_400_000L, RecurrenceFrequency.YEARLY.name, isActive = true),
            ScheduledTransactionEntity("sc3", "Old Bill", 500.0, "EXPENSE", "c", "a", null, now - 10_000L, RecurrenceFrequency.ONCE.name, isActive = false)
        )

        assertEquals(16000.0, computeScheduledTotal(items, SubscriptionPeriodMode.MONTHLY), 0.01)
        assertEquals(1, filterScheduled(items, ScheduledFilterMode.OVERDUE, "", now).size)
        assertEquals(1, filterScheduled(items, ScheduledFilterMode.UPCOMING, "", now).size)
        assertEquals(1, filterScheduled(items, ScheduledFilterMode.ALL, "insurance", now).size)
    }

    @Test
    fun loansNetAndFilter_computesLentMinusBorrowed() {
        val now = 1_700_000_000_000L
        val loans = listOf(
            LoanEntity("l1", "Friend Cash", "Amit", LoanCategory.ONE_TIME.name, LoanDirection.LENT.name, 5000.0, 2000.0, startDate = now),
            LoanEntity("l2", "Split Bill", "Riya", LoanCategory.ONE_TIME.name, LoanDirection.BORROWED.name, 1000.0, 0.0, startDate = now),
            LoanEntity("l3", "Car EMI", "HDFC", LoanCategory.LONG_TERM.name, LoanDirection.BORROWED.name, 500000.0, 100000.0, startDate = now),
            LoanEntity("l4", "Settled", "Dev", LoanCategory.ONE_TIME.name, LoanDirection.LENT.name, 3000.0, 3000.0, startDate = now, isSettled = true)
        )

        val oneTime = computeLoansNetAndFilter(loans, LoanCategory.ONE_TIME, LoanFilterMode.ALL, "")
        // Net: (5000-2000) - (1000-0) = 2000
        assertEquals(2000.0, oneTime.netOutstanding, 0.01)
        assertEquals(3, oneTime.totalCount)

        val lentOnly = computeLoansNetAndFilter(loans, LoanCategory.ONE_TIME, LoanFilterMode.LENT, "amit")
        assertEquals(1, lentOnly.filteredLoans.size)
        assertEquals("l1", lentOnly.filteredLoans.first().id)
    }

    @Test
    fun cloudSyncSnapshot_v3RoundTripAndV2BackwardCompatibility() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

        // v2 legacy JSON without subscriptions/goals/loans/sortOrder/createdAt
        val legacyV2Json = """
            {
              "schemaVersion": 2,
              "appName": "AriExpense",
              "exportedAt": 1700000000000,
              "accounts": [
                {"id":"a1","name":"HDFC","institution":"HDFC","accountType":"SAVINGS","initialBalance":1000.0,"currentBalance":1000.0,"colorHex":123,"isDefault":true,"updatedAt":1}
              ]
            }
        """.trimIndent()
        val parsedV2 = json.decodeFromString<CloudSyncSnapshot>(legacyV2Json)
        assertEquals(0, parsedV2.accounts.first().sortOrder)
        assertTrue(parsedV2.subscriptions.isEmpty())
        assertTrue(parsedV2.goals.isEmpty())
        assertTrue(parsedV2.loans.isEmpty())

        // v3 full round-trip
        val v3 = CloudSyncSnapshot(
            schemaVersion = 3,
            subscriptions = listOf(SyncSubscriptionDto("s1", "Spotify", 119.0, "c", "a1", "MONTHLY", 100L, updatedAt = 2L)),
            goals = listOf(SyncGoalDto("g1", "Trip", 50000.0, 5000.0, updatedAt = 3L)),
            loans = listOf(SyncLoanDto("l1", "Bike", "SBI", "LONG_TERM", "BORROWED", 100000.0, 20000.0, startDate = 5L, updatedAt = 4L))
        )
        val encoded = json.encodeToString(v3)
        val decoded = json.decodeFromString<CloudSyncSnapshot>(encoded)
        assertEquals(3, decoded.schemaVersion)
        assertEquals("Spotify", decoded.subscriptions.first().title)
        assertEquals("Trip", decoded.goals.first().name)
        assertEquals("Bike", decoded.loans.first().title)
    }
}
