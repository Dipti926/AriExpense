package com.ariexpense.app.ui.state

import com.ariexpense.app.data.local.LoanEntity
import com.ariexpense.app.data.local.ScheduledTransactionEntity
import com.ariexpense.app.data.local.SubscriptionEntity
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.LoanCategory
import com.ariexpense.app.data.model.LoanDirection
import com.ariexpense.app.data.model.RecurrenceFrequency
import com.ariexpense.app.data.model.SubscriptionBillingCycle
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.settings.DateFormatStyle
import com.ariexpense.app.data.settings.FirstWeekday
import com.ariexpense.app.util.DateUtils
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class CalendarDaySummary(
    val date: LocalDate,
    val isCurrentMonth: Boolean,
    val income: Double,
    val expense: Double,
    val transactionCount: Int
) {
    val net: Double get() = income - expense
    val hasIncome: Boolean get() = income > 0.0
    val hasExpense: Boolean get() = expense > 0.0
}

data class CalendarMonthGrid(
    val yearMonth: YearMonth,
    val weekdayHeaders: List<DayOfWeek>,
    val days: List<CalendarDaySummary>,
    val totalIncome: Double,
    val totalExpense: Double
) {
    val totalNet: Double get() = totalIncome - totalExpense
}

/**
 * Resolves the user's [FirstWeekday] setting into a concrete [DayOfWeek].
 */
fun resolveFirstDayOfWeek(firstWeekday: FirstWeekday): DayOfWeek = when (firstWeekday) {
    FirstWeekday.DEFAULT, FirstWeekday.MONDAY -> DayOfWeek.MONDAY
    FirstWeekday.SUNDAY -> DayOfWeek.SUNDAY
    FirstWeekday.SATURDAY -> DayOfWeek.SATURDAY
}

/**
 * Pure, testable calendar month builder for the Calendar screen.
 * Respects [firstWeekday], account filtering, and live text search.
 */
fun buildCalendarMonthGrid(
    yearMonth: YearMonth,
    transactions: List<TransactionEntity>,
    firstWeekday: FirstWeekday = FirstWeekday.MONDAY,
    searchQuery: String = "",
    accountFilterId: String? = null,
    zoneId: ZoneId = ZoneId.systemDefault()
): CalendarMonthGrid {
    val startDayOfWeek = resolveFirstDayOfWeek(firstWeekday)
    val weekdayHeaders = (0..6).map { startDayOfWeek.plus(it.toLong()) }

    val trimmedQuery = searchQuery.trim().lowercase(Locale.ENGLISH)
    val filteredTxs = transactions.filter { tx ->
        !tx.isDeleted &&
            (accountFilterId == null || tx.accountId == accountFilterId || tx.toAccountId == accountFilterId) &&
            (trimmedQuery.isEmpty() ||
                tx.title.lowercase(Locale.ENGLISH).contains(trimmedQuery) ||
                tx.notes.lowercase(Locale.ENGLISH).contains(trimmedQuery))
    }

    val txByDate = filteredTxs.groupBy { DateUtils.toLocalDate(it.timestamp, zoneId) }

    val firstOfMonth = yearMonth.atDay(1)
    val leadingOffset = ((firstOfMonth.dayOfWeek.value - startDayOfWeek.value) + 7) % 7
    val totalDaysInMonth = yearMonth.lengthOfMonth()
    val totalCells = ((leadingOffset + totalDaysInMonth + 6) / 7) * 7
    val gridStart = firstOfMonth.minusDays(leadingOffset.toLong())

    var monthIncome = 0.0
    var monthExpense = 0.0
    val days = (0 until totalCells).map { offset ->
        val date = gridStart.plusDays(offset.toLong())
        val isCurrentMonth = YearMonth.from(date) == yearMonth
        val dayTxs = txByDate[date].orEmpty()
        var dayInc = 0.0
        var dayExp = 0.0
        dayTxs.forEach { tx ->
            when (tx.type) {
                TransactionType.INCOME.name -> dayInc += tx.amount
                TransactionType.EXPENSE.name -> dayExp += tx.amount
            }
        }
        if (isCurrentMonth) {
            monthIncome += dayInc
            monthExpense += dayExp
        }
        CalendarDaySummary(
            date = date,
            isCurrentMonth = isCurrentMonth,
            income = dayInc,
            expense = dayExp,
            transactionCount = dayTxs.size
        )
    }

    return CalendarMonthGrid(
        yearMonth = yearMonth,
        weekdayHeaders = weekdayHeaders,
        days = days,
        totalIncome = monthIncome,
        totalExpense = monthExpense
    )
}

enum class SubscriptionPeriodMode(val label: String, val caption: String) {
    MONTHLY("Monthly", "Monthly subscriptions"),
    YEARLY("Yearly", "Yearly subscriptions"),
    TOTAL("Total", "Total subscriptions")
}

/**
 * Normalizes active subscription amounts to Monthly, Yearly, or raw Total.
 */
fun computeSubscriptionTotal(
    subscriptions: List<SubscriptionEntity>,
    mode: SubscriptionPeriodMode
): Double {
    val active = subscriptions.filter { !it.isDeleted && it.isActive }
    return when (mode) {
        SubscriptionPeriodMode.MONTHLY -> active.sumOf { sub ->
            val cycle = runCatching { SubscriptionBillingCycle.valueOf(sub.billingCycle) }
                .getOrDefault(SubscriptionBillingCycle.MONTHLY)
            sub.amount * cycle.monthlyMultiplier
        }
        SubscriptionPeriodMode.YEARLY -> active.sumOf { sub ->
            val cycle = runCatching { SubscriptionBillingCycle.valueOf(sub.billingCycle) }
                .getOrDefault(SubscriptionBillingCycle.MONTHLY)
            sub.amount * cycle.monthlyMultiplier * 12.0
        }
        SubscriptionPeriodMode.TOTAL -> active.sumOf { it.amount }
    }
}

enum class ScheduledFilterMode(val label: String) {
    ALL("All"),
    UPCOMING("Upcoming"),
    OVERDUE("Overdue")
}

fun computeScheduledTotal(
    scheduled: List<ScheduledTransactionEntity>,
    mode: SubscriptionPeriodMode
): Double {
    val active = scheduled.filter { !it.isDeleted && it.isActive }
    fun monthlyFactor(recurrence: String): Double = when (recurrence) {
        RecurrenceFrequency.DAILY.name -> 30.0
        RecurrenceFrequency.WEEKLY.name -> 52.0 / 12.0
        RecurrenceFrequency.MONTHLY.name -> 1.0
        RecurrenceFrequency.YEARLY.name -> 1.0 / 12.0
        else -> 1.0
    }
    return when (mode) {
        SubscriptionPeriodMode.MONTHLY -> active.sumOf { it.amount * monthlyFactor(it.recurrence) }
        SubscriptionPeriodMode.YEARLY -> active.sumOf { it.amount * monthlyFactor(it.recurrence) * 12.0 }
        SubscriptionPeriodMode.TOTAL -> active.sumOf { it.amount }
    }
}

fun filterScheduled(
    scheduled: List<ScheduledTransactionEntity>,
    filter: ScheduledFilterMode,
    searchQuery: String,
    nowMillis: Long
): List<ScheduledTransactionEntity> {
    val query = searchQuery.trim().lowercase(Locale.ENGLISH)
    return scheduled
        .filter { !it.isDeleted }
        .filter { item ->
            when (filter) {
                ScheduledFilterMode.ALL -> true
                ScheduledFilterMode.UPCOMING -> item.isActive && item.nextDueAt >= nowMillis
                ScheduledFilterMode.OVERDUE -> item.isActive && item.nextDueAt < nowMillis
            }
        }
        .filter { item ->
            query.isEmpty() ||
                item.title.lowercase(Locale.ENGLISH).contains(query) ||
                item.notes.lowercase(Locale.ENGLISH).contains(query)
        }
        .sortedWith(compareByDescending<ScheduledTransactionEntity> { it.isActive }.thenBy { it.nextDueAt })
}

enum class LoanFilterMode(val label: String) {
    ALL("All"),
    LENT("Lent"),
    BORROWED("Borrowed")
}

data class LoanSummaryResult(
    val netOutstanding: Double,
    val totalCount: Int,
    val filteredLoans: List<LoanEntity>
)

/**
 * Computes net outstanding balance (Lent remaining - Borrowed remaining) for the selected category
 * and filters rows by direction and search query.
 */
fun computeLoansNetAndFilter(
    loans: List<LoanEntity>,
    category: LoanCategory,
    filter: LoanFilterMode,
    searchQuery: String
): LoanSummaryResult {
    val query = searchQuery.trim().lowercase(Locale.ENGLISH)
    val inCategory = loans.filter { !it.isDeleted && it.loanCategory == category.name }
    val net = inCategory.filterNot { it.isSettled }.sumOf { loan ->
        val remaining = (loan.principalAmount - loan.paidAmount).coerceAtLeast(0.0)
        if (loan.direction == LoanDirection.LENT.name) remaining else -remaining
    }
    val filtered = inCategory
        .filter { loan ->
            when (filter) {
                LoanFilterMode.ALL -> true
                LoanFilterMode.LENT -> loan.direction == LoanDirection.LENT.name
                LoanFilterMode.BORROWED -> loan.direction == LoanDirection.BORROWED.name
            }
        }
        .filter { loan ->
            query.isEmpty() ||
                loan.title.lowercase(Locale.ENGLISH).contains(query) ||
                loan.personOrLender.lowercase(Locale.ENGLISH).contains(query) ||
                loan.notes.lowercase(Locale.ENGLISH).contains(query)
        }
    return LoanSummaryResult(
        netOutstanding = net,
        totalCount = inCategory.size,
        filteredLoans = filtered
    )
}

/**
 * Formats an Activity Log header such as "Monday, December 28 • Modified 1 day ago".
 */
fun formatRelativeModifiedHeader(
    modifiedAtMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
    dateFormatStyle: DateFormatStyle = DateFormatStyle.RELATIVE_LONG,
    zoneId: ZoneId = ZoneId.systemDefault()
): String {
    val modDate = Instant.ofEpochMilli(modifiedAtMillis).atZone(zoneId).toLocalDate()
    val nowDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
    val dateLabel = when (dateFormatStyle) {
        DateFormatStyle.RELATIVE_LONG -> modDate.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH))
        DateFormatStyle.DAY_MONTH_YEAR -> modDate.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH))
        DateFormatStyle.SLASH_DMY -> modDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH))
        DateFormatStyle.ISO_YMD -> modDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH))
    }
    val minutesAgo = ((nowMillis - modifiedAtMillis) / 60_000L).coerceAtLeast(0L)
    val daysAgo = ChronoUnit.DAYS.between(modDate, nowDate).coerceAtLeast(0L)
    val relative = when {
        minutesAgo < 1L -> "Modified just now"
        minutesAgo < 60L -> "Modified ${minutesAgo}m ago"
        daysAgo == 0L -> "Modified ${minutesAgo / 60L}h ago"
        daysAgo == 1L -> "Modified 1 day ago"
        daysAgo < 30L -> "Modified $daysAgo days ago"
        else -> "Modified on ${modDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))}"
    }
    return "$dateLabel • $relative"
}
