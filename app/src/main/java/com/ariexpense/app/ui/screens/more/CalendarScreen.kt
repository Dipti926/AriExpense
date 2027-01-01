package com.ariexpense.app.ui.screens.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.ui.components.CategoryIconBadge
import com.ariexpense.app.ui.components.GlassBottomSheet
import com.ariexpense.app.ui.components.GlassDropdownMenu
import com.ariexpense.app.ui.components.GlassSurface
import com.ariexpense.app.ui.state.CalendarDaySummary
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.state.buildCalendarMonthGrid
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateUtils
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onAddTransactionForDate: (Long) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
    val today = remember { LocalDate.now() }
    val currentYm = remember { YearMonth.from(today) }

    var selectedMonth by remember { mutableStateOf(currentYm) }
    var selectedDay by remember { mutableStateOf<LocalDate?>(today) }
    var showDaySheet by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }
    var accountFilterId by remember { mutableStateOf<String?>(null) }

    val monthList = remember(currentYm) {
        (-12..3).map { currentYm.plusMonths(it.toLong()) }
    }
    val tabListState = rememberLazyListState(initialFirstVisibleItemIndex = 11)

    val grid = remember(
        selectedMonth, state.transactions, settings.firstWeekday, searchQuery, accountFilterId
    ) {
        buildCalendarMonthGrid(
            yearMonth = selectedMonth,
            transactions = state.transactions,
            firstWeekday = settings.firstWeekday,
            searchQuery = searchQuery,
            accountFilterId = accountFilterId
        )
    }

    val accountMap = remember(state.accounts) { state.accounts.associateBy { it.id } }
    val categoryMap = remember(state.categories) { state.categories.associateBy { it.id } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    haptics.confirm()
                    val targetDate = selectedDay ?: today
                    val millis = targetDate.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    onAddTransactionForDate(millis)
                },
                shape = RoundedCornerShape(ExpressiveRadii.Fab),
                containerColor = cs.primary,
                contentColor = cs.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add transaction")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    haptics.tap()
                    onBack()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onBackground)
                }
                Text(
                    text = "Calendar",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onBackground,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    haptics.tap()
                    showSearch = !showSearch
                    if (!showSearch) searchQuery = ""
                }) {
                    Icon(
                        if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = cs.onBackground
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Menu", tint = cs.onBackground)
                    }
                    GlassDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Jump to Today") },
                            onClick = {
                                selectedMonth = currentYm
                                selectedDay = today
                                menuExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (accountFilterId == null) "All Accounts ✓" else "All Accounts") },
                            onClick = {
                                accountFilterId = null
                                menuExpanded = false
                            }
                        )
                        state.accounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text(if (accountFilterId == acc.id) "${acc.name} ✓" else acc.name) },
                                onClick = {
                                    accountFilterId = acc.id
                                    menuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            if (showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter calendar days by title or note") },
                    singleLine = true,
                    shape = RoundedCornerShape(ExpressiveRadii.Pill),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
            }

            if (accountFilterId != null) {
                Text(
                    text = "Filtered by: ${accountMap[accountFilterId]?.name.orEmpty()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.primary,
                    modifier = Modifier.padding(start = 6.dp, bottom = 4.dp)
                )
            }

            // Horizontally scrollable month tabs with underline
            LazyRow(
                state = tabListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                items(monthList, key = { it.toString() }) { ym ->
                    val isSelected = ym == selectedMonth
                    val label = if (ym.year == currentYm.year) {
                        ym.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                    } else {
                        "${ym.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)} ${ym.year}"
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                haptics.tick()
                                selectedMonth = ym
                            }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (isSelected) cs.onBackground else cs.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .height(3.dp)
                                .width(if (isSelected) 36.dp else 0.dp)
                                .clip(CircleShape)
                                .background(cs.primary)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Monthly summary pill
            GlassSurface(
                shape = RoundedCornerShape(ExpressiveRadii.Pill),
                color = cs.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "▼ ${CurrencyFormatter.formatCompactAmount(grid.totalExpense, currCfg)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = CoralPrimary
                    )
                    Text(
                        text = "▲ ${CurrencyFormatter.formatCompactAmount(grid.totalIncome, currCfg)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = SageBright
                    )
                    Text(
                        text = "= ${CurrencyFormatter.formatCompactAmount(grid.totalNet, currCfg)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (grid.totalNet >= 0) SageBright else CoralPrimary
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Weekday headers
            Row(modifier = Modifier.fillMaxWidth()) {
                grid.weekdayHeaders.forEach { dow ->
                    Text(
                        text = dow.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).take(2),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // 7-column calendar grid
            val weeks = grid.days.chunked(7)
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 96.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(weeks) { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        week.forEach { day ->
                            CalendarDayCell(
                                day = day,
                                isToday = day.date == today,
                                isSelected = day.date == selectedDay,
                                currCfg = currCfg,
                                onClick = {
                                    haptics.tap()
                                    selectedDay = day.date
                                    if (!day.isCurrentMonth) {
                                        selectedMonth = YearMonth.from(day.date)
                                    }
                                    showDaySheet = true
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    val activeDay = selectedDay
    if (showDaySheet && activeDay != null) {
        val dayTxs = remember(state.transactions, activeDay, searchQuery, accountFilterId) {
            val q = searchQuery.trim().lowercase(Locale.ENGLISH)
            state.transactions.filter { tx ->
                DateUtils.toLocalDate(tx.timestamp) == activeDay &&
                    (accountFilterId == null || tx.accountId == accountFilterId || tx.toAccountId == accountFilterId) &&
                    (q.isEmpty() || tx.title.lowercase(Locale.ENGLISH).contains(q) || tx.notes.lowercase(Locale.ENGLISH).contains(q))
            }.sortedByDescending { it.timestamp }
        }
        val dayLabel = activeDay.format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.ENGLISH))
        GlassBottomSheet(
            onDismissRequest = { showDaySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = cs.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = cs.onSurface
                        )
                        Text(
                            text = "${dayTxs.size} transaction${if (dayTxs.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            showDaySheet = false
                            val millis = activeDay.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            onAddTransactionForDate(millis)
                        },
                        shape = RoundedCornerShape(ExpressiveRadii.Pill)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
                if (dayTxs.isEmpty()) {
                    Text(
                        text = "No transactions recorded on this date.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 18.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                    ) {
                        items(dayTxs, key = { it.id }) { tx ->
                            val cat = categoryMap[tx.categoryId]
                            val isIncome = tx.type == TransactionType.INCOME.name
                            GlassSurface(
                                shape = RoundedCornerShape(18.dp),
                                color = cs.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        showDaySheet = false
                                        onEditTransaction(tx)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CategoryIconBadge(
                                        iconKey = cat?.iconKey ?: "receipt_long",
                                        tint = Color(cat?.colorHex ?: 0xFF7B8596L),
                                        size = 38.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tx.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = accountMap[tx.accountId]?.name ?: cat?.name ?: tx.type,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        text = "${if (isIncome) "▲ " else "▼ "}${CurrencyFormatter.formatAmountAuto(tx.amount, currCfg)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isIncome) SageBright else CoralPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: CalendarDaySummary,
    isToday: Boolean,
    isSelected: Boolean,
    currCfg: CurrencyFormatConfig,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val bgColor = when {
        isToday -> cs.primaryContainer
        isSelected -> cs.surfaceContainerHigh
        !day.isCurrentMonth -> cs.background.copy(alpha = 0.35f)
        else -> cs.surfaceContainer
    }
    val borderStroke = when {
        isToday -> BorderStroke(1.5.dp, cs.primary)
        day.net > 0.0 && day.hasIncome -> BorderStroke(1.dp, SageBright.copy(alpha = 0.55f))
        day.hasExpense -> BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.42f))
        else -> BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.2f))
    }

    GlassSurface(
        shape = shape,
        color = bgColor,
        border = borderStroke,
        modifier = modifier
            .height(66.dp)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 3.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = day.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = when {
                    isToday -> cs.onPrimaryContainer
                    !day.isCurrentMonth -> cs.onSurfaceVariant.copy(alpha = 0.4f)
                    else -> cs.onSurface
                }
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (day.hasIncome) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(SageBright)
                    )
                }
                if (day.hasExpense) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(CoralPrimary)
                    )
                }
            }
            val displayVal = when {
                day.hasIncome || day.hasExpense -> CurrencyFormatter
                    .formatCompactAmount(if (day.hasExpense && !day.hasIncome) day.expense else day.net, currCfg)
                    .replace("-", "")
                day.isCurrentMonth -> "${currCfg.symbol}0"
                else -> ""
            }
            Text(
                text = displayVal,
                fontSize = 8.5.sp,
                fontWeight = if (day.hasIncome || day.hasExpense) FontWeight.SemiBold else FontWeight.Normal,
                color = when {
                    day.net > 0.0 -> SageBright
                    day.hasExpense -> CoralPrimary
                    day.isCurrentMonth -> cs.onSurfaceVariant.copy(alpha = 0.35f)
                    else -> Color.Transparent
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }
    }
}
