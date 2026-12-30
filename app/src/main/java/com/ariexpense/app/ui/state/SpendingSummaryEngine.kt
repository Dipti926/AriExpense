package com.ariexpense.app.ui.state

import com.ariexpense.app.data.local.AccountEntity
import com.ariexpense.app.data.local.CategoryEntity
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.model.normalizeCategoryName
import com.ariexpense.app.data.settings.SummaryCycleUnit
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

enum class SummaryQuickTypeFilter {
    ALL,
    EXPENSE_ONLY,
    INCOME_ONLY
}

data class SummaryPeriodWindow(
    val startMillis: Long,
    val endMillisExclusive: Long,
    val startDate: LocalDate,
    val endInclusiveDate: LocalDate,
    val title: String,
    val shortRangeLabel: String,
    val isCurrent: Boolean,
    val isAllTime: Boolean = false
)

data class SummaryChartPoint(
    val epochMillis: Long,
    val axisLabel: String,
    val value: Double,
    val periodDelta: Double
)

data class SummaryCategoryBreakdown(
    val normalizedKey: String,
    val categoryId: String,
    val categoryIds: Set<String>,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val totalAmount: Double,
    val percentage: Double,
    val txCount: Int,
    val transactions: List<TransactionEntity>
)

data class HistoricalPeriodSummary(
    val window: SummaryPeriodWindow,
    val netTotal: Double,
    val expenseTotal: Double,
    val incomeTotal: Double,
    val txCount: Int
)

data class SummaryFilterState(
    val searchQuery: String = "",
    val selectedAccountIds: Set<String> = emptySet(),
    val selectedCategoryKeys: Set<String> = emptySet(),
    val selectedTypes: Set<TransactionType> = emptySet(),
    val customStartMillis: Long? = null,
    val customEndMillisExclusive: Long? = null,
    val quickTypeFilter: SummaryQuickTypeFilter = SummaryQuickTypeFilter.ALL
) {
    val activeFilterCount: Int
        get() {
            var count = 0
            if (selectedAccountIds.isNotEmpty()) count++
            if (selectedCategoryKeys.isNotEmpty()) count++
            if (selectedTypes.isNotEmpty()) count++
            if (customStartMillis != null || customEndMillisExclusive != null) count++
            return count
        }
}

data class SpendingSummarySnapshot(
    val activeWindow: SummaryPeriodWindow?,
    val netTotal: Double,
    val totalTransactionCount: Int,
    val expenseTotal: Double,
    val expenseCount: Int,
    val incomeTotal: Double,
    val incomeCount: Int,
    val balanceSeries: List<SummaryChartPoint>,
    val outgoingCategories: List<SummaryCategoryBreakdown>,
    val incomingCategories: List<SummaryCategoryBreakdown>,
    val filteredTransactions: List<TransactionEntity>,
    val historyPeriods: List<HistoricalPeriodSummary>,
    val hasMoreHistory: Boolean
)

/**
 * Pure, timezone-aware analytics engine backing the All Spending Summary feature.
 * Performs exact cycle arithmetic from an anchor date, deduplicates categories
 * case-insensitively, and respects user toggles for Savings and Transfers.
 */
object SpendingSummaryEngine {
    private const val MAX_CHART_POINTS = 72
    private val monthDayFmt = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
    private val shortMonthYearFmt = DateTimeFormatter.ofPattern("MMM ''yy", Locale.ENGLISH)
    private val monthDayYearFmt = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)
    private val fullMonthDayFmt = DateTimeFormatter.ofPattern("MMMM d", Locale.ENGLISH)
    private val fullMonthDayYearFmt = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH)

    fun advanceCycleDate(
        anchor: LocalDate,
        unit: SummaryCycleUnit,
        steps: Long
    ): LocalDate {
        return when (unit) {
            SummaryCycleUnit.DAY -> anchor.plusDays(steps)
            SummaryCycleUnit.WEEK -> anchor.plusWeeks(steps)
            SummaryCycleUnit.MONTH -> anchor.plusMonths(steps)
            SummaryCycleUnit.YEAR -> anchor.plusYears(steps)
        }
    }

    /**
     * Finds the exact integer cycle index k relative to [anchorDate] such that
     * advanceCycleDate(anchorDate, cycleUnit, k * safeCount) <= today < nextStart.
     */
    private fun currentCycleIndex(
        cycleCount: Int,
        cycleUnit: SummaryCycleUnit,
        anchorDate: LocalDate,
        today: LocalDate
    ): Long {
        val safeCount = cycleCount.coerceIn(1, 12).toLong()
        var k: Long = when (cycleUnit) {
            SummaryCycleUnit.DAY -> {
                Math.floorDiv(ChronoUnit.DAYS.between(anchorDate, today), safeCount)
            }
            SummaryCycleUnit.WEEK -> {
                Math.floorDiv(ChronoUnit.DAYS.between(anchorDate, today), safeCount * 7L)
            }
            SummaryCycleUnit.MONTH -> {
                val approxMonths = ChronoUnit.MONTHS.between(anchorDate, today)
                Math.floorDiv(approxMonths, safeCount)
            }
            SummaryCycleUnit.YEAR -> {
                val approxYears = ChronoUnit.YEARS.between(anchorDate, today)
                Math.floorDiv(approxYears, safeCount)
            }
        }
        // Fine-tune boundary for calendar-length edge cases (e.g. month-end anchors, leap years)
        while (!advanceCycleDate(anchorDate, cycleUnit, (k + 1L) * safeCount).isAfter(today)) {
            k++
        }
        while (advanceCycleDate(anchorDate, cycleUnit, k * safeCount).isAfter(today)) {
            k--
        }
        return k
    }

    fun formatShortRangeLabel(
        startDate: LocalDate,
        endInclusiveDate: LocalDate,
        referenceYear: Int
    ): String {
        if (startDate == endInclusiveDate) {
            return if (startDate.year == referenceYear) startDate.format(monthDayFmt)
            else startDate.format(monthDayYearFmt)
        }
        val showStartYear = startDate.year != endInclusiveDate.year || startDate.year != referenceYear
        val showEndYear = endInclusiveDate.year != referenceYear
        val startStr = if (showStartYear) startDate.format(monthDayYearFmt) else startDate.format(monthDayFmt)
        val endStr = if (showEndYear) endInclusiveDate.format(monthDayYearFmt) else endInclusiveDate.format(monthDayFmt)
        return "$startStr – $endStr"
    }

    private fun buildWindow(
        startDate: LocalDate,
        endExclusiveDate: LocalDate,
        isCurrent: Boolean,
        cycleCount: Int,
        cycleUnit: SummaryCycleUnit,
        today: LocalDate,
        zoneId: ZoneId
    ): SummaryPeriodWindow {
        val endInclusiveDate = if (endExclusiveDate.isAfter(startDate)) {
            endExclusiveDate.minusDays(1)
        } else {
            startDate
        }
        val startMillis = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMillisExclusive = endExclusiveDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val shortRange = formatShortRangeLabel(startDate, endInclusiveDate, today.year)
        val title = if (isCurrent) {
            "Current Period"
        } else if (cycleUnit == SummaryCycleUnit.MONTH && cycleCount == 1) {
            if (startDate.year == today.year) startDate.format(fullMonthDayFmt)
            else startDate.format(fullMonthDayYearFmt)
        } else if (cycleUnit == SummaryCycleUnit.YEAR && cycleCount == 1) {
            if (startDate.monthValue == 1 && startDate.dayOfMonth == 1) {
                startDate.year.toString()
            } else {
                shortRange
            }
        } else {
            shortRange
        }
        return SummaryPeriodWindow(
            startMillis = startMillis,
            endMillisExclusive = endMillisExclusive,
            startDate = startDate,
            endInclusiveDate = endInclusiveDate,
            title = title,
            shortRangeLabel = shortRange,
            isCurrent = isCurrent,
            isAllTime = false
        )
    }

    fun computeCurrentPeriodWindow(
        cycleCount: Int,
        cycleUnit: SummaryCycleUnit,
        anchorDate: LocalDate,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): SummaryPeriodWindow {
        val safeCount = cycleCount.coerceIn(1, 12)
        val k = currentCycleIndex(safeCount, cycleUnit, anchorDate, today)
        val start = advanceCycleDate(anchorDate, cycleUnit, k * safeCount.toLong())
        val endExclusive = advanceCycleDate(anchorDate, cycleUnit, (k + 1L) * safeCount.toLong())
        return buildWindow(
            startDate = start,
            endExclusiveDate = endExclusive,
            isCurrent = true,
            cycleCount = safeCount,
            cycleUnit = cycleUnit,
            today = today,
            zoneId = zoneId
        )
    }

    fun generateCycleWindows(
        cycleCount: Int,
        cycleUnit: SummaryCycleUnit,
        anchorDate: LocalDate,
        count: Int,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<SummaryPeriodWindow> {
        if (count <= 0) return emptyList()
        val safeCount = cycleCount.coerceIn(1, 12)
        val currentK = currentCycleIndex(safeCount, cycleUnit, anchorDate, today)
        val windows = mutableListOf<SummaryPeriodWindow>()
        for (offset in 0 until count) {
            val k = currentK - offset.toLong()
            val start = advanceCycleDate(anchorDate, cycleUnit, k * safeCount.toLong())
            val endExclusive = advanceCycleDate(anchorDate, cycleUnit, (k + 1L) * safeCount.toLong())
            windows.add(
                buildWindow(
                    startDate = start,
                    endExclusiveDate = endExclusive,
                    isCurrent = offset == 0,
                    cycleCount = safeCount,
                    cycleUnit = cycleUnit,
                    today = today,
                    zoneId = zoneId
                )
            )
        }
        return windows
    }

    fun formatSharePercentage(percentage: Double, directionLabel: String): String {
        val safePct = percentage.coerceAtLeast(0.0)
        return when {
            safePct > 0.0 && safePct < 1.0 -> "< 1% of $directionLabel"
            else -> "${safePct.roundToInt()}% of $directionLabel"
        }
    }

    fun isSavingsEntry(tx: TransactionEntity, category: CategoryEntity?): Boolean {
        if (tx.type == TransactionType.SAVINGS.name) return true
        if (tx.categoryId == "cat_savings") return true
        val norm = category?.name?.let(::normalizeCategoryName) ?: return false
        return norm == "savings" ||
            norm == "saving" ||
            norm.startsWith("savings ") ||
            norm.endsWith(" savings")
    }

    fun isTransferEntry(tx: TransactionEntity, category: CategoryEntity?): Boolean {
        if (tx.type == TransactionType.TRANSFER.name) return true
        if (tx.categoryId == "cat_transfer") return true
        val norm = category?.name?.let(::normalizeCategoryName) ?: return false
        return norm == "transfer" ||
            norm == "transfers" ||
            norm == "balance correction"
    }

    fun isOutgoingEntry(
        tx: TransactionEntity,
        category: CategoryEntity?,
        includeSavings: Boolean,
        includeTransfers: Boolean
    ): Boolean {
        val isSavings = isSavingsEntry(tx, category)
        if (isSavings) return includeSavings
        val isTransfer = isTransferEntry(tx, category)
        if (isTransfer) return includeTransfers
        return tx.type == TransactionType.EXPENSE.name
    }

    fun isIncomingEntry(tx: TransactionEntity, category: CategoryEntity?): Boolean {
        return tx.type == TransactionType.INCOME.name
    }

    fun buildDeduplicatedCategoryOptions(categories: List<CategoryEntity>): List<SummaryCategoryOption> {
        return categories
            .groupBy { normalizeCategoryName(it.name) }
            .entries
            .map { (key, group) ->
                val primary = group.first()
                SummaryCategoryOption(
                    normalizedKey = key,
                    name = primary.name.trim(),
                    iconKey = primary.iconKey,
                    colorHex = primary.colorHex,
                    isIncome = primary.isIncome
                )
            }
            .sortedBy { it.name.lowercase(Locale.ENGLISH) }
    }

    fun computeSnapshot(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        isAllTime: Boolean,
        cycleCount: Int,
        cycleUnit: SummaryCycleUnit,
        anchorDate: LocalDate,
        includeSavingsInOutgoing: Boolean,
        includeTransfersInOutgoing: Boolean,
        filter: SummaryFilterState,
        focusedPeriodOverride: SummaryPeriodWindow? = null,
        historyLimit: Int = 6,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        accounts: List<AccountEntity> = emptyList()
    ): SpendingSummarySnapshot {
        val categoryById = categories.associateBy { it.id }
        val accountById = accounts.associateBy { it.id }

        // Global filters (excluding date window and quickTypeFilter so History & Expense/Income card stay consistent)
        val globallyFiltered = transactions.filter { tx ->
            val cat = categoryById[tx.categoryId]
            val matchesAccount = filter.selectedAccountIds.isEmpty() ||
                tx.accountId in filter.selectedAccountIds ||
                (tx.toAccountId != null && tx.toAccountId in filter.selectedAccountIds)
            val catNorm = cat?.name?.let(::normalizeCategoryName) ?: normalizeCategoryName(tx.categoryId)
            val matchesCategory = filter.selectedCategoryKeys.isEmpty() || catNorm in filter.selectedCategoryKeys
            val txType = runCatching { TransactionType.valueOf(tx.type) }.getOrNull()
            val matchesType = filter.selectedTypes.isEmpty() || (txType != null && txType in filter.selectedTypes)
            val q = filter.searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                tx.title.contains(q, ignoreCase = true) ||
                tx.notes.contains(q, ignoreCase = true) ||
                (cat?.name?.contains(q, ignoreCase = true) == true) ||
                (accountById[tx.accountId]?.name?.contains(q, ignoreCase = true) == true)
            matchesAccount && matchesCategory && matchesType && matchesQuery
        }

        // Determine active window for Current tab
        val customStart = filter.customStartMillis
        val customEnd = filter.customEndMillisExclusive
        val activeWindow: SummaryPeriodWindow? = when {
            focusedPeriodOverride != null -> focusedPeriodOverride
            customStart != null || customEnd != null -> {
                val minTxDate = globallyFiltered.minOfOrNull {
                    Instant.ofEpochMilli(it.timestamp).atZone(zoneId).toLocalDate()
                } ?: today
                val maxTxDate = globallyFiltered.maxOfOrNull {
                    Instant.ofEpochMilli(it.timestamp).atZone(zoneId).toLocalDate()
                } ?: today
                val startD = customStart?.let { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() } ?: minTxDate
                val endIncD = customEnd?.let {
                    Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate().minusDays(1).let { d ->
                        if (d.isBefore(startD)) startD else d
                    }
                } ?: maxTxDate
                val label = formatShortRangeLabel(startD, endIncD, today.year)
                SummaryPeriodWindow(
                    startMillis = customStart ?: startD.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                    endMillisExclusive = customEnd ?: endIncD.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli(),
                    startDate = startD,
                    endInclusiveDate = endIncD,
                    title = "Custom Range",
                    shortRangeLabel = label,
                    isCurrent = false,
                    isAllTime = false
                )
            }
            isAllTime -> {
                if (globallyFiltered.isEmpty()) {
                    SummaryPeriodWindow(
                        startMillis = Long.MIN_VALUE,
                        endMillisExclusive = Long.MAX_VALUE,
                        startDate = today,
                        endInclusiveDate = today,
                        title = "All Time",
                        shortRangeLabel = "All Time",
                        isCurrent = true,
                        isAllTime = true
                    )
                } else {
                    val minMs = globallyFiltered.minOf { it.timestamp }
                    val maxMs = globallyFiltered.maxOf { it.timestamp }
                    val minD = Instant.ofEpochMilli(minMs).atZone(zoneId).toLocalDate()
                    val maxD = Instant.ofEpochMilli(maxMs).atZone(zoneId).toLocalDate()
                    SummaryPeriodWindow(
                        startMillis = Long.MIN_VALUE,
                        endMillisExclusive = Long.MAX_VALUE,
                        startDate = minD,
                        endInclusiveDate = maxD,
                        title = "All Time",
                        shortRangeLabel = formatShortRangeLabel(minD, maxD, today.year),
                        isCurrent = true,
                        isAllTime = true
                    )
                }
            }
            else -> computeCurrentPeriodWindow(cycleCount, cycleUnit, anchorDate, today, zoneId)
        }

        val periodTxs = if (activeWindow == null || activeWindow.isAllTime) {
            globallyFiltered
        } else {
            globallyFiltered.filter { it.timestamp in activeWindow.startMillis until activeWindow.endMillisExclusive }
        }

        val outgoingTxs = periodTxs.filter {
            isOutgoingEntry(it, categoryById[it.categoryId], includeSavingsInOutgoing, includeTransfersInOutgoing)
        }
        val incomingTxs = periodTxs.filter {
            isIncomingEntry(it, categoryById[it.categoryId])
        }

        val expenseTotal = outgoingTxs.sumOf { it.amount }
        val expenseCount = outgoingTxs.size
        val incomeTotal = incomingTxs.sumOf { it.amount }
        val incomeCount = incomingTxs.size

        // Respect quickTypeFilter for filteredTransactions & balanceSeries while keeping both rows visible
        val visibleOutgoing = filter.quickTypeFilter != SummaryQuickTypeFilter.INCOME_ONLY
        val visibleIncoming = filter.quickTypeFilter != SummaryQuickTypeFilter.EXPENSE_ONLY

        val focusedTransactions = when (filter.quickTypeFilter) {
            SummaryQuickTypeFilter.ALL -> periodTxs
            SummaryQuickTypeFilter.EXPENSE_ONLY -> outgoingTxs
            SummaryQuickTypeFilter.INCOME_ONLY -> incomingTxs
        }.sortedByDescending { it.timestamp }

        val netTotal = when (filter.quickTypeFilter) {
            SummaryQuickTypeFilter.ALL -> incomeTotal - expenseTotal
            SummaryQuickTypeFilter.EXPENSE_ONLY -> -expenseTotal
            SummaryQuickTypeFilter.INCOME_ONLY -> incomeTotal
        }
        val totalTxCount = when (filter.quickTypeFilter) {
            SummaryQuickTypeFilter.ALL -> expenseCount + incomeCount
            SummaryQuickTypeFilter.EXPENSE_ONLY -> expenseCount
            SummaryQuickTypeFilter.INCOME_ONLY -> incomeCount
        }

        val outgoingCategories = aggregateByCategory(
            txs = outgoingTxs,
            total = expenseTotal,
            categoryById = categoryById,
            fallbackColorHex = 0xFFF26E84L,
            fallbackIconKey = "payments"
        )
        val incomingCategories = aggregateByCategory(
            txs = incomingTxs,
            total = incomeTotal,
            categoryById = categoryById,
            fallbackColorHex = 0xFFA7D8A4L,
            fallbackIconKey = "payments"
        )

        val balanceSeries = buildCumulativeSeries(
            txs = periodTxs,
            categoryById = categoryById,
            includeSavings = includeSavingsInOutgoing,
            includeTransfers = includeTransfersInOutgoing,
            includeOutgoing = visibleOutgoing,
            includeIncoming = visibleIncoming,
            zoneId = zoneId
        )

        // Generate reverse-chronological history windows honoring global filters
        val safeHistoryLimit = max(1, historyLimit)
        val windows = generateCycleWindows(
            cycleCount = cycleCount,
            cycleUnit = cycleUnit,
            anchorDate = anchorDate,
            count = safeHistoryLimit,
            today = today,
            zoneId = zoneId
        )
        val historyPeriods = windows.map { win ->
            val winTxs = globallyFiltered.filter { it.timestamp in win.startMillis until win.endMillisExclusive }
            val winOut = winTxs.filter {
                isOutgoingEntry(it, categoryById[it.categoryId], includeSavingsInOutgoing, includeTransfersInOutgoing)
            }.sumOf { it.amount }
            val winIn = winTxs.filter {
                isIncomingEntry(it, categoryById[it.categoryId])
            }.sumOf { it.amount }
            HistoricalPeriodSummary(
                window = win,
                netTotal = winIn - winOut,
                expenseTotal = winOut,
                incomeTotal = winIn,
                txCount = winTxs.size
            )
        }
        val earliestTxDate = globallyFiltered.minOfOrNull {
            Instant.ofEpochMilli(it.timestamp).atZone(zoneId).toLocalDate()
        }
        val hasMoreHistory = earliestTxDate != null &&
            windows.isNotEmpty() &&
            windows.last().startDate.isAfter(earliestTxDate)

        return SpendingSummarySnapshot(
            activeWindow = activeWindow,
            netTotal = netTotal,
            totalTransactionCount = totalTxCount,
            expenseTotal = expenseTotal,
            expenseCount = expenseCount,
            incomeTotal = incomeTotal,
            incomeCount = incomeCount,
            balanceSeries = balanceSeries,
            outgoingCategories = outgoingCategories,
            incomingCategories = incomingCategories,
            filteredTransactions = focusedTransactions,
            historyPeriods = historyPeriods,
            hasMoreHistory = hasMoreHistory
        )
    }

    private fun aggregateByCategory(
        txs: List<TransactionEntity>,
        total: Double,
        categoryById: Map<String, CategoryEntity>,
        fallbackColorHex: Long,
        fallbackIconKey: String
    ): List<SummaryCategoryBreakdown> {
        if (txs.isEmpty()) return emptyList()
        val grouped = txs.groupBy { tx ->
            val cat = categoryById[tx.categoryId]
            val rawName = when {
                cat != null -> cat.name
                tx.type == TransactionType.SAVINGS.name -> "Savings"
                tx.type == TransactionType.TRANSFER.name -> "Transfers"
                else -> "Other"
            }
            normalizeCategoryName(rawName)
        }

        return grouped.entries.map { (normKey, groupTxs) ->
            val sortedTxs = groupTxs.sortedByDescending { it.timestamp }
            val firstCat = sortedTxs.firstNotNullOfOrNull { categoryById[it.categoryId] }
            val displayName = when {
                firstCat != null -> firstCat.name.trim()
                normKey == "savings" -> "Savings"
                normKey == "transfers" -> "Transfers"
                else -> normKey.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ENGLISH) else it.toString() }
            }
            val sum = sortedTxs.sumOf { it.amount }
            val pct = if (total > 0.0) (sum / total) * 100.0 else 0.0
            SummaryCategoryBreakdown(
                normalizedKey = normKey,
                categoryId = firstCat?.id ?: sortedTxs.first().categoryId,
                categoryIds = sortedTxs.map { it.categoryId }.toSet(),
                name = displayName,
                iconKey = firstCat?.iconKey ?: fallbackIconKey,
                colorHex = firstCat?.colorHex ?: fallbackColorHex,
                totalAmount = sum,
                percentage = pct,
                txCount = sortedTxs.size,
                transactions = sortedTxs
            )
        }.sortedByDescending { it.totalAmount }
    }

    private fun buildCumulativeSeries(
        txs: List<TransactionEntity>,
        categoryById: Map<String, CategoryEntity>,
        includeSavings: Boolean,
        includeTransfers: Boolean,
        includeOutgoing: Boolean,
        includeIncoming: Boolean,
        zoneId: ZoneId
    ): List<SummaryChartPoint> {
        val dailyDelta = sortedMapOf<LocalDate, Double>()
        for (tx in txs) {
            val cat = categoryById[tx.categoryId]
            val delta = when {
                includeIncoming && isIncomingEntry(tx, cat) -> tx.amount
                includeOutgoing && isOutgoingEntry(tx, cat, includeSavings, includeTransfers) -> -tx.amount
                else -> 0.0
            }
            if (delta != 0.0) {
                val day = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDate()
                dailyDelta[day] = (dailyDelta[day] ?: 0.0) + delta
            }
        }
        if (dailyDelta.isEmpty()) return emptyList()

        val spanDays = ChronoUnit.DAYS.between(dailyDelta.firstKey(), dailyDelta.lastKey())
        val axisFormatter = if (spanDays > 180L) shortMonthYearFmt else monthDayFmt

        val rawPoints = mutableListOf<SummaryChartPoint>()
        var running = 0.0
        for ((date, delta) in dailyDelta) {
            running += delta
            val epochMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
            rawPoints.add(
                SummaryChartPoint(
                    epochMillis = epochMs,
                    axisLabel = date.format(axisFormatter),
                    value = running,
                    periodDelta = delta
                )
            )
        }

        // If only a single day has activity, prepend a baseline 0 point so the area line draws cleanly
        if (rawPoints.size == 1) {
            val only = rawPoints.first()
            val prevDay = Instant.ofEpochMilli(only.epochMillis).atZone(zoneId).toLocalDate().minusDays(1)
            return listOf(
                SummaryChartPoint(
                    epochMillis = prevDay.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                    axisLabel = prevDay.format(monthDayFmt),
                    value = 0.0,
                    periodDelta = 0.0
                ),
                only
            )
        }

        if (rawPoints.size <= MAX_CHART_POINTS) return rawPoints

        // Smoothly downsample while preserving first point and exact final point
        val step = (rawPoints.size - 1).toDouble() / (MAX_CHART_POINTS - 1).toDouble()
        val sampled = mutableListOf<SummaryChartPoint>()
        for (i in 0 until MAX_CHART_POINTS - 1) {
            val idx = (i * step).roundToInt().coerceIn(0, rawPoints.lastIndex)
            val pt = rawPoints[idx]
            if (sampled.isEmpty() || sampled.last().epochMillis != pt.epochMillis) {
                sampled.add(pt)
            }
        }
        val last = rawPoints.last()
        if (sampled.isEmpty() || sampled.last().epochMillis != last.epochMillis) {
            sampled.add(last)
        } else {
            sampled[sampled.lastIndex] = last
        }
        return sampled
    }

    /**
     * Helper to determine whether an amount is effectively positive (for coloring Net Total).
     */
    fun isNonNegative(value: Double): Boolean = value >= -0.004 || abs(value) < 0.004
}

data class SummaryCategoryOption(
    val normalizedKey: String,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val isIncome: Boolean
)
