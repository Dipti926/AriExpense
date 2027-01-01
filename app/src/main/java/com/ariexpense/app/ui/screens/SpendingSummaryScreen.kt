package com.ariexpense.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ariexpense.app.R
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.settings.SummaryCycleUnit
import com.ariexpense.app.data.settings.SummaryHistoryChartMode
import com.ariexpense.app.ui.components.CategoryDrillDownSheet
import com.ariexpense.app.ui.components.CategoryIconBadge
import com.ariexpense.app.ui.components.GlassSurface
import com.ariexpense.app.ui.components.HistoricalSummaryTrendChart
import com.ariexpense.app.ui.components.HistoryChartOptionsSheet
import com.ariexpense.app.ui.components.InteractiveBalanceLineChart
import com.ariexpense.app.ui.components.InteractiveDonutWithCallouts
import com.ariexpense.app.ui.components.NetTotalDisplay
import com.ariexpense.app.ui.components.ScallopedHeroCard
import com.ariexpense.app.ui.components.SelectPeriodBottomSheet
import com.ariexpense.app.ui.components.StackedComparisonBarsCard
import com.ariexpense.app.ui.components.SummaryFilterBottomSheet
import com.ariexpense.app.ui.navigation.AriExpressiveFab
import com.ariexpense.app.ui.state.HistoricalPeriodSummary
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.state.SpendingSummaryEngine
import com.ariexpense.app.ui.state.SummaryCategoryBreakdown
import com.ariexpense.app.ui.state.SummaryFilterState
import com.ariexpense.app.ui.state.SummaryPeriodWindow
import com.ariexpense.app.ui.state.SummaryQuickTypeFilter
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateTimeConfig
import com.ariexpense.app.util.DateUtils
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.launch

private enum class SummaryTabMode { CURRENT, HISTORY }

@Composable
fun SpendingSummaryScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onAddTransaction: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onSavePeriodConfig: (isAllTime: Boolean, cycleCount: Int, cycleUnit: SummaryCycleUnit, anchorEpochDay: Long) -> Unit,
    onSaveClassificationOptions: (includeSavings: Boolean, includeTransfers: Boolean) -> Unit,
    onSaveHistoryChartMode: (SummaryHistoryChartMode) -> Unit,
    onViewAllTransactions: (startMillis: Long?, endMillisExclusive: Long?, label: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
    val dtCfg = DateTimeConfig(
        dateFormatStyle = settings.dateFormatStyle,
        clockFormat = settings.clockFormat,
        firstWeekday = settings.firstWeekday,
        isSystem24Hour = DateUtils.activeDateTimeConfig.isSystem24Hour
    )
    val zone = ZoneId.systemDefault()

    var tabMode by remember { mutableStateOf(SummaryTabMode.CURRENT) }
    var searchExpanded by remember { mutableStateOf(false) }
    var filterState by remember { mutableStateOf(SummaryFilterState()) }
    var focusedPeriodOverride by remember { mutableStateOf<SummaryPeriodWindow?>(null) }
    var historyLimit by remember { mutableIntStateOf(6) }

    var showIncomingBreakdown by remember { mutableStateOf(false) }
    var selectedCategoryKey by remember { mutableStateOf<String?>(null) }
    var drillDownCategoryKey by remember { mutableStateOf<String?>(null) }
    var drillDownIsIncoming by remember { mutableStateOf(false) }

    var showPeriodSheet by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showHistoryOptionsSheet by remember { mutableStateOf(false) }

    val accountMap = remember(state.accounts) { state.accounts.associateBy { it.id } }
    val categoryOptions = remember(state.categories) {
        SpendingSummaryEngine.buildDeduplicatedCategoryOptions(state.categories)
    }

    val snapshot = remember(
        state.transactions,
        state.categories,
        state.accounts,
        settings.summaryIsAllTime,
        settings.summaryCycleCount,
        settings.summaryCycleUnit,
        settings.summaryCycleStartEpochDay,
        settings.summaryIncludeSavingsInOutgoing,
        settings.summaryIncludeTransfersInOutgoing,
        filterState,
        focusedPeriodOverride,
        historyLimit
    ) {
        SpendingSummaryEngine.computeSnapshot(
            transactions = state.transactions,
            categories = state.categories,
            isAllTime = settings.summaryIsAllTime,
            cycleCount = settings.summaryCycleCount,
            cycleUnit = settings.summaryCycleUnit,
            anchorDate = LocalDate.ofEpochDay(settings.summaryCycleStartEpochDay),
            includeSavingsInOutgoing = settings.summaryIncludeSavingsInOutgoing,
            includeTransfersInOutgoing = settings.summaryIncludeTransfersInOutgoing,
            filter = filterState,
            focusedPeriodOverride = focusedPeriodOverride,
            historyLimit = historyLimit,
            today = LocalDate.now(),
            zoneId = zone,
            accounts = state.accounts
        )
    }

    val breakdownList = if (showIncomingBreakdown) snapshot.incomingCategories else snapshot.outgoingCategories
    val breakdownTotal = if (showIncomingBreakdown) snapshot.incomeTotal else snapshot.expenseTotal

    // Keep drill-down sheet reactive to live edits/deletions from Room
    val activeDrillDown = drillDownCategoryKey?.let { key ->
        val pool = if (drillDownIsIncoming) snapshot.incomingCategories else snapshot.outgoingCategories
        pool.firstOrNull { it.normalizedKey == key }
    }

    val periodButtonLabel = when {
        focusedPeriodOverride != null -> focusedPeriodOverride!!.title
        filterState.customStartMillis != null || filterState.customEndMillisExclusive != null ->
            snapshot.activeWindow?.shortRangeLabel ?: "Custom Range"
        settings.summaryIsAllTime -> "All Time"
        else -> settings.summaryCycleUnit.formatCycle(settings.summaryCycleCount)
    }

    // Track exact LazyColumn index of first category row for safe smooth scrolling from Donut/Stacked bar
    val baseCategoryHeaderCount = 8 // 0..5 controls/charts, 6: donut_card, 7: breakdown_title

    fun scrollToCategoryRow(
        normalizedKey: String,
        inList: List<SummaryCategoryBreakdown>
    ) {
        val idx = inList.indexOfFirst { it.normalizedKey == normalizedKey }
        if (idx < 0) return
        val targetIndex = (baseCategoryHeaderCount + idx).coerceAtLeast(0)
        val alreadyVisible = listState.layoutInfo.visibleItemsInfo.any { it.index == targetIndex }
        if (alreadyVisible) return
        val scrollTarget = (targetIndex - 2).coerceAtLeast(6)
        scope.launch {
            listState.animateScrollToItem(
                index = scrollTarget,
                scrollOffset = 0
            )
        }
    }

    // Modal Bottom Sheets
    if (showPeriodSheet) {
        SelectPeriodBottomSheet(
            initialIsAllTime = settings.summaryIsAllTime && focusedPeriodOverride == null,
            initialCycleCount = settings.summaryCycleCount,
            initialCycleUnit = settings.summaryCycleUnit,
            initialAnchorEpochDay = settings.summaryCycleStartEpochDay,
            onDismiss = { showPeriodSheet = false },
            onApply = { isAllTime, count, unit, anchorDay ->
                focusedPeriodOverride = null
                filterState = filterState.copy(customStartMillis = null, customEndMillisExclusive = null)
                onSavePeriodConfig(isAllTime, count, unit, anchorDay)
            }
        )
    }

    if (showFilterSheet) {
        SummaryFilterBottomSheet(
            initialFilter = filterState,
            initialIncludeSavings = settings.summaryIncludeSavingsInOutgoing,
            initialIncludeTransfers = settings.summaryIncludeTransfersInOutgoing,
            accounts = state.accounts,
            categoryOptions = categoryOptions,
            onDismiss = { showFilterSheet = false },
            onApply = { newFilter, incSavings, incTransfers ->
                filterState = newFilter
                if (newFilter.customStartMillis != null || newFilter.customEndMillisExclusive != null) {
                    focusedPeriodOverride = null
                }
                onSaveClassificationOptions(incSavings, incTransfers)
            }
        )
    }

    if (showHistoryOptionsSheet) {
        HistoryChartOptionsSheet(
            currentMode = settings.summaryHistoryChartMode,
            includeSavings = settings.summaryIncludeSavingsInOutgoing,
            includeTransfers = settings.summaryIncludeTransfersInOutgoing,
            onSelectMode = onSaveHistoryChartMode,
            onToggleClassification = onSaveClassificationOptions,
            onDismiss = { showHistoryOptionsSheet = false }
        )
    }

    if (activeDrillDown != null) {
        CategoryDrillDownSheet(
            breakdown = activeDrillDown,
            periodLabel = snapshot.activeWindow?.shortRangeLabel ?: periodButtonLabel,
            isIncoming = drillDownIsIncoming,
            accountMap = accountMap,
            currCfg = currCfg,
            dtCfg = dtCfg,
            onEditTransaction = { tx -> onEditTransaction(tx) },
            onDismiss = { drillDownCategoryKey = null }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Top Bar + Bold Title + Segmented Switcher
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    GlassSurface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptics.tap()
                                onBack()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassSurface(
                            shape = CircleShape,
                            color = if (searchExpanded || filterState.searchQuery.isNotBlank()) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptics.tap()
                                    if (searchExpanded && filterState.searchQuery.isNotBlank()) {
                                        filterState = filterState.copy(searchQuery = "")
                                    }
                                    searchExpanded = !searchExpanded
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                    contentDescription = if (searchExpanded) "Close search" else "Search",
                                    tint = if (searchExpanded || filterState.searchQuery.isNotBlank()) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }

                        GlassSurface(
                            shape = CircleShape,
                            color = if (filterState.activeFilterCount > 0) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptics.tap()
                                    showFilterSheet = true
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                BadgedBox(
                                    badge = {
                                        if (filterState.activeFilterCount > 0) {
                                            Badge(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ) {
                                                Text(filterState.activeFilterCount.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FilterList,
                                        contentDescription = "Filters",
                                        tint = if (filterState.activeFilterCount > 0) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = searchExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    OutlinedTextField(
                        value = filterState.searchQuery,
                        onValueChange = { filterState = filterState.copy(searchQuery = it) },
                        placeholder = { Text("Search transactions or categories…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (filterState.searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.clickable {
                                        filterState = filterState.copy(searchQuery = "")
                                    }
                                )
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(ExpressiveRadii.Pill),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = stringResource(R.string.summary_title),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                // Segmented Pill Mode Switcher: Current | History
                SummarySegmentedPill(
                    selectedIndex = if (tabMode == SummaryTabMode.CURRENT) 0 else 1,
                    leftLabel = "Current",
                    leftIcon = Icons.Rounded.CalendarMonth,
                    rightLabel = "History",
                    rightIcon = Icons.Rounded.History,
                    onSelect = { index ->
                        val next = if (index == 0) SummaryTabMode.CURRENT else SummaryTabMode.HISTORY
                        if (next != tabMode) {
                            haptics.tick()
                            tabMode = next
                        }
                    }
                )
            }

            if (tabMode == SummaryTabMode.CURRENT) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 0. Period Selector Pill & Active Filter Badges
                    item(key = "period_controls") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassSurface(
                                shape = RoundedCornerShape(ExpressiveRadii.Pill),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                                    .clickable {
                                        haptics.tap()
                                        showPeriodSheet = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = periodButtonLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            if (focusedPeriodOverride != null) {
                                GlassSurface(
                                    shape = RoundedCornerShape(ExpressiveRadii.Pill),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                                        .clickable {
                                            haptics.tick()
                                            focusedPeriodOverride = null
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = focusedPeriodOverride!!.shortRangeLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear focused period",
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (filterState.quickTypeFilter != SummaryQuickTypeFilter.ALL) {
                                val quickLabel = if (filterState.quickTypeFilter == SummaryQuickTypeFilter.EXPENSE_ONLY) {
                                    "Expense only"
                                } else {
                                    "Income only"
                                }
                                GlassSurface(
                                    shape = RoundedCornerShape(ExpressiveRadii.Pill),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                                        .clickable {
                                            haptics.tick()
                                            filterState = filterState.copy(quickTypeFilter = SummaryQuickTypeFilter.ALL)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(text = quickLabel, style = MaterialTheme.typography.labelMedium)
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear", modifier = Modifier.size(14.dp))
                                    }
                                }
                            }

                            if (filterState.activeFilterCount > 0) {
                                GlassSurface(
                                    shape = RoundedCornerShape(ExpressiveRadii.Pill),
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                                        .clickable {
                                            haptics.tick()
                                            filterState = filterState.copy(
                                                selectedAccountIds = emptySet(),
                                                selectedCategoryKeys = emptySet(),
                                                selectedTypes = emptySet(),
                                                customStartMillis = null,
                                                customEndMillisExclusive = null
                                            )
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${filterState.activeFilterCount} filter${if (filterState.activeFilterCount == 1) "" else "s"}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear filters",
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 1. Hero Net Total Card
                    item(key = "hero_net_total") {
                        val isPositive = SpendingSummaryEngine.isNonNegative(snapshot.netTotal)
                        val heroAccent = if (isPositive) SageBright else CoralPrimary
                        val amountText = CurrencyFormatter.formatAmount(
                            amount = snapshot.netTotal,
                            config = currCfg,
                            showSign = false
                        )
                        ScallopedHeroCard(
                            accentColor = heroAccent,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Net Total",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (!settings.summaryIsAllTime || focusedPeriodOverride != null) {
                                        snapshot.activeWindow?.shortRangeLabel?.let { lbl ->
                                            Text(
                                                text = lbl,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    NetTotalDisplay(
                                        text = amountText,
                                        isPositive = isPositive,
                                        positiveColor = SageBright,
                                        negativeColor = CoralPrimary,
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-0.5).sp
                                        ),
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Text(
                                        text = currCfg.currencyCode,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                }

                                Text(
                                    text = "${snapshot.totalTransactionCount} ${if (snapshot.totalTransactionCount == 1) "transaction" else "transactions"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // 2. Expense vs. Income Summary Row Card
                    item(key = "expense_income_card") {
                        GlassSurface(
                            shape = RoundedCornerShape(ExpressiveRadii.Card),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                SummaryDirectionRow(
                                    label = "Expense",
                                    count = snapshot.expenseCount,
                                    amountText = CurrencyFormatter.formatAmountAuto(snapshot.expenseTotal, currCfg),
                                    accentColor = CoralPrimary,
                                    selected = filterState.quickTypeFilter == SummaryQuickTypeFilter.EXPENSE_ONLY,
                                    onClick = {
                                        haptics.tick()
                                        val nextFilter = if (filterState.quickTypeFilter == SummaryQuickTypeFilter.EXPENSE_ONLY) {
                                            SummaryQuickTypeFilter.ALL
                                        } else {
                                            SummaryQuickTypeFilter.EXPENSE_ONLY
                                        }
                                        filterState = filterState.copy(quickTypeFilter = nextFilter)
                                        if (nextFilter == SummaryQuickTypeFilter.EXPENSE_ONLY) {
                                            showIncomingBreakdown = false
                                            selectedCategoryKey = null
                                        }
                                    }
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                SummaryDirectionRow(
                                    label = "Income",
                                    count = snapshot.incomeCount,
                                    amountText = CurrencyFormatter.formatAmountAuto(snapshot.incomeTotal, currCfg),
                                    accentColor = SageBright,
                                    selected = filterState.quickTypeFilter == SummaryQuickTypeFilter.INCOME_ONLY,
                                    onClick = {
                                        haptics.tick()
                                        val nextFilter = if (filterState.quickTypeFilter == SummaryQuickTypeFilter.INCOME_ONLY) {
                                            SummaryQuickTypeFilter.ALL
                                        } else {
                                            SummaryQuickTypeFilter.INCOME_ONLY
                                        }
                                        filterState = filterState.copy(quickTypeFilter = nextFilter)
                                        if (nextFilter == SummaryQuickTypeFilter.INCOME_ONLY) {
                                            showIncomingBreakdown = true
                                            selectedCategoryKey = null
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // 3. Interactive Balance / Cash Flow Line Chart
                    item(key = "line_chart") {
                        InteractiveBalanceLineChart(
                            points = snapshot.balanceSeries,
                            isPositiveOverall = SpendingSummaryEngine.isNonNegative(snapshot.netTotal),
                            currCfg = currCfg,
                            dtCfg = dtCfg
                        )
                    }

                    // 4. Stacked Category Comparison Bar Card
                    item(key = "stacked_bars") {
                        StackedComparisonBarsCard(
                            outgoingTotal = snapshot.expenseTotal,
                            incomingTotal = snapshot.incomeTotal,
                            outgoingCategories = snapshot.outgoingCategories,
                            incomingCategories = snapshot.incomingCategories,
                            selectedCategoryKey = selectedCategoryKey,
                            selectedDirectionIsIncoming = showIncomingBreakdown,
                            currCfg = currCfg,
                            onSelectCategory = { key, isIncoming ->
                                val already = selectedCategoryKey == key && showIncomingBreakdown == isIncoming
                                showIncomingBreakdown = isIncoming
                                selectedCategoryKey = if (already) null else key
                                if (!already) {
                                    val targetList = if (isIncoming) snapshot.incomingCategories else snapshot.outgoingCategories
                                    scrollToCategoryRow(key, targetList)
                                }
                            }
                        )
                    }

                    // 5. Outgoing / Incoming Segmented Toggle
                    item(key = "direction_toggle") {
                        SummarySegmentedPill(
                            selectedIndex = if (showIncomingBreakdown) 1 else 0,
                            leftLabel = "Outgoing",
                            leftIcon = null,
                            rightLabel = "Incoming",
                            rightIcon = null,
                            onSelect = { idx ->
                                val inc = idx == 1
                                if (inc != showIncomingBreakdown) {
                                    haptics.tick()
                                    showIncomingBreakdown = inc
                                    selectedCategoryKey = null
                                }
                            }
                        )
                    }

                    // 6. Interactive Donut Chart with Perimeter Category Icon Callouts
                    item(key = "donut_card") {
                        GlassSurface(
                            shape = RoundedCornerShape(ExpressiveRadii.Card),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (showIncomingBreakdown) "Incoming Breakdown" else "Outgoing Breakdown",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Tap slice or icon",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                InteractiveDonutWithCallouts(
                                    categories = breakdownList,
                                    totalAmount = breakdownTotal,
                                    isIncoming = showIncomingBreakdown,
                                    selectedCategoryKey = selectedCategoryKey,
                                    currCfg = currCfg,
                                    onSelectCategory = { key ->
                                        selectedCategoryKey = key
                                        if (key != null) {
                                            scrollToCategoryRow(key, breakdownList)
                                        }
                                    }
                                )
                                val selectedCat = selectedCategoryKey?.let { k ->
                                    breakdownList.firstOrNull { it.normalizedKey == k }
                                }
                                if (selectedCat != null) {
                                    TextButton(onClick = {
                                        haptics.tap()
                                        drillDownIsIncoming = showIncomingBreakdown
                                        drillDownCategoryKey = selectedCat.normalizedKey
                                    }) {
                                        Text(
                                            text = "Inspect ${selectedCat.name} (${selectedCat.txCount})",
                                            fontWeight = FontWeight.Bold
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 7. Breakdown Header
                    item(key = "breakdown_title") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Categories (${breakdownList.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tap row to drill down",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // 8..N Category Breakdown Rows
                    if (breakdownList.isEmpty()) {
                        item(key = "breakdown_empty") {
                            GlassSurface(
                                shape = RoundedCornerShape(ExpressiveRadii.GridTile),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No matching categories for this period & filter.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = breakdownList,
                            key = { _, item -> "${if (showIncomingBreakdown) "in" else "out"}_${item.normalizedKey}" }
                        ) { _, item ->
                            val isSelected = selectedCategoryKey == item.normalizedKey
                            val dirWord = if (showIncomingBreakdown) "incoming" else "outgoing"
                            val dirArrow = if (showIncomingBreakdown) "▲" else "▼"
                            val amountColor = if (showIncomingBreakdown) SageBright else CoralPrimary
                            val tint = Color(item.colorHex)

                            GlassSurface(
                                shape = RoundedCornerShape(ExpressiveRadii.GridTile),
                                color = if (isSelected) tint.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                width = 1.5.dp,
                                                color = tint.copy(alpha = 0.7f),
                                                shape = RoundedCornerShape(ExpressiveRadii.GridTile)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clip(RoundedCornerShape(ExpressiveRadii.GridTile))
                                    .clickable {
                                        haptics.tap()
                                        selectedCategoryKey = item.normalizedKey
                                        drillDownIsIncoming = showIncomingBreakdown
                                        drillDownCategoryKey = item.normalizedKey
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CategoryIconBadge(
                                        iconKey = item.iconKey,
                                        tint = tint,
                                        size = 44.dp,
                                        iconSize = 22.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = SpendingSummaryEngine.formatSharePercentage(item.percentage, dirWord),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "$dirArrow ${CurrencyFormatter.formatAmountAuto(item.totalAmount, currCfg)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = amountColor
                                        )
                                        Text(
                                            text = "${item.txCount} ${if (item.txCount == 1) "transaction" else "transactions"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Action: View All Transactions
                    item(key = "view_all_tx_btn") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    haptics.tap()
                                    val win = snapshot.activeWindow
                                    if (win != null && !win.isAllTime) {
                                        onViewAllTransactions(
                                            win.startMillis,
                                            win.endMillisExclusive,
                                            win.shortRangeLabel
                                        )
                                    } else {
                                        onViewAllTransactions(null, null, null)
                                    }
                                },
                                shape = RoundedCornerShape(ExpressiveRadii.Pill),
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                            ) {
                                Text("View All Transactions", fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            } else {
                // Mode B: History Tab (Month-wise / Cycle Breakdown)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Cycle Control Row
                    item(key = "history_controls") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassSurface(
                                shape = RoundedCornerShape(ExpressiveRadii.Pill),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                                    .clickable {
                                        haptics.tap()
                                        showPeriodSheet = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Autorenew,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = settings.summaryCycleUnit.formatCycle(settings.summaryCycleCount),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            GlassSurface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        haptics.tap()
                                        showHistoryOptionsSheet = true
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = "Chart options",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Free Interactive Historical Trend Chart
                    item(key = "history_chart") {
                        HistoricalSummaryTrendChart(
                            periodsReverseChron = snapshot.historyPeriods,
                            mode = settings.summaryHistoryChartMode,
                            currCfg = currCfg,
                            cycleUnit = settings.summaryCycleUnit
                        )
                    }

                    // Month-wise / Period History Cards
                    itemsIndexed(
                        items = snapshot.historyPeriods,
                        key = { _, item -> "hist_${item.window.startMillis}" }
                    ) { _, period ->
                        HistoricalPeriodCard(
                            period = period,
                            currCfg = currCfg,
                            onClick = {
                                haptics.tap()
                                focusedPeriodOverride = period.window
                                filterState = filterState.copy(
                                    customStartMillis = null,
                                    customEndMillisExclusive = null,
                                    quickTypeFilter = SummaryQuickTypeFilter.ALL
                                )
                                selectedCategoryKey = null
                                tabMode = SummaryTabMode.CURRENT
                            }
                        )
                    }

                    // Pagination: View More
                    if (snapshot.hasMoreHistory) {
                        item(key = "history_view_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.tap()
                                        historyLimit += 6
                                    },
                                    shape = RoundedCornerShape(ExpressiveRadii.Pill),
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp)
                                ) {
                                    Text("View More", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Anchored Bottom-Right + FAB
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
        ) {
            AriExpressiveFab(onClick = onAddTransaction)
        }
    }
}

@Composable
private fun SummarySegmentedPill(
    selectedIndex: Int,
    leftLabel: String,
    leftIcon: ImageVector?,
    rightLabel: String,
    rightIcon: ImageVector?,
    onSelect: (Int) -> Unit
) {
    GlassSurface(
        shape = RoundedCornerShape(ExpressiveRadii.Pill),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SegmentOption(
                label = leftLabel,
                icon = leftIcon,
                selected = selectedIndex == 0,
                onClick = { onSelect(0) },
                modifier = Modifier.weight(1f)
            )
            SegmentOption(
                label = rightLabel,
                icon = rightIcon,
                selected = selectedIndex == 1,
                onClick = { onSelect(1) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SegmentOption(
    label: String,
    icon: ImageVector?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        shape = RoundedCornerShape(ExpressiveRadii.Pill),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        modifier = modifier
            .clip(RoundedCornerShape(ExpressiveRadii.Pill))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SummaryDirectionRow(
    label: String,
    count: Int,
    amountText: String,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) accentColor.copy(alpha = 0.10f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) {
                    append(label)
                }
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                    append("  (×$count)")
                }
            },
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = amountText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = accentColor
        )
    }
}

@Composable
private fun HistoricalPeriodCard(
    period: HistoricalPeriodSummary,
    currCfg: CurrencyFormatConfig,
    onClick: () -> Unit
) {
    val isPositive = SpendingSummaryEngine.isNonNegative(period.netTotal)
    val netText = CurrencyFormatter.formatAmountAuto(period.netTotal, currCfg, showSign = false)

    GlassSurface(
        shape = RoundedCornerShape(ExpressiveRadii.Card),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ExpressiveRadii.Card))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = period.window.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${period.window.shortRangeLabel} • ${period.txCount} tx",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                NetTotalDisplay(
                    text = netText,
                    isPositive = isPositive,
                    positiveColor = SageBright,
                    negativeColor = CoralPrimary,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "▼ ${CurrencyFormatter.formatAmountAuto(period.expenseTotal, currCfg)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = CoralPrimary
                )
                Text(
                    text = "▲ ${CurrencyFormatter.formatAmountAuto(period.incomeTotal, currCfg)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = SageBright
                )
            }
        }
    }
}
