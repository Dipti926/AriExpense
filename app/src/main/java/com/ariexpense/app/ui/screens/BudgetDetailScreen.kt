package com.ariexpense.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.CategorySpendingSummary
import com.ariexpense.app.data.model.ChartPoint
import com.ariexpense.app.data.model.SortField
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.model.isNonExpenseCategory
import com.ariexpense.app.ui.components.CashFlowAreaChart
import com.ariexpense.app.ui.components.CategoryDonutWithBadges
import com.ariexpense.app.ui.components.CategoryIconBadge
import com.ariexpense.app.ui.components.FlatTransactionRow
import com.ariexpense.app.ui.components.SortTransactionsBottomSheet
import com.ariexpense.app.ui.components.TransactionDateHeader
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.state.computeMonthlyBudgetAggregation
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.SagePrimary
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateUtils
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Full-screen BudgetDetailScreen matching Master Specification Section 4.2 & 4.3:
 *  - Full-bleed tinted header band behind status bar with ←, ✎, and ⋮ overflow menu
 *    (exact 3 items: Spending Limits, Budget History, Sort Transactions)
 *  - Interactive Category Donut Chart with outer circular icon badges
 *  - Right-aligned FactCheck checklist shortcut icon -> SpendingLimitsScreen
 *  - Category-wise spending progress rows (tap cross-filters chart & transactions)
 *  - Cumulative spending area line chart with dashed budget target reference line
 *  - Date-wise flat transactions feed respecting active category filter & sort preference
 */
@Composable
fun BudgetDetailScreen(
    state: MainUiState,
    monthKey: String,
    onBack: () -> Unit,
    onEditBudget: () -> Unit,
    onEditCategoryLimit: (CategorySpendingSummary) -> Unit,
    onOpenSpendingLimits: () -> Unit,
    onOpenBudgetHistory: () -> Unit,
    onApplySort: (SortField, Boolean) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onAddTransaction: () -> Unit
) {
    val zone = remember { ZoneId.systemDefault() }
    val agg = remember(state.categories, state.transactions, state.budgets, monthKey, state.overallBudgetLimit) {
        computeMonthlyBudgetAggregation(
            categories = state.categories,
            transactions = state.transactions,
            budgets = state.budgets,
            activeMonthKey = monthKey,
            zoneId = zone
        ).let { base ->
            val limit = if (base.overallBudgetLimit > 0.0) base.overallBudgetLimit else state.overallBudgetLimit
            base.copy(overallBudgetLimit = limit)
        }
    }

    val (cycleStart, cycleEnd, daysLeft) = remember(monthKey) { DateUtils.billingCycleBounds(monthKey) }
    val todayProgress = remember(monthKey) { DateUtils.billingCycleProgress(monthKey) }
    val isOver = agg.overallBudgetLimit > 0.0 && agg.currentMonthExpense > agg.overallBudgetLimit
    val headerAccent = if (isOver) CoralPrimary else SagePrimary
    val ratio = if (agg.overallBudgetLimit > 0.0) (agg.currentMonthExpense / agg.overallBudgetLimit).toFloat().coerceAtLeast(0f) else 0f
    val pct = (ratio * 100f).roundToInt()

    var overflowExpanded by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }

    val categoryMap = remember(state.categories) { state.categories.associateBy { it.id } }
    val accountMap = remember(state.accounts) { state.accounts.associateBy { it.id } }

    // Filter transactions strictly to the selected month, true expenses, and optional category filter
    val baseMonthTxs = remember(state.transactions, monthKey, selectedCategoryId, categoryMap) {
        state.transactions.filter { tx ->
            if (!DateUtils.isInMonth(tx.timestamp, monthKey, zone)) return@filter false
            if (tx.type != TransactionType.EXPENSE.name) return@filter false
            val cat = categoryMap[tx.categoryId]
            if (cat != null && isNonExpenseCategory(cat.name, cat.isIncome, cat.id)) return@filter false
            selectedCategoryId == null || tx.categoryId == selectedCategoryId
        }
    }

    // Apply Sort preference
    val sortField = state.preferences.sortField
    val sortAsc = state.preferences.sortAscending
    val sortedTxs = remember(baseMonthTxs, sortField, sortAsc) {
        val comparator = when (sortField) {
            SortField.DATE_CREATED -> compareBy<TransactionEntity> { if (it.createdAt > 0L) it.createdAt else it.timestamp }
            SortField.DATE_UPDATED -> compareBy { it.updatedAt }
            SortField.AMOUNT -> compareBy { it.amount }
            SortField.TITLE -> compareBy { it.title.lowercase() }
        }
        if (sortAsc) baseMonthTxs.sortedWith(comparator) else baseMonthTxs.sortedWith(comparator.reversed())
    }

    val useDateHeaders = sortField == SortField.DATE_CREATED || sortField == SortField.DATE_UPDATED
    val groupedTxs = remember(sortedTxs, useDateHeaders) {
        if (useDateHeaders) sortedTxs.groupBy { DateUtils.relativeDateHeader(it.timestamp) } else emptyMap()
    }

    // Cumulative spend line chart points for this month
    val cumulativePoints = remember(baseMonthTxs, monthKey) {
        val ym = DateUtils.parseYearMonth(monthKey)
        val today = LocalDate.now(zone)
        val maxDay = if (monthKey == DateUtils.currentMonthKey()) today.dayOfMonth else ym.lengthOfMonth()
        val byDate = baseMonthTxs.groupBy { DateUtils.toLocalDate(it.timestamp) }
        var sum = 0.0
        (1..maxDay).map { dom ->
            sum += byDate[ym.atDay(dom)].orEmpty().sumOf { it.amount }
            ChartPoint(label = "$dom ${ym.month.name.take(3).lowercase().replaceFirstChar { it.uppercaseChar() }}", value = sum)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddTransaction,
                shape = RoundedCornerShape(ExpressiveRadii.Fab),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add transaction")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 96.dp)
        ) {
            // 1. Full-Bleed Tinted Header Band behind status bar
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    headerAccent.copy(alpha = 0.30f),
                                    headerAccent.copy(alpha = 0.14f),
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Row {
                            IconButton(onClick = onEditBudget) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit budget")
                            }
                            Box {
                                IconButton(onClick = { overflowExpanded = true }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "More")
                                }
                                // Exact 3 menu items per spec Section 4.3
                                DropdownMenu(
                                    expanded = overflowExpanded,
                                    onDismissRequest = { overflowExpanded = false },
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Spending Limits") },
                                        leadingIcon = { Icon(Icons.Rounded.FactCheck, contentDescription = null) },
                                        onClick = { overflowExpanded = false; onOpenSpendingLimits() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Budget History") },
                                        leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null) },
                                        onClick = { overflowExpanded = false; onOpenBudgetHistory() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Sort Transactions") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null) },
                                        onClick = { overflowExpanded = false; showSortSheet = true }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (monthKey == DateUtils.currentMonthKey()) "Budget" else DateUtils.formatMonthLabel(monthKey),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (agg.overallBudgetLimit <= 0.0) {
                            "${CurrencyFormatter.formatInr(agg.currentMonthExpense)} spent this period"
                        } else if (isOver) {
                            "${CurrencyFormatter.formatInr(abs(agg.overallBudgetLimit - agg.currentMonthExpense))} overspent of ${CurrencyFormatter.formatInr(agg.overallBudgetLimit)}"
                        } else {
                            "${CurrencyFormatter.formatInr(agg.overallBudgetLimit - agg.currentMonthExpense)} remaining of ${CurrencyFormatter.formatInr(agg.overallBudgetLimit)}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isOver) CoralPrimary else MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(Modifier.height(14.dp))
                    val animatedSpend by animateFloatAsState(
                        targetValue = ratio.coerceIn(0f, 1f),
                        animationSpec = spring(dampingRatio = 0.78f),
                        label = "detail_prog"
                    )
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(20.dp)) {
                        val widthPx = constraints.maxWidth.toFloat()
                        val ox = (widthPx * todayProgress.coerceIn(0.06f, 0.94f) - 52f).coerceIn(0f, (widthPx - 104f).coerceAtLeast(0f))
                        Surface(
                            modifier = Modifier.offset { IntOffset(ox.roundToInt(), 0) },
                            shape = RoundedCornerShape(ExpressiveRadii.Pill),
                            color = MaterialTheme.colorScheme.onSurface
                        ) {
                            Text(
                                "Today",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxWidth(animatedSpend.coerceAtLeast(if (ratio > 0f) 0.04f else 0f))
                                .height(22.dp)
                                .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                                .background(headerAccent)
                        )
                        Text(
                            "$pct%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (animatedSpend > 0.45f) Color(0xFF111311) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(cycleStart, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (agg.overallBudgetLimit > 0.0) "${CurrencyFormatter.formatCompact(agg.currentMonthExpense)} / ${CurrencyFormatter.formatCompact(agg.overallBudgetLimit)} for $daysLeft more days"
                            else "${CurrencyFormatter.formatCompact(agg.currentMonthExpense)} spent",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(cycleEnd, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // 2. Interactive Category Donut + Right-Aligned FactCheck Shortcut Icon
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CategoryDonutWithBadges(
                        summaries = agg.categorySummaries.filter { it.spent > 0.0 },
                        selectedCategoryId = selectedCategoryId,
                        onSelectCategory = { selectedCategoryId = it },
                        centerLabel = "Total Spent"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = onOpenSpendingLimits) {
                            Icon(
                                imageVector = Icons.Rounded.FactCheck,
                                contentDescription = "Spending Limits",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Active cross-filter chip
            if (selectedCategoryId != null) {
                item {
                    val catName = categoryMap[selectedCategoryId]?.name ?: "Category"
                    Row(modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                        InputChip(
                            selected = true,
                            onClick = { selectedCategoryId = null },
                            label = { Text("Filtered: $catName") },
                            trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }

            // 3. Category-Wise Spending Progress Rows
            items(agg.categorySummaries.filter { it.spent > 0.0 || it.budgetLimit > 0.0 }, key = { "bd_cat_${it.categoryId}" }) { cat ->
                val over = cat.budgetLimit > 0.0 && cat.spent > cat.budgetLimit
                val catRatio = if (cat.budgetLimit > 0.0) (cat.spent / cat.budgetLimit).toFloat().coerceIn(0f, 1f)
                else if (agg.currentMonthExpense > 0.0) (cat.spent / agg.currentMonthExpense).toFloat().coerceIn(0f, 1f)
                else 0f
                val tint = Color(cat.colorHex)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedCategoryId = if (selectedCategoryId == cat.categoryId) null else cat.categoryId
                        }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryIconBadge(iconKey = cat.iconKey, tint = tint, size = 42.dp, iconSize = 20.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = cat.categoryName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { onEditCategoryLimit(cat) }
                            ) {
                                Text(
                                    text = CurrencyFormatter.formatInr(cat.spent),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (over) CoralPrimary else MaterialTheme.colorScheme.onSurface
                                )
                                if (cat.budgetLimit > 0.0) {
                                    Text(
                                        text = " / ${CurrencyFormatter.formatInr(cat.budgetLimit)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(catRatio.coerceAtLeast(if (cat.spent > 0) 0.03f else 0f))
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                                        .background(if (over) CoralPrimary else tint)
                                )
                            }
                            Text(
                                text = "${cat.transactionCount} transactions",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 4. Cumulative Spending Area Line Chart Card
            item {
                Surface(
                    shape = RoundedCornerShape(ExpressiveRadii.Card),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Cumulative Spending",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Day-by-day spend vs target • Drag to scrub",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        CashFlowAreaChart(
                            points = cumulativePoints,
                            lineColor = headerAccent,
                            targetReferenceValue = agg.overallBudgetLimit.takeIf { it > 0.0 }
                        )
                    }
                }
            }

            // 5. Date-wise Flat Transactions Feed
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Transactions (${sortedTxs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${sortField.label} ${if (sortAsc) "↑" else "↓"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showSortSheet = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (useDateHeaders) {
                groupedTxs.forEach { (header, txList) ->
                    item(key = "bd_hdr_$header") {
                        TransactionDateHeader(header = header, dailyNet = -txList.sumOf { it.amount })
                    }
                    items(txList, key = { "bd_tx_${it.id}" }) { tx ->
                        FlatTransactionRow(
                            transaction = tx,
                            category = categoryMap[tx.categoryId],
                            account = accountMap[tx.accountId],
                            onClick = { onEditTransaction(tx) }
                        )
                    }
                }
            } else {
                items(sortedTxs, key = { "bd_tx_flat_${it.id}" }) { tx ->
                    FlatTransactionRow(
                        transaction = tx,
                        category = categoryMap[tx.categoryId],
                        account = accountMap[tx.accountId],
                        showDateSubtitle = true,
                        onClick = { onEditTransaction(tx) }
                    )
                }
            }
        }
    }

    if (showSortSheet) {
        SortTransactionsBottomSheet(
            currentField = sortField,
            currentAscending = sortAsc,
            onDismiss = { showSortSheet = false },
            onApply = { field, asc -> onApplySort(field, asc) },
            onClear = { onApplySort(SortField.DATE_CREATED, false) }
        )
    }
}
