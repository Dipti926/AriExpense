package com.ariexpense.app.ui.screens.more

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.local.SubscriptionEntity
import com.ariexpense.app.data.model.SubscriptionBillingCycle
import com.ariexpense.app.data.model.isNonExpenseCategory
import com.ariexpense.app.ui.components.AriDatePickerHost
import com.ariexpense.app.ui.components.CategoryIconBadge
import com.ariexpense.app.ui.components.ExpressiveEmptyStateCard
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.state.SubscriptionPeriodMode
import com.ariexpense.app.ui.state.computeSubscriptionTotal
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateTimeConfig
import com.ariexpense.app.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubscriptionsScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onSaveSubscription: (
        existingId: String?,
        title: String,
        amount: Double,
        categoryId: String,
        accountId: String,
        billingCycle: SubscriptionBillingCycle,
        nextBillingDate: Long,
        autoPay: Boolean,
        isActive: Boolean,
        notes: String
    ) -> Unit,
    onToggleActive: (String) -> Unit,
    onLogPayment: (SubscriptionEntity) -> Unit,
    onDeleteSubscription: (String) -> Unit,
    modifier: Modifier = Modifier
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
    var periodMode by remember { mutableStateOf(SubscriptionPeriodMode.MONTHLY) }
    var editing by remember { mutableStateOf<SubscriptionEntity?>(null) }
    var showSheet by remember { mutableStateOf(false) }

    val total = remember(state.subscriptions, periodMode) {
        computeSubscriptionTotal(state.subscriptions, periodMode)
    }
    val categoryMap = remember(state.categories) { state.categories.associateBy { it.id } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = cs.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    haptics.confirm()
                    editing = null
                    showSheet = true
                },
                shape = RoundedCornerShape(ExpressiveRadii.Fab),
                containerColor = cs.primary,
                contentColor = cs.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add subscription")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(cs.background)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    haptics.tap()
                    onBack()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onBackground)
                }
                Text(
                    text = "Subscriptions",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onBackground
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = CurrencyFormatter.formatAmountAuto(total, currCfg),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onBackground
                )
                Text(
                    text = periodMode.caption,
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

            if (state.subscriptions.isEmpty()) {
                ExpressiveEmptyStateCard(
                    title = "No transactions found",
                    subtitle = "Tap + to track Netflix, Spotify, cloud plans, or memberships."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.subscriptions, key = { it.id }) { sub ->
                        val cat = categoryMap[sub.categoryId]
                        val cycle = runCatching { SubscriptionBillingCycle.valueOf(sub.billingCycle) }
                            .getOrDefault(SubscriptionBillingCycle.MONTHLY)
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = cs.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable {
                                    haptics.tap()
                                    editing = sub
                                    showSheet = true
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CategoryIconBadge(
                                        iconKey = cat?.iconKey ?: "repeat",
                                        tint = Color(cat?.colorHex ?: 0xFFE57373L),
                                        size = 42.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sub.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (sub.isActive) cs.onSurface else cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${cycle.label} • Renews ${DateUtils.formatDate(sub.nextBillingDate, dtCfg)}" +
                                                if (!sub.isActive) " (Paused)" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = CurrencyFormatter.formatAmountAuto(sub.amount, currCfg),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (sub.isActive) CoralPrimary else cs.onSurfaceVariant
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            haptics.confirm()
                                            onLogPayment(sub)
                                        },
                                        shape = RoundedCornerShape(ExpressiveRadii.Pill),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text("Log Paid", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            haptics.tick()
                                            onToggleActive(sub.id)
                                        },
                                        shape = RoundedCornerShape(ExpressiveRadii.Pill),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            if (sub.isActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (sub.isActive) "Pause" else "Resume")
                                    }
                                    Spacer(Modifier.weight(1f))
                                    IconButton(onClick = {
                                        haptics.tick()
                                        onDeleteSubscription(sub.id)
                                    }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = CoralPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSheet) {
        val current = editing
        var title by remember(current) { mutableStateOf(current?.title.orEmpty()) }
        var amountText by remember(current) {
            mutableStateOf(current?.amount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }.orEmpty())
        }
        var cycle by remember(current) {
            mutableStateOf(
                current?.let { runCatching { SubscriptionBillingCycle.valueOf(it.billingCycle) }.getOrNull() }
                    ?: SubscriptionBillingCycle.MONTHLY
            )
        }
        var categoryId by remember(current) {
            mutableStateOf(
                current?.categoryId
                    ?: state.categories.firstOrNull { !it.isIncome }?.id
                    ?: "cat_bills"
            )
        }
        var accountId by remember(current) {
            mutableStateOf(current?.accountId ?: state.activeAccount?.id.orEmpty())
        }
        var nextDate by remember(current) {
            mutableLongStateOf(current?.nextBillingDate ?: System.currentTimeMillis())
        }
        var autoPay by remember(current) { mutableStateOf(current?.autoPay ?: false) }
        var notes by remember(current) { mutableStateOf(current?.notes.orEmpty()) }
        var showDatePicker by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = cs.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (current == null) "New Subscription" else "Edit Subscription",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Service Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountText = it },
                    label = { Text("Amount (${settings.primaryCurrencyCode})") },
                    prefix = { Text("${currCfg.symbol} ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubscriptionBillingCycle.entries.forEach { opt ->
                        FilterChip(
                            selected = cycle == opt,
                            onClick = { cycle = opt },
                            label = { Text(opt.label) },
                            shape = RoundedCornerShape(ExpressiveRadii.Pill)
                        )
                    }
                }
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(ExpressiveRadii.Pill),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Next Renewal: ${DateUtils.formatDate(nextDate, dtCfg)}")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-Pay Reminder", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = autoPay, onCheckedChange = { autoPay = it })
                }
                val expenseCategories = remember(state.categories) {
                    state.categories.filter { !isNonExpenseCategory(it.name, it.isIncome, it.id) }
                }
                if (expenseCategories.isNotEmpty()) {
                    Text("Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        expenseCategories.forEach { cat ->
                            FilterChip(
                                selected = categoryId == cat.id,
                                onClick = { categoryId = cat.id },
                                label = { Text(cat.name) },
                                shape = RoundedCornerShape(ExpressiveRadii.Pill)
                            )
                        }
                    }
                }
                Text("Account", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.accounts.forEach { acc ->
                        FilterChip(
                            selected = accountId == acc.id,
                            onClick = { accountId = acc.id },
                            label = { Text(acc.name) },
                            shape = RoundedCornerShape(ExpressiveRadii.Pill)
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: return@Button
                        if (title.isBlank() || accountId.isBlank()) return@Button
                        onSaveSubscription(
                            current?.id, title.trim(), amt, categoryId, accountId,
                            cycle, nextDate, autoPay, current?.isActive ?: true, notes
                        )
                        showSheet = false
                    },
                    enabled = title.isNotBlank() && (amountText.toDoubleOrNull() ?: 0.0) > 0.0 && accountId.isNotBlank(),
                    shape = RoundedCornerShape(ExpressiveRadii.Button),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Save Subscription", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (showDatePicker) {
            AriDatePickerHost(
                currentMillis = nextDate,
                onDismiss = { showDatePicker = false },
                onPicked = {
                    nextDate = it
                    showDatePicker = false
                }
            )
        }
    }
}
