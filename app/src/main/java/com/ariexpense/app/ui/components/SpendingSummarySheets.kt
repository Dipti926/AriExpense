package com.ariexpense.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Attachment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.local.AccountEntity
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.settings.SummaryCycleUnit
import com.ariexpense.app.data.settings.SummaryHistoryChartMode
import com.ariexpense.app.ui.state.SpendingSummaryEngine
import com.ariexpense.app.ui.state.SummaryCategoryBreakdown
import com.ariexpense.app.ui.state.SummaryCategoryOption
import com.ariexpense.app.ui.state.SummaryFilterState
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateTimeConfig
import com.ariexpense.app.util.DateUtils
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Modal bottom sheet for selecting All Time or a custom recurring cycle
 * (Every [count] [unit], beginning [date]) with live period preview.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectPeriodBottomSheet(
    initialIsAllTime: Boolean,
    initialCycleCount: Int,
    initialCycleUnit: SummaryCycleUnit,
    initialAnchorEpochDay: Long,
    onDismiss: () -> Unit,
    onApply: (isAllTime: Boolean, cycleCount: Int, cycleUnit: SummaryCycleUnit, anchorEpochDay: Long) -> Unit
) {
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val zone = ZoneId.systemDefault()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isAllTime by remember { mutableStateOf(initialIsAllTime) }
    var cycleCount by remember { mutableIntStateOf(initialCycleCount.coerceIn(1, 12)) }
    var cycleUnit by remember { mutableStateOf(initialCycleUnit) }
    var anchorDate by remember { mutableStateOf(LocalDate.ofEpochDay(initialAnchorEpochDay)) }
    var showDatePicker by remember { mutableStateOf(false) }

    val previewWindow = remember(cycleCount, cycleUnit, anchorDate) {
        SpendingSummaryEngine.computeCurrentPeriodWindow(
            cycleCount = cycleCount,
            cycleUnit = cycleUnit,
            anchorDate = anchorDate,
            today = LocalDate.now(),
            zoneId = zone
        )
    }

    if (showDatePicker) {
        AriDatePickerHost(
            currentMillis = anchorDate.atStartOfDay(zone).toInstant().toEpochMilli(),
            onDismiss = { showDatePicker = false },
            onPicked = { pickedMs ->
                anchorDate = Instant.ofEpochMilli(pickedMs).atZone(zone).toLocalDate()
                isAllTime = false
                showDatePicker = false
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Select Period",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Quick preset chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = isAllTime,
                    onClick = {
                        haptics.tick()
                        isAllTime = true
                    },
                    label = { Text("All Time") },
                    shape = RoundedCornerShape(ExpressiveRadii.Pill)
                )
                listOf(
                    Triple("1M", 1, SummaryCycleUnit.MONTH),
                    Triple("3M", 3, SummaryCycleUnit.MONTH),
                    Triple("6M", 6, SummaryCycleUnit.MONTH),
                    Triple("1Y", 1, SummaryCycleUnit.YEAR)
                ).forEach { (label, cnt, unit) ->
                    val active = !isAllTime && cycleCount == cnt && cycleUnit == unit
                    FilterChip(
                        selected = active,
                        onClick = {
                            haptics.tick()
                            isAllTime = false
                            cycleCount = cnt
                            cycleUnit = unit
                        },
                        label = { Text(label) },
                        shape = RoundedCornerShape(ExpressiveRadii.Pill)
                    )
                }
            }

            // Rounded Cycle container
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Cycle",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Every [ - 1 + ] [ month ▾ ]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Every",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(ExpressiveRadii.Pill),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (cycleCount > 1) {
                                            haptics.tick()
                                            cycleCount--
                                            isAllTime = false
                                        }
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease cycle count", modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = cycleCount.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                IconButton(
                                    onClick = {
                                        if (cycleCount < 12) {
                                            haptics.tick()
                                            cycleCount++
                                            isAllTime = false
                                        }
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase cycle count", modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        ExpressivePillDropdown(
                            selected = cycleUnit,
                            options = SummaryCycleUnit.entries,
                            labelFor = { if (cycleCount == 1) it.singular else it.plural },
                            onSelect = { unit ->
                                cycleUnit = unit
                                isAllTime = false
                            }
                        )
                    }

                    // beginning [ Jun 1, 2025 ]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "beginning",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(ExpressiveRadii.Pill),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                                .clickable {
                                    haptics.tap()
                                    showDatePicker = true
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
                                    text = DateUtils.formatLocalDate(anchorDate, settings.dateFormatStyle),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Text(
                        text = if (isAllTime) {
                            "Showing all recorded transactions (History uses Every ${cycleUnit.formatCycle(cycleCount)})"
                        } else {
                            "Current period: ${previewWindow.shortRangeLabel}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(ExpressiveRadii.Button),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        haptics.confirm()
                        onApply(isAllTime, cycleCount, cycleUnit, anchorDate.toEpochDay())
                        onDismiss()
                    },
                    shape = RoundedCornerShape(ExpressiveRadii.Button),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Apply", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Multi-filter modal bottom sheet for Accounts, deduplicated Categories, Transaction Types,
 * custom Date Range, and Savings/Transfer inclusion toggles.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SummaryFilterBottomSheet(
    initialFilter: SummaryFilterState,
    initialIncludeSavings: Boolean,
    initialIncludeTransfers: Boolean,
    accounts: List<AccountEntity>,
    categoryOptions: List<SummaryCategoryOption>,
    onDismiss: () -> Unit,
    onApply: (
        filter: SummaryFilterState,
        includeSavings: Boolean,
        includeTransfers: Boolean
    ) -> Unit
) {
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val zone = ZoneId.systemDefault()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedAccountIds by remember { mutableStateOf(initialFilter.selectedAccountIds) }
    var selectedCategoryKeys by remember { mutableStateOf(initialFilter.selectedCategoryKeys) }
    var selectedTypes by remember { mutableStateOf(initialFilter.selectedTypes) }
    var customStartMillis by remember { mutableStateOf(initialFilter.customStartMillis) }
    var customEndMillisExclusive by remember { mutableStateOf(initialFilter.customEndMillisExclusive) }
    var includeSavings by remember { mutableStateOf(initialIncludeSavings) }
    var includeTransfers by remember { mutableStateOf(initialIncludeTransfers) }

    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }

    if (pickingStartDate) {
        val seed = customStartMillis ?: LocalDate.now().withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
        AriDatePickerHost(
            currentMillis = seed,
            onDismiss = { pickingStartDate = false },
            onPicked = { ms ->
                val pickedDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
                customStartMillis = pickedDate.atStartOfDay(zone).toInstant().toEpochMilli()
                pickingStartDate = false
            }
        )
    }

    if (pickingEndDate) {
        val seed = customEndMillisExclusive?.let { it - 86_400_000L } ?: System.currentTimeMillis()
        AriDatePickerHost(
            currentMillis = seed,
            onDismiss = { pickingEndDate = false },
            onPicked = { ms ->
                val pickedDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
                customEndMillisExclusive = pickedDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                pickingEndDate = false
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Filter Summary",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                TextButton(onClick = {
                    haptics.tap()
                    selectedAccountIds = emptySet()
                    selectedCategoryKeys = emptySet()
                    selectedTypes = emptySet()
                    customStartMillis = null
                    customEndMillisExclusive = null
                }) {
                    Text("Reset All")
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Transaction Types
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Transaction Type",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TransactionType.entries.forEach { type ->
                            val selected = type in selectedTypes
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    haptics.tick()
                                    selectedTypes = if (selected) selectedTypes - type else selectedTypes + type
                                },
                                label = { Text(type.label) },
                                shape = RoundedCornerShape(ExpressiveRadii.Pill)
                            )
                        }
                    }
                }

                // Classification switches
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        FilterSwitchLine(
                            title = "Include Savings in Outgoing",
                            subtitle = "Count savings contributions in expenses & net total",
                            checked = includeSavings,
                            onCheckedChange = { includeSavings = it }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        FilterSwitchLine(
                            title = "Include Transfers in Outgoing",
                            subtitle = "Count account transfers inside outgoing totals",
                            checked = includeTransfers,
                            onCheckedChange = { includeTransfers = it }
                        )
                    }
                }

                // Custom Date Range
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Custom Date Range",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DateFilterChipButton(
                            label = "From",
                            valueText = customStartMillis?.let {
                                DateUtils.formatLocalDate(
                                    Instant.ofEpochMilli(it).atZone(zone).toLocalDate(),
                                    settings.dateFormatStyle
                                )
                            } ?: "Any",
                            onClick = { pickingStartDate = true },
                            onClear = if (customStartMillis != null) {
                                { customStartMillis = null }
                            } else null,
                            modifier = Modifier.weight(1f)
                        )
                        DateFilterChipButton(
                            label = "To",
                            valueText = customEndMillisExclusive?.let {
                                DateUtils.formatLocalDate(
                                    Instant.ofEpochMilli(it).atZone(zone).toLocalDate().minusDays(1),
                                    settings.dateFormatStyle
                                )
                            } ?: "Any",
                            onClick = { pickingEndDate = true },
                            onClear = if (customEndMillisExclusive != null) {
                                { customEndMillisExclusive = null }
                            } else null,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Accounts
                if (accounts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Accounts",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            accounts.forEach { acc ->
                                val selected = acc.id in selectedAccountIds
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        haptics.tick()
                                        selectedAccountIds = if (selected) selectedAccountIds - acc.id else selectedAccountIds + acc.id
                                    },
                                    label = { Text(acc.name) },
                                    shape = RoundedCornerShape(ExpressiveRadii.Pill)
                                )
                            }
                        }
                    }
                }

                // Categories (deduplicated)
                if (categoryOptions.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Categories",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            categoryOptions.forEach { cat ->
                                val selected = cat.normalizedKey in selectedCategoryKeys
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        haptics.tick()
                                        selectedCategoryKeys = if (selected) {
                                            selectedCategoryKeys - cat.normalizedKey
                                        } else {
                                            selectedCategoryKeys + cat.normalizedKey
                                        }
                                    },
                                    label = { Text(cat.name) },
                                    shape = RoundedCornerShape(ExpressiveRadii.Pill)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(ExpressiveRadii.Button),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        haptics.confirm()
                        onApply(
                            initialFilter.copy(
                                selectedAccountIds = selectedAccountIds,
                                selectedCategoryKeys = selectedCategoryKeys,
                                selectedTypes = selectedTypes,
                                customStartMillis = customStartMillis,
                                customEndMillisExclusive = customEndMillisExclusive
                            ),
                            includeSavings,
                            includeTransfers
                        )
                        onDismiss()
                    },
                    shape = RoundedCornerShape(ExpressiveRadii.Button),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Apply", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun FilterSwitchLine(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        ExpressiveSettingsSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun DateFilterChipButton(
    label: String,
    valueText: String,
    onClick: () -> Unit,
    onClear: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val haptics = LocalAriHaptics.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                haptics.tap()
                onClick()
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onClear != null) {
                IconButton(onClick = {
                    haptics.tick()
                    onClear()
                }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear $label date", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

/**
 * Tune/sliders sheet for configuring the History tab chart mode and classification toggles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryChartOptionsSheet(
    currentMode: SummaryHistoryChartMode,
    includeSavings: Boolean,
    includeTransfers: Boolean,
    onSelectMode: (SummaryHistoryChartMode) -> Unit,
    onToggleClassification: (includeSavings: Boolean, includeTransfers: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalAriHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "History Chart Options",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    SummaryHistoryChartMode.entries.forEachIndexed { idx, mode ->
                        val selected = mode == currentMode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics.tick()
                                    onSelectMode(mode)
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (mode == SummaryHistoryChartMode.INCOME_VS_EXPENSE) {
                                        "Side-by-side rounded bars comparing outgoing & incoming"
                                    } else {
                                        "Smooth trend line tracking net savings across periods"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        if (idx == 0) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    FilterSwitchLine(
                        title = "Include Savings in Outgoing",
                        subtitle = "Reflect savings contributions in period history",
                        checked = includeSavings,
                        onCheckedChange = { onToggleClassification(it, includeTransfers) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    FilterSwitchLine(
                        title = "Include Transfers in Outgoing",
                        subtitle = "Reflect account transfers in period history",
                        checked = includeTransfers,
                        onCheckedChange = { onToggleClassification(includeSavings, it) }
                    )
                }
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(ExpressiveRadii.Button),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Live drill-down modal bottom sheet displaying all transactions for a tapped category
 * in the active Summary period. Tapping any row edits/deletes it live.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDrillDownSheet(
    breakdown: SummaryCategoryBreakdown,
    periodLabel: String,
    isIncoming: Boolean,
    accountMap: Map<String, AccountEntity>,
    currCfg: CurrencyFormatConfig,
    dtCfg: DateTimeConfig,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalAriHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = if (isIncoming) SageBright else CoralPrimary
    val dirArrow = if (isIncoming) "▲" else "▼"
    val dirWord = if (isIncoming) "incoming" else "outgoing"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryIconBadge(
                    iconKey = breakdown.iconKey,
                    tint = Color(breakdown.colorHex),
                    size = 46.dp,
                    iconSize = 24.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = breakdown.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$periodLabel • ${SpendingSummaryEngine.formatSharePercentage(breakdown.percentage, dirWord)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$dirArrow ${CurrencyFormatter.formatAmountAuto(breakdown.totalAmount, currCfg)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                    Text(
                        text = "${breakdown.txCount} ${if (breakdown.txCount == 1) "transaction" else "transactions"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(breakdown.transactions, key = { it.id }) { tx ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                haptics.tap()
                                onEditTransaction(tx)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = tx.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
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
                                val accName = accountMap[tx.accountId]?.name ?: "Account"
                                Text(
                                    text = "${DateUtils.formatDate(tx.timestamp, dtCfg)} • $accName",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = CurrencyFormatter.formatAmountAuto(tx.amount, currCfg),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                }
            }
        }
    }
}
