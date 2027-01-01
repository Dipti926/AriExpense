package com.ariexpense.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Attachment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ariexpense.app.R
import com.ariexpense.app.data.local.PinnedTransactionEntity
import com.ariexpense.app.data.local.ScheduledTransactionEntity
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.settings.ConfirmAmountMode
import com.ariexpense.app.data.settings.TransactionDensity
import com.ariexpense.app.ui.components.CategoryIconBadge
import com.ariexpense.app.ui.components.GlassAlertDialog
import com.ariexpense.app.ui.components.GlassSurface
import com.ariexpense.app.ui.components.MonthNavigatorBar
import com.ariexpense.app.ui.components.MonthPickerSheet
import com.ariexpense.app.ui.components.NetTotalDisplay
import com.ariexpense.app.ui.components.glassBorder
import com.ariexpense.app.ui.components.glassHazeStyle
import com.ariexpense.app.ui.components.monthSwipe
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.state.TransactionTotals
import com.ariexpense.app.ui.state.computeTransactionTotals
import com.ariexpense.app.ui.state.filterTransactionsByMonth
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateTimeConfig
import com.ariexpense.app.util.DateUtils
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    state: MainUiState,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onImportClick: () -> Unit = {},
    onQuickLogPinned: (PinnedTransactionEntity) -> Unit = {},
    onMarkScheduledPaid: (ScheduledTransactionEntity, Double?) -> Unit = { _, _ -> },
    onClearDateRangeFilter: () -> Unit = {},
    onClearAccountFilter: () -> Unit = {},
    selectedMonthKey: String = state.currentMonthKey,
    onSelectMonth: (String) -> Unit = {},
    onShowAllTime: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
    val dtCfg = DateTimeConfig(
        dateFormatStyle = settings.dateFormatStyle,
        clockFormat = settings.clockFormat,
        firstWeekday = settings.firstWeekday,
        isSystem24Hour = DateUtils.activeDateTimeConfig.isSystem24Hour
    )
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf("ALL") }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var confirmScheduled by remember { mutableStateOf<ScheduledTransactionEntity?>(null) }

    val accountMap = remember(state.accounts) { state.accounts.associateBy { it.id } }
    val categoryMap = remember(state.categories) { state.categories.associateBy { it.id } }
    val dateRangeFilter = state.transactionsDateRangeFilter
    val accountFilterId = state.transactionsAccountFilterId

    // A custom period (from Spending Summary, or "All time") takes precedence over the selected month.
    val periodTransactions = remember(state.transactions, selectedMonthKey, dateRangeFilter) {
        if (dateRangeFilter == null) {
            filterTransactionsByMonth(state.transactions, selectedMonthKey)
        } else {
            state.transactions.filter {
                it.timestamp in dateRangeFilter.startMillis until dateRangeFilter.endMillisExclusive
            }
        }
    }
    val monthsWithEntries = remember(state.transactions) {
        state.transactions.mapTo(mutableSetOf()) { DateUtils.monthKeyOf(it.timestamp) }
    }

    val filtered = remember(
        periodTransactions,
        searchQuery,
        selectedTypeFilter,
        selectedCategoryFilter,
        accountFilterId
    ) {
        periodTransactions.filter { tx ->
            val matchesQuery = searchQuery.isBlank() ||
                tx.title.contains(searchQuery, ignoreCase = true) ||
                tx.notes.contains(searchQuery, ignoreCase = true) ||
                (categoryMap[tx.categoryId]?.name?.contains(searchQuery, ignoreCase = true) == true) ||
                (accountMap[tx.accountId]?.name?.contains(searchQuery, ignoreCase = true) == true)
            val matchesType = selectedTypeFilter == "ALL" || tx.type == selectedTypeFilter
            val matchesCat = selectedCategoryFilter == null || tx.categoryId == selectedCategoryFilter
            val matchesAccount = accountFilterId == null ||
                tx.accountId == accountFilterId || tx.toAccountId == accountFilterId
            matchesQuery && matchesType && matchesCat && matchesAccount
        }
    }

    val totals = remember(filtered) { computeTransactionTotals(filtered) }

    val grouped = remember(filtered, settings.dateFormatStyle, settings.groupTxByDateHeader) {
        if (settings.groupTxByDateHeader) {
            filtered.groupBy { DateUtils.formatDateHeader(it.timestamp, dtCfg) }
        } else {
            emptyMap()
        }
    }

    val periodName = dateRangeFilter?.label ?: DateUtils.formatMonthLabel(selectedMonthKey)

    val upcomingScheduled = remember(state.scheduledTransactions) {
        val horizon = System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L
        state.scheduledTransactions.filter { it.isActive && it.nextDueAt <= horizon }.take(2)
    }

    val isCompact = settings.txDensity == TransactionDensity.COMPACT
    val rowVerticalPad = if (isCompact) 8.dp else 12.dp
    val rowHorizontalPad = if (isCompact) 12.dp else 14.dp
    val badgeSize = if (isCompact) 36.dp else 44.dp

    confirmScheduled?.let { sched ->
        var amountInput by remember(sched.id) {
            mutableStateOf(if (sched.amount % 1.0 == 0.0) sched.amount.toLong().toString() else sched.amount.toString())
        }
        GlassAlertDialog(
            onDismissRequest = { confirmScheduled = null },
            title = { Text("Confirm Payment Amount") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Mark '${sched.title}' as paid with amount:")
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountInput = it },
                        prefix = { Text("${currCfg.symbol} ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amountInput.toDoubleOrNull() ?: sched.amount
                    onMarkScheduledPaid(sched, amt)
                    confirmScheduled = null
                }) { Text("Mark Paid") }
            },
            dismissButton = {
                TextButton(onClick = { confirmScheduled = null }) { Text("Cancel") }
            }
        )
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val selectMonth: (String) -> Unit = { monthKey ->
        onSelectMonth(monthKey)
        scope.launch { listState.scrollToItem(0) }
    }
    val shiftMonth: (Long) -> Unit = { delta ->
        selectMonth(DateUtils.shiftMonthKey(selectedMonthKey, delta))
    }

    if (showMonthPicker) {
        MonthPickerSheet(
            selectedMonthKey = selectedMonthKey.takeIf { dateRangeFilter == null },
            currentMonthKey = state.currentMonthKey,
            monthsWithEntries = monthsWithEntries,
            onSelectMonth = {
                selectMonth(it)
                showMonthPicker = false
            },
            onShowAllTime = {
                onShowAllTime()
                showMonthPicker = false
            },
            onDismiss = { showMonthPicker = false }
        )
    }

    val headerHaze = remember { HazeState() }
    val density = LocalDensity.current
    var headerHeight by remember { mutableStateOf(172.dp) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(headerHaze),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = headerHeight + 12.dp,
                bottom = 120.dp + navBottom
            ),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp)
        ) {
            item(key = "tx_search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search merchant, category, notes…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(ExpressiveRadii.Pill),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.60f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Swipe an entry left to delete it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 6.dp)
                )
            }

            if (accountFilterId != null) {
                item(key = "account_filter_banner") {
                    val accName = accountMap[accountFilterId]?.name ?: "Account"
                    GlassSurface(
                        shape = RoundedCornerShape(ExpressiveRadii.Pill),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                            .clickable {
                                haptics.tick()
                                onClearAccountFilter()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Account: $accName",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear account filter",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            if (dateRangeFilter != null) {
                item(key = "date_range_filter_banner") {
                    GlassSurface(
                        shape = RoundedCornerShape(ExpressiveRadii.Pill),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                            .clickable {
                                haptics.tick()
                                onClearDateRangeFilter()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Period: ${dateRangeFilter.label}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear period filter",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Quick-Log Pinned Transactions strip
            if (state.pinnedTransactions.isNotEmpty()) {
                item(key = "pinned_strip") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        state.pinnedTransactions.forEach { pinned ->
                            GlassSurface(
                                shape = RoundedCornerShape(ExpressiveRadii.Pill),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                                    .clickable {
                                        haptics.confirm()
                                        onQuickLogPinned(pinned)
                                    }
                            ) {
                                Text(
                                    text = "${pinned.title} • ${CurrencyFormatter.formatCompactAmount(pinned.amount, currCfg)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Upcoming Scheduled Bills Banner
            if (upcomingScheduled.isNotEmpty()) {
                item(key = "scheduled_banner") {
                    GlassSurface(
                        shape = RoundedCornerShape(ExpressiveRadii.GridTile),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            upcomingScheduled.forEach { sched ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sched.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Due ${DateUtils.formatDate(sched.nextDueAt, dtCfg)} • ${CurrencyFormatter.formatAmountAuto(sched.amount, currCfg)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(onClick = {
                                        haptics.tap()
                                        val needsConfirm = when (settings.confirmAmountMode) {
                                            ConfirmAmountMode.NEVER -> false
                                            ConfirmAmountMode.ALWAYS -> true
                                            ConfirmAmountMode.VARIABLE_ONLY -> sched.isVariableAmount
                                        }
                                        if (needsConfirm) {
                                            confirmScheduled = sched
                                        } else {
                                            onMarkScheduledPaid(sched, null)
                                        }
                                    }) {
                                        Text("Pay", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Type & Category Filter Chips
            item(key = "tx_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL" to "All", "EXPENSE" to "Expense", "INCOME" to "Income", "TRANSFER" to "Transfer")
                        .forEach { (key, label) ->
                            FilterChip(
                                selected = selectedTypeFilter == key,
                                onClick = {
                                    haptics.tick()
                                    selectedTypeFilter = key
                                },
                                label = { Text(label) },
                                shape = RoundedCornerShape(ExpressiveRadii.Pill)
                            )
                        }
                    state.categories.filter { it.id != "cat_transfer" }.forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryFilter == cat.id,
                            onClick = {
                                haptics.tick()
                                selectedCategoryFilter = if (selectedCategoryFilter == cat.id) null else cat.id
                            },
                            label = { Text(cat.name.substringBefore(" ")) },
                            shape = RoundedCornerShape(ExpressiveRadii.Pill)
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "tx_empty") {
                    GlassSurface(
                        shape = RoundedCornerShape(ExpressiveRadii.Card),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = when {
                                    state.transactions.isEmpty() -> "No transactions yet"
                                    periodTransactions.isEmpty() -> "No transactions in $periodName"
                                    else -> "No matching transactions"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    state.transactions.isEmpty() ->
                                        "Tap + to log your first entry, or import a backup (.json, Cashew .csv, or .sql)."
                                    dateRangeFilter == null ->
                                        "Only entries from $periodName are shown. Switch month above, or look through all time."
                                    else -> "Try clearing your search or filter chips."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (state.transactions.isEmpty()) {
                                OutlinedButton(
                                    onClick = onImportClick,
                                    shape = RoundedCornerShape(ExpressiveRadii.Button)
                                ) {
                                    Text("Import Backup / CSV / SQL")
                                }
                            } else if (dateRangeFilter == null) {
                                OutlinedButton(
                                    onClick = onShowAllTime,
                                    shape = RoundedCornerShape(ExpressiveRadii.Button)
                                ) {
                                    Text("Show all time")
                                }
                            }
                        }
                    }
                }
            } else if (settings.groupTxByDateHeader) {
                grouped.forEach { (header, txList) ->
                    item(key = "hdr_$header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = header,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val dayExpense = txList.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
                            val dayIncome = txList.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
                            val dayNet = dayIncome - dayExpense
                            if (dayExpense > 0 || dayIncome > 0) {
                                NetTotalDisplay(
                                    text = CurrencyFormatter.formatAmountAuto(dayNet, currCfg, showSign = true),
                                    isPositive = dayNet >= 0,
                                    positiveColor = incomeColor(),
                                    negativeColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    items(txList, key = { it.id }) { tx ->
                        TransactionListRow(
                            tx = tx,
                            categoryIconKey = categoryMap[tx.categoryId]?.iconKey ?: "payments",
                            categoryColorHex = categoryMap[tx.categoryId]?.colorHex ?: 0xFF8EC18B,
                            accountName = accountMap[tx.accountId]?.name ?: "Account",
                            showBadge = settings.showCategoryBadges,
                            showAccount = settings.showAccountNameInTx,
                            showDateInRow = false,
                            isCompact = isCompact,
                            rowVerticalPad = rowVerticalPad,
                            rowHorizontalPad = rowHorizontalPad,
                            badgeSize = badgeSize,
                            currCfg = currCfg,
                            dtCfg = dtCfg,
                            onEdit = { onEditTransaction(tx) },
                            onDelete = { onDeleteTransaction(tx.id) }
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { tx ->
                    TransactionListRow(
                        tx = tx,
                        categoryIconKey = categoryMap[tx.categoryId]?.iconKey ?: "payments",
                        categoryColorHex = categoryMap[tx.categoryId]?.colorHex ?: 0xFF8EC18B,
                        accountName = accountMap[tx.accountId]?.name ?: "Account",
                        showBadge = settings.showCategoryBadges,
                        showAccount = settings.showAccountNameInTx,
                        showDateInRow = true,
                        isCompact = isCompact,
                        rowVerticalPad = rowVerticalPad,
                        rowHorizontalPad = rowHorizontalPad,
                        badgeSize = badgeSize,
                        currCfg = currCfg,
                        dtCfg = dtCfg,
                        onEdit = { onEditTransaction(tx) },
                        onDelete = { onDeleteTransaction(tx.id) }
                    )
                }
            }
        }

        TransactionsHeader(
            monthKey = selectedMonthKey,
            periodLabel = dateRangeFilter?.label,
            entryCount = filtered.size,
            totals = totals,
            currCfg = currCfg,
            onShiftMonth = {
                haptics.tick()
                shiftMonth(it)
            },
            onOpenPicker = { showMonthPicker = true },
            modifier = Modifier
                .onSizeChanged { headerHeight = with(density) { it.height.toDp() } }
                .clip(HeaderShape)
                .hazeEffect(state = headerHaze, style = glassHazeStyle())
                .border(glassBorder(), HeaderShape)
        )
    }
}

private val HeaderShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)

/** Income green that stays readable on both light and dark glass. */
@Composable
private fun incomeColor(): Color =
    if (MaterialTheme.colorScheme.background.luminance() > 0.5f) Color(0xFF2E7D32) else SageBright

/** Pinned glass header; the whole panel can be swiped sideways to change month. */
@Composable
private fun TransactionsHeader(
    monthKey: String,
    periodLabel: String?,
    entryCount: Int,
    totals: TransactionTotals,
    currCfg: CurrencyFormatConfig,
    onShiftMonth: (Long) -> Unit,
    onOpenPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .monthSwipe(onShiftMonth)
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = stringResource(R.string.nav_transactions),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            color = cs.onBackground
        )
        Text(
            text = "$entryCount ${if (entryCount == 1) "entry" else "entries"} • Swipe here to change month",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
        )
        MonthNavigatorBar(
            monthKey = monthKey,
            periodLabel = periodLabel,
            onShiftMonth = onShiftMonth,
            onOpenPicker = onOpenPicker
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf(
                Triple("Expense", totals.expense, cs.tertiary),
                Triple("Income", totals.income, incomeColor()),
                Triple("Net", totals.net, cs.onSurface)
            ).forEach { (label, amount, color) ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant
                    )
                    Text(
                        text = CurrencyFormatter.formatAmountAuto(amount, currCfg),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionListRow(
    tx: TransactionEntity,
    categoryIconKey: String,
    categoryColorHex: Long,
    accountName: String,
    showBadge: Boolean,
    showAccount: Boolean,
    showDateInRow: Boolean,
    isCompact: Boolean,
    rowVerticalPad: androidx.compose.ui.unit.Dp,
    rowHorizontalPad: androidx.compose.ui.unit.Dp,
    badgeSize: androidx.compose.ui.unit.Dp,
    currCfg: CurrencyFormatConfig,
    dtCfg: DateTimeConfig,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val haptics = LocalAriHaptics.current
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                haptics.confirm()
                onDelete()
                true
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            // Rows are translucent, so the delete background must only exist while swiping.
            if (dismissState.dismissDirection != SwipeToDismissBoxValue.EndToStart) return@SwipeToDismissBox
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(ExpressiveRadii.GridTile))
                    .background(CoralPrimary.copy(alpha = 0.25f))
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete",
                    tint = CoralPrimary
                )
            }
        }
    ) {
        GlassSurface(
            shape = RoundedCornerShape(if (isCompact) 16.dp else ExpressiveRadii.GridTile),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(if (isCompact) 16.dp else ExpressiveRadii.GridTile))
                .clickable {
                    haptics.tap()
                    onEdit()
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = rowHorizontalPad, vertical = rowVerticalPad),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBadge) {
                    CategoryIconBadge(
                        iconKey = categoryIconKey,
                        tint = Color(categoryColorHex),
                        size = badgeSize,
                        iconSize = if (isCompact) 18.dp else 22.dp
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = tx.title,
                            style = if (isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!tx.attachmentUri.isNullOrBlank()) {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.Attachment,
                                contentDescription = "Receipt attached",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    val metaParts = buildList {
                        if (showAccount) add(accountName)
                        if (showDateInRow) add(DateUtils.formatDate(tx.timestamp, dtCfg))
                        add(DateUtils.formatTime(tx.timestamp, dtCfg))
                        if (!isCompact && tx.notes.isNotBlank()) add(tx.notes)
                    }
                    Text(
                        text = metaParts.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(8.dp))
                val (prefix, amountColor) = when (tx.type) {
                    TransactionType.INCOME.name -> "+" to incomeColor()
                    TransactionType.TRANSFER.name -> "↔ " to MaterialTheme.colorScheme.secondary
                    TransactionType.SAVINGS.name -> "★ " to Color(0xFF7CD4C8)
                    else -> "-" to MaterialTheme.colorScheme.onSurface
                }
                Text(
                    text = "$prefix${CurrencyFormatter.formatAmountAuto(tx.amount, currCfg)}",
                    style = if (isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )
            }
        }
    }
}
