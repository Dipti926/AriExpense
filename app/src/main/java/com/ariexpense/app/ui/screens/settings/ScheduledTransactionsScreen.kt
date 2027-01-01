package com.ariexpense.app.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.local.ScheduledTransactionEntity
import com.ariexpense.app.data.model.RecurrenceFrequency
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.settings.ConfirmAmountMode
import com.ariexpense.app.ui.components.AriDatePickerHost
import com.ariexpense.app.ui.components.ExpressiveEmptyStateCard
import com.ariexpense.app.ui.components.GlassAlertDialog
import com.ariexpense.app.ui.components.GlassSurface
import com.ariexpense.app.ui.components.SettingsIconBox
import com.ariexpense.app.ui.components.SettingsScreenHeader
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.state.ScheduledFilterMode
import com.ariexpense.app.ui.state.SubscriptionPeriodMode
import com.ariexpense.app.ui.state.computeScheduledTotal
import com.ariexpense.app.ui.state.filterScheduled
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateTimeConfig
import com.ariexpense.app.util.DateUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduledTransactionsScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onSave: (
        existingId: String?,
        title: String,
        amount: Double,
        type: TransactionType,
        categoryId: String,
        accountId: String,
        toAccountId: String?,
        nextDueAt: Long,
        recurrence: RecurrenceFrequency,
        isVariableAmount: Boolean,
        notes: String
    ) -> Unit,
    onMarkPaid: (ScheduledTransactionEntity, Double?) -> Unit,
    onDelete: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
    val dtCfg = DateTimeConfig(
        dateFormatStyle = settings.dateFormatStyle,
        clockFormat = settings.clockFormat,
        firstWeekday = settings.firstWeekday,
        isSystem24Hour = DateUtils.activeDateTimeConfig.isSystem24Hour
    )
    val accountMap = remember(state.accounts) { state.accounts.associateBy { it.id } }

    var showAddDialog by remember { mutableStateOf(false) }
    var confirmItem by remember { mutableStateOf<ScheduledTransactionEntity?>(null) }
    var periodMode by remember { mutableStateOf(SubscriptionPeriodMode.MONTHLY) }
    var filterMode by remember { mutableStateOf(ScheduledFilterMode.ALL) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val nowMillis = remember(state.scheduledTransactions) { System.currentTimeMillis() }
    val totalAmount = remember(state.scheduledTransactions, periodMode) {
        computeScheduledTotal(state.scheduledTransactions, periodMode)
    }
    val visibleItems = remember(state.scheduledTransactions, filterMode, searchQuery, nowMillis) {
        filterScheduled(state.scheduledTransactions, filterMode, searchQuery, nowMillis)
    }

    confirmItem?.let { sched ->
        var amtInput by remember(sched.id) {
            mutableStateOf(if (sched.amount % 1.0 == 0.0) sched.amount.toLong().toString() else sched.amount.toString())
        }
        GlassAlertDialog(
            onDismissRequest = { confirmItem = null },
            title = { Text("Confirm Payment Amount") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter final amount for '${sched.title}':")
                    OutlinedTextField(
                        value = amtInput,
                        onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amtInput = it },
                        prefix = { Text("${currCfg.symbol} ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onMarkPaid(sched, amtInput.toDoubleOrNull() ?: sched.amount)
                    confirmItem = null
                }) { Text("Mark Paid") }
            },
            dismissButton = {
                TextButton(onClick = { confirmItem = null }) { Text("Cancel") }
            }
        )
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var isVariable by remember { mutableStateOf(false) }
        var recurrence by remember { mutableStateOf(RecurrenceFrequency.MONTHLY) }
        var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }
        var selectedAccountId by remember {
            mutableStateOf(state.activeAccount?.id ?: state.accounts.firstOrNull()?.id.orEmpty())
        }
        var selectedCatId by remember {
            mutableStateOf(state.categories.firstOrNull { !it.isIncome }?.id ?: "cat_housing")
        }
        var dueAt by remember { mutableLongStateOf(System.currentTimeMillis() + 86_400_000L) }
        var showDatePicker by remember { mutableStateOf(false) }

        if (showDatePicker) {
            AriDatePickerHost(
                currentMillis = dueAt,
                onDismiss = { showDatePicker = false },
                onPicked = {
                    dueAt = it
                    showDatePicker = false
                }
            )
        }

        GlassAlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Scheduled Bill") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title (e.g., Rent, Wi-Fi, SIP)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountText = it },
                        label = { Text("Amount (${settings.primaryCurrencyCode})") },
                        prefix = { Text("${currCfg.symbol} ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RecurrenceFrequency.entries.forEach { freq ->
                            FilterChip(
                                selected = recurrence == freq,
                                onClick = { recurrence = freq },
                                label = { Text(freq.label) },
                                shape = RoundedCornerShape(ExpressiveRadii.Pill)
                            )
                        }
                    }
                    FilterChip(
                        selected = false,
                        onClick = { showDatePicker = true },
                        leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                        label = { Text("Next due: ${DateUtils.formatDate(dueAt, dtCfg)}") },
                        shape = RoundedCornerShape(ExpressiveRadii.Pill)
                    )
                    if (state.accounts.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.accounts.forEach { acc ->
                                FilterChip(
                                    selected = selectedAccountId == acc.id,
                                    onClick = { selectedAccountId = acc.id },
                                    label = { Text(acc.name) },
                                    shape = RoundedCornerShape(ExpressiveRadii.Pill)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isVariable, onCheckedChange = { isVariable = it })
                        Text("Variable amount (confirm before paying)", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank() && (amountText.toDoubleOrNull() ?: 0.0) > 0.0 && selectedAccountId.isNotBlank(),
                    onClick = {
                        onSave(
                            null, title, amountText.toDoubleOrNull() ?: 0.0, selectedType,
                            selectedCatId, selectedAccountId, null, dueAt, recurrence, isVariable, notes
                        )
                        showAddDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    haptics.tap()
                    showAddDialog = true
                },
                shape = RoundedCornerShape(ExpressiveRadii.Fab),
                containerColor = cs.primary,
                contentColor = cs.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add scheduled bill")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SettingsScreenHeader(
                    title = "Scheduled",
                    subtitle = "Recurring bills, reminders & auto-pay rules",
                    onBack = onBack
                )
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = CurrencyFormatter.formatAmountAuto(totalAmount, currCfg),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = when (periodMode) {
                            SubscriptionPeriodMode.MONTHLY -> "Averaged monthly upcoming"
                            SubscriptionPeriodMode.YEARLY -> "Projected yearly upcoming"
                            SubscriptionPeriodMode.TOTAL -> "Total scheduled bills"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SubscriptionPeriodMode.entries.forEach { mode ->
                            FilterChip(
                                selected = periodMode == mode,
                                onClick = {
                                    haptics.tick()
                                    periodMode = mode
                                },
                                label = { Text(mode.label, fontWeight = FontWeight.SemiBold) },
                                shape = RoundedCornerShape(ExpressiveRadii.Pill)
                            )
                        }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ScheduledFilterMode.entries.forEach { mode ->
                            FilterChip(
                                selected = filterMode == mode,
                                onClick = {
                                    haptics.tick()
                                    filterMode = mode
                                },
                                label = { Text(mode.label, maxLines = 1) },
                                shape = RoundedCornerShape(ExpressiveRadii.Pill)
                            )
                        }
                    }
                    GlassSurface(
                        shape = CircleShape,
                        color = if (showSearch) cs.primaryContainer else cs.surfaceContainer,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptics.tap()
                                showSearch = !showSearch
                                if (!showSearch) searchQuery = ""
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "Search scheduled",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            if (showSearch) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search scheduled bills") },
                        singleLine = true,
                        shape = RoundedCornerShape(ExpressiveRadii.Pill),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (visibleItems.isEmpty()) {
                item {
                    ExpressiveEmptyStateCard(
                        title = "No transactions found",
                        subtitle = "Add recurring rent, electricity, or SIPs to automate reminders and auto-pay."
                    )
                }
            } else {
                items(visibleItems, key = { it.id }) { sched ->
                    val acc = accountMap[sched.accountId]
                    val freq = runCatching { RecurrenceFrequency.valueOf(sched.recurrence) }.getOrDefault(RecurrenceFrequency.MONTHLY)
                    val isOverdue = sched.isActive && sched.nextDueAt < nowMillis
                    GlassSurface(
                        shape = RoundedCornerShape(ExpressiveRadii.GridTile),
                        color = cs.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsIconBox(
                                icon = Icons.Rounded.CalendarMonth,
                                tint = if (isOverdue) CoralPrimary else cs.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sched.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${CurrencyFormatter.formatAmountAuto(sched.amount, currCfg)} • ${freq.label} • ${acc?.name ?: "Account"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                                Text(
                                    when {
                                        !sched.isActive -> "Completed"
                                        isOverdue -> "Overdue • ${DateUtils.formatDate(sched.nextDueAt, dtCfg)}"
                                        else -> "Due ${DateUtils.formatDate(sched.nextDueAt, dtCfg)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        !sched.isActive -> cs.onSurfaceVariant
                                        isOverdue -> CoralPrimary
                                        else -> SageBright
                                    }
                                )
                            }
                            if (sched.isActive) {
                                IconButton(onClick = {
                                    haptics.confirm()
                                    val needsConfirm = when (settings.confirmAmountMode) {
                                        ConfirmAmountMode.NEVER -> false
                                        ConfirmAmountMode.ALWAYS -> true
                                        ConfirmAmountMode.VARIABLE_ONLY -> sched.isVariableAmount
                                    }
                                    if (needsConfirm) confirmItem = sched else onMarkPaid(sched, null)
                                }) {
                                    Icon(Icons.Rounded.CheckCircleOutline, contentDescription = "Mark paid", tint = SageBright)
                                }
                            }
                            IconButton(onClick = { onDelete(sched.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = CoralPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}
