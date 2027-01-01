package com.ariexpense.app.ui.screens.more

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.local.LoanEntity
import com.ariexpense.app.data.model.LoanCategory
import com.ariexpense.app.data.model.LoanDirection
import com.ariexpense.app.ui.components.AriDatePickerHost
import com.ariexpense.app.ui.components.ExpressiveEmptyStateCard
import com.ariexpense.app.ui.components.ExpressiveProgressBar
import com.ariexpense.app.ui.components.GlassAlertDialog
import com.ariexpense.app.ui.components.GlassBottomSheet
import com.ariexpense.app.ui.components.GlassSurface
import com.ariexpense.app.ui.state.LoanFilterMode
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.state.computeLoansNetAndFilter
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateTimeConfig
import com.ariexpense.app.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LoansScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onOpenDataManager: () -> Unit,
    onSaveLoan: (
        existingId: String?,
        title: String,
        personOrLender: String,
        loanCategory: LoanCategory,
        direction: LoanDirection,
        principalAmount: Double,
        paidAmount: Double,
        interestRate: Double,
        startDate: Long,
        dueDate: Long?,
        notes: String
    ) -> Unit,
    onRecordRepayment: (loanId: String, amount: Double, markSettled: Boolean, postToAccountId: String?) -> Unit,
    onDeleteLoan: (String) -> Unit,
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

    var selectedCategory by remember { mutableStateOf(LoanCategory.ONE_TIME) }
    var filterMode by remember { mutableStateOf(LoanFilterMode.ALL) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var editingLoan by remember { mutableStateOf<LoanEntity?>(null) }
    var showLoanSheet by remember { mutableStateOf(false) }
    var repayLoan by remember { mutableStateOf<LoanEntity?>(null) }

    val summary = remember(state.loans, selectedCategory, filterMode, searchQuery) {
        computeLoansNetAndFilter(state.loans, selectedCategory, filterMode, searchQuery)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    haptics.confirm()
                    editingLoan = null
                    showLoanSheet = true
                },
                shape = RoundedCornerShape(ExpressiveRadii.Fab),
                containerColor = cs.primary,
                contentColor = cs.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add loan")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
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
                    text = "Loans",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onBackground,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    haptics.tap()
                    onOpenDataManager()
                }) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit or reorder loans", tint = cs.onBackground)
                }
            }

            // One Time | Long Term segmented toggle
            GlassSurface(
                shape = RoundedCornerShape(ExpressiveRadii.Pill),
                color = cs.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    LoanCategory.entries.forEach { cat ->
                        val active = cat == selectedCategory
                        GlassSurface(
                            shape = RoundedCornerShape(ExpressiveRadii.Pill),
                            color = if (active) cs.primaryContainer else cs.surfaceContainer,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                                .clickable {
                                    haptics.tick()
                                    selectedCategory = cat
                                }
                        ) {
                            Text(
                                text = cat.label,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = CurrencyFormatter.formatAmount(summary.netOutstanding, currCfg, showDecimals = false),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = when {
                        summary.netOutstanding > 0.0 -> SageBright
                        summary.netOutstanding < 0.0 -> CoralPrimary
                        else -> cs.onBackground
                    }
                )
                Text(
                    text = "${summary.totalCount} transaction${if (summary.totalCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }

            // Segmented filter bar + trailing circular search button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LoanFilterMode.entries.forEach { mode ->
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
                    Icon(
                        if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search loans",
                        modifier = Modifier.padding(9.dp)
                    )
                }
            }

            if (showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search person, lender, or note") },
                    singleLine = true,
                    shape = RoundedCornerShape(ExpressiveRadii.Pill),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }

            if (summary.filteredLoans.isEmpty()) {
                ExpressiveEmptyStateCard(
                    title = "No transactions found",
                    subtitle = "Tap + to record money lent to friends or long-term loans."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(summary.filteredLoans, key = { it.id }) { loan ->
                        val isLent = loan.direction == LoanDirection.LENT.name
                        val remaining = (loan.principalAmount - loan.paidAmount).coerceAtLeast(0.0)
                        val ratio = if (loan.principalAmount > 0.0) (loan.paidAmount / loan.principalAmount).toFloat().coerceIn(0f, 1f) else 0f
                        val accent = if (isLent) SageBright else CoralPrimary

                        GlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            color = cs.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable {
                                    haptics.tap()
                                    editingLoan = loan
                                    showLoanSheet = true
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = loan.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = cs.onSurface
                                        )
                                        Text(
                                            text = "${if (isLent) "Lent to" else "Borrowed from"} ${loan.personOrLender}" +
                                                (loan.dueDate?.let { " • Due ${DateUtils.formatDate(it, dtCfg)}" } ?: ""),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = if (loan.isSettled) "Settled" else CurrencyFormatter.formatAmountAuto(remaining, currCfg),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (loan.isSettled) cs.onSurfaceVariant else accent
                                        )
                                        Text(
                                            text = "of ${CurrencyFormatter.formatAmount(loan.principalAmount, currCfg, showDecimals = false)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                                ExpressiveProgressBar(
                                    ratio = ratio,
                                    barColor = accent,
                                    trackColor = cs.surfaceContainerHighest
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (!loan.isSettled) {
                                        FilledTonalButton(
                                            onClick = { repayLoan = loan },
                                            shape = RoundedCornerShape(ExpressiveRadii.Pill),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                        ) {
                                            Text("Record Repayment", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    IconButton(onClick = { onDeleteLoan(loan.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete loan", tint = CoralPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val activeRepay = repayLoan
    if (activeRepay != null) {
        val remaining = (activeRepay.principalAmount - activeRepay.paidAmount).coerceAtLeast(0.0)
        var amtText by remember(activeRepay.id) {
            mutableStateOf(if (remaining % 1.0 == 0.0) remaining.toLong().toString() else remaining.toString())
        }
        var postToAccount by remember(activeRepay.id) { mutableStateOf(true) }
        var selectedAccId by remember(activeRepay.id) { mutableStateOf(state.activeAccount?.id.orEmpty()) }
        var settleAll by remember(activeRepay.id) { mutableStateOf(false) }

        GlassAlertDialog(
            onDismissRequest = { repayLoan = null },
            title = { Text("Record Repayment", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Remaining on '${activeRepay.title}': ${CurrencyFormatter.formatAmountAuto(remaining, currCfg)}")
                    OutlinedTextField(
                        value = amtText,
                        onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amtText = it },
                        label = { Text("Repayment Amount") },
                        prefix = { Text("${currCfg.symbol} ") },
                        enabled = !settleAll,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = settleAll, onCheckedChange = { settleAll = it })
                        Text("Mark fully settled", style = MaterialTheme.typography.bodySmall)
                    }
                    if (state.accounts.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = postToAccount, onCheckedChange = { postToAccount = it })
                            Text("Post cash transaction to account", style = MaterialTheme.typography.bodySmall)
                        }
                        if (postToAccount) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                state.accounts.forEach { acc ->
                                    FilterChip(
                                        selected = selectedAccId == acc.id,
                                        onClick = { selectedAccId = acc.id },
                                        label = { Text(acc.name) }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amtText.toDoubleOrNull() ?: 0.0
                    onRecordRepayment(
                        activeRepay.id, amt, settleAll,
                        if (postToAccount) selectedAccId.ifBlank { null } else null
                    )
                    repayLoan = null
                }) { Text(if (settleAll) "Mark Settled" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = { repayLoan = null }) { Text("Cancel") }
            }
        )
    }

    if (showLoanSheet) {
        val current = editingLoan
        var title by remember(current) { mutableStateOf(current?.title.orEmpty()) }
        var person by remember(current) { mutableStateOf(current?.personOrLender.orEmpty()) }
        var category by remember(current) {
            mutableStateOf(
                current?.let { runCatching { LoanCategory.valueOf(it.loanCategory) }.getOrNull() } ?: selectedCategory
            )
        }
        var direction by remember(current) {
            mutableStateOf(
                current?.let { runCatching { LoanDirection.valueOf(it.direction) }.getOrNull() } ?: LoanDirection.LENT
            )
        }
        var principalText by remember(current) {
            mutableStateOf(current?.principalAmount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }.orEmpty())
        }
        var paidText by remember(current) {
            mutableStateOf(current?.paidAmount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: "0")
        }
        var rateText by remember(current) {
            mutableStateOf(current?.interestRate?.takeIf { it > 0.0 }?.toString().orEmpty())
        }
        var startDate by remember(current) { mutableLongStateOf(current?.startDate ?: System.currentTimeMillis()) }
        var dueDate by remember(current) { mutableStateOf(current?.dueDate) }
        var notes by remember(current) { mutableStateOf(current?.notes.orEmpty()) }
        var showDuePicker by remember { mutableStateOf(false) }

        GlassBottomSheet(
            onDismissRequest = { showLoanSheet = false },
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
                    text = if (current == null) "New Loan" else "Edit Loan",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LoanDirection.entries.forEach { d ->
                        FilterChip(selected = direction == d, onClick = { direction = d }, label = { Text(d.label) })
                    }
                    LoanCategory.entries.forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = person, onValueChange = { person = it }, label = { Text("Person / Lender") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = principalText,
                    onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) principalText = it },
                    label = { Text("Principal Amount (${settings.primaryCurrencyCode})") },
                    prefix = { Text("${currCfg.symbol} ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = paidText,
                        onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) paidText = it },
                        label = { Text("Already Paid") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) rateText = it },
                        label = { Text("Interest %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedButton(
                    onClick = { showDuePicker = true },
                    shape = RoundedCornerShape(ExpressiveRadii.Pill),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(dueDate?.let { "Due: ${DateUtils.formatDate(it, dtCfg)}" } ?: "Set Due Date (Optional)")
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        val principal = principalText.toDoubleOrNull() ?: return@Button
                        onSaveLoan(
                            current?.id, title.trim(), person.trim(), category, direction,
                            principal, paidText.toDoubleOrNull() ?: 0.0, rateText.toDoubleOrNull() ?: 0.0,
                            startDate, dueDate, notes
                        )
                        showLoanSheet = false
                    },
                    enabled = title.isNotBlank() && (principalText.toDoubleOrNull() ?: 0.0) > 0.0,
                    shape = RoundedCornerShape(ExpressiveRadii.Button),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Save Loan", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (showDuePicker) {
            AriDatePickerHost(
                currentMillis = dueDate ?: System.currentTimeMillis(),
                onDismiss = { showDuePicker = false },
                onPicked = {
                    dueDate = it
                    showDuePicker = false
                }
            )
        }
    }
}
