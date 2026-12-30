package com.ariexpense.app.ui.screens.more

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.ariexpense.app.data.local.BudgetEntity
import com.ariexpense.app.data.local.GoalEntity
import com.ariexpense.app.data.local.LoanEntity
import com.ariexpense.app.ui.components.CategoryIconBadge
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateUtils

private enum class DataManagerTab(val label: String) {
    ACCOUNTS("Accounts"),
    CATEGORIES("Categories"),
    TITLES("Titles"),
    BUDGETS("Budgets"),
    GOALS("Goals"),
    LOANS("Loans")
}

private data class DataManagerRow(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconKey: String?,
    val colorHex: Long,
    val affectedCount: Int
)

private val editColors = listOf(0xFF9EB5F8L, 0xFF6BB595L, 0xFFF2C17EL, 0xFFE57373L, 0xFFBA68C8L, 0xFF4DD0E1L)

@Composable
fun DataManagerScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onReorderAccounts: (List<String>) -> Unit,
    onUpdateAccount: (String, String, String, String, Long) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onReorderCategories: (List<String>) -> Unit,
    onSaveCategory: (String?, String, String, Long, Boolean, Double) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onRenameTitle: (String, String) -> Unit,
    onDeleteTitle: (String) -> Unit,
    onReorderBudgets: (List<String>) -> Unit,
    onUpdateBudget: (BudgetEntity, Double) -> Unit,
    onDeleteBudget: (String) -> Unit,
    onReorderGoals: (List<String>) -> Unit,
    onUpdateGoal: (GoalEntity, String, Double) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onReorderLoans: (List<String>) -> Unit,
    onUpdateLoan: (LoanEntity, String, Double) -> Unit,
    onDeleteLoan: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)

    var selectedTab by remember { mutableStateOf(DataManagerTab.ACCOUNTS) }
    var editingRow by remember { mutableStateOf<DataManagerRow?>(null) }
    var deletingRow by remember { mutableStateOf<DataManagerRow?>(null) }

    val accountMap = remember(state.accounts) { state.accounts.associateBy { it.id } }
    val categoryMap = remember(state.categories) { state.categories.associateBy { it.id } }
    val budgetMap = remember(state.budgets) { state.budgets.associateBy { it.id } }
    val goalMap = remember(state.goals) { state.goals.associateBy { it.id } }
    val loanMap = remember(state.loans) { state.loans.associateBy { it.id } }

    val baseRows = remember(selectedTab, state.accounts, state.categories, state.transactions, state.budgets, state.goals, state.loans, currCfg) {
        when (selectedTab) {
            DataManagerTab.ACCOUNTS -> state.accounts.map { acc ->
                val cnt = state.transactions.count { it.accountId == acc.id || it.toAccountId == acc.id }
                DataManagerRow(acc.id, acc.name, "${acc.institution} • $cnt tx", "wallet", acc.colorHex, cnt)
            }
            DataManagerTab.CATEGORIES -> state.categories.map { cat ->
                val cnt = state.transactions.count { it.categoryId == cat.id }
                DataManagerRow(cat.id, cat.name, "${if (cat.isIncome) "Income" else "Expense"} • $cnt tx", cat.iconKey, cat.colorHex, cnt)
            }
            DataManagerTab.TITLES -> state.transactions
                .groupBy { it.title.trim() }
                .entries
                .sortedByDescending { it.value.size }
                .map { (title, list) ->
                    DataManagerRow(title, title, "${list.size} transaction${if (list.size == 1) "" else "s"}", null, 0xFF9EB5F8L, list.size)
                }
            DataManagerTab.BUDGETS -> state.budgets.map { bud ->
                val catName = bud.categoryId?.let { categoryMap[it]?.name ?: "Category" } ?: "Overall Monthly"
                DataManagerRow(
                    bud.id,
                    "$catName (${DateUtils.formatShortMonthLabel(bud.monthKey)})",
                    "Limit ${CurrencyFormatter.formatAmount(bud.limitAmount, currCfg, showDecimals = false)}",
                    "donut_large",
                    0xFF9EB5F8L,
                    1
                )
            }
            DataManagerTab.GOALS -> state.goals.map { goal ->
                DataManagerRow(
                    goal.id,
                    goal.name,
                    "${CurrencyFormatter.formatAmount(goal.savedAmount, currCfg, showDecimals = false)} / ${CurrencyFormatter.formatAmount(goal.targetAmount, currCfg, showDecimals = false)}",
                    goal.iconName,
                    goal.colorHex,
                    goal.transactionCount
                )
            }
            DataManagerTab.LOANS -> state.loans.map { loan ->
                DataManagerRow(
                    loan.id,
                    loan.title,
                    "${loan.personOrLender} • ${CurrencyFormatter.formatAmount(loan.principalAmount, currCfg, showDecimals = false)}",
                    "handshake",
                    if (loan.direction == "LENT") 0xFF6BB595L else 0xFFE57373L,
                    1
                )
            }
        }
    }

    val workingRows = remember { mutableStateListOf<DataManagerRow>() }
    LaunchedEffect(baseRows) {
        workingRows.clear()
        workingRows.addAll(baseRows)
    }

    fun persistOrder(rows: List<DataManagerRow>) {
        val ids = rows.map { it.id }
        when (selectedTab) {
            DataManagerTab.ACCOUNTS -> onReorderAccounts(ids)
            DataManagerTab.CATEGORIES -> onReorderCategories(ids)
            DataManagerTab.BUDGETS -> onReorderBudgets(ids)
            DataManagerTab.GOALS -> onReorderGoals(ids)
            DataManagerTab.LOANS -> onReorderLoans(ids)
            DataManagerTab.TITLES -> Unit
        }
    }

    fun moveItem(from: Int, to: Int) {
        if (from !in workingRows.indices || to !in workingRows.indices || from == to) return
        val item = workingRows.removeAt(from)
        workingRows.add(to, item)
        haptics.tick()
    }

    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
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
                text = "Edit & Reorder Data",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onBackground
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DataManagerTab.entries.forEach { tab ->
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = {
                        haptics.tick()
                        selectedTab = tab
                    },
                    label = { Text(tab.label, fontWeight = FontWeight.SemiBold) },
                    shape = RoundedCornerShape(ExpressiveRadii.Pill)
                )
            }
        }

        Text(
            text = if (selectedTab == DataManagerTab.TITLES) {
                "Tap edit to bulk-rename titles across matching transactions."
            } else {
                "Long-press handle to drag & reorder, or use arrows. Order is saved automatically."
            },
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
        )

        if (workingRows.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("No items in ${selectedTab.label.lowercase()} yet.", color = cs.onSurfaceVariant)
            }
        } else {
            val reorderEnabled = selectedTab != DataManagerTab.TITLES
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(workingRows, key = { _, item -> item.id }) { index, row ->
                    val isDragging = draggedIndex == index
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isDragging) cs.surfaceContainerHighest else cs.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragOffsetY else 0f
                                shadowElevation = if (isDragging) 10f else 0f
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (reorderEnabled) {
                                Icon(
                                    imageVector = Icons.Rounded.DragHandle,
                                    contentDescription = "Drag to reorder",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .pointerInput(row.id) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    draggedIndex = workingRows.indexOfFirst { it.id == row.id }.takeIf { it >= 0 }
                                                    dragOffsetY = 0f
                                                    haptics.confirm()
                                                },
                                                onDragEnd = {
                                                    draggedIndex = null
                                                    dragOffsetY = 0f
                                                    persistOrder(workingRows.toList())
                                                },
                                                onDragCancel = {
                                                    draggedIndex = null
                                                    dragOffsetY = 0f
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffsetY += dragAmount.y
                                                    val idx = draggedIndex ?: return@detectDragGesturesAfterLongPress
                                                    val stepPx = 140f
                                                    if (dragOffsetY > stepPx && idx < workingRows.lastIndex) {
                                                        moveItem(idx, idx + 1)
                                                        draggedIndex = idx + 1
                                                        dragOffsetY -= stepPx
                                                    } else if (dragOffsetY < -stepPx && idx > 0) {
                                                        moveItem(idx, idx - 1)
                                                        draggedIndex = idx - 1
                                                        dragOffsetY += stepPx
                                                    }
                                                }
                                            )
                                        }
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            if (row.iconKey != null) {
                                CategoryIconBadge(iconKey = row.iconKey, tint = Color(row.colorHex), size = 36.dp)
                                Spacer(Modifier.width(10.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = row.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = row.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            if (reorderEnabled) {
                                IconButton(
                                    onClick = {
                                        moveItem(index, index - 1)
                                        persistOrder(workingRows.toList())
                                    },
                                    enabled = index > 0,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        moveItem(index, index + 1)
                                        persistOrder(workingRows.toList())
                                    },
                                    enabled = index < workingRows.lastIndex,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(
                                onClick = { editingRow = row },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { deletingRow = row },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = CoralPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit Dialog
    val editTarget = editingRow
    if (editTarget != null) {
        var textVal by remember(editTarget.id) { mutableStateOf(editTarget.title) }
        var amountVal by remember(editTarget.id) {
            val raw = when (selectedTab) {
                DataManagerTab.BUDGETS -> budgetMap[editTarget.id]?.limitAmount?.toString().orEmpty()
                DataManagerTab.GOALS -> goalMap[editTarget.id]?.targetAmount?.toString().orEmpty()
                DataManagerTab.LOANS -> loanMap[editTarget.id]?.principalAmount?.toString().orEmpty()
                else -> ""
            }
            mutableStateOf(raw)
        }
        var colorHex by remember(editTarget.id) { mutableLongStateOf(editTarget.colorHex) }

        AlertDialog(
            onDismissRequest = { editingRow = null },
            title = { Text("Edit ${selectedTab.label.dropLast(1)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (selectedTab != DataManagerTab.BUDGETS) {
                        OutlinedTextField(
                            value = textVal,
                            onValueChange = { textVal = it },
                            label = { Text("Name / Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (selectedTab in listOf(DataManagerTab.BUDGETS, DataManagerTab.GOALS, DataManagerTab.LOANS)) {
                        OutlinedTextField(
                            value = amountVal,
                            onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountVal = it },
                            label = {
                                Text(
                                    when (selectedTab) {
                                        DataManagerTab.BUDGETS -> "Monthly Limit"
                                        DataManagerTab.GOALS -> "Target Amount"
                                        else -> "Principal Amount"
                                    }
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (selectedTab == DataManagerTab.ACCOUNTS || selectedTab == DataManagerTab.CATEGORIES) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            editColors.forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .clickable { colorHex = hex }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    when (selectedTab) {
                        DataManagerTab.ACCOUNTS -> accountMap[editTarget.id]?.let { acc ->
                            onUpdateAccount(acc.id, textVal.trim().ifEmpty { acc.name }, acc.institution, acc.accountType, colorHex)
                        }
                        DataManagerTab.CATEGORIES -> categoryMap[editTarget.id]?.let { cat ->
                            onSaveCategory(cat.id, textVal.trim().ifEmpty { cat.name }, cat.iconKey, colorHex, cat.isIncome, cat.defaultBudget)
                        }
                        DataManagerTab.TITLES -> onRenameTitle(editTarget.id, textVal.trim())
                        DataManagerTab.BUDGETS -> budgetMap[editTarget.id]?.let { bud ->
                            amountVal.toDoubleOrNull()?.let { onUpdateBudget(bud, it) }
                        }
                        DataManagerTab.GOALS -> goalMap[editTarget.id]?.let { goal ->
                            onUpdateGoal(goal, textVal.trim().ifEmpty { goal.name }, amountVal.toDoubleOrNull() ?: goal.targetAmount)
                        }
                        DataManagerTab.LOANS -> loanMap[editTarget.id]?.let { loan ->
                            onUpdateLoan(loan, textVal.trim().ifEmpty { loan.title }, amountVal.toDoubleOrNull() ?: loan.principalAmount)
                        }
                    }
                    editingRow = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingRow = null }) { Text("Cancel") }
            }
        )
    }

    // Delete Confirmation Dialog
    val deleteTarget = deletingRow
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { deletingRow = null },
            title = { Text("Delete '${deleteTarget.title}'?") },
            text = {
                Text(
                    "Affected transactions: ${deleteTarget.affectedCount}. " +
                        if (selectedTab == DataManagerTab.TITLES) {
                            "All transactions with this title will be soft-deleted and account balances reversed."
                        } else {
                            "This item will be removed from active lists."
                        }
                )
            },
            confirmButton = {
                Button(onClick = {
                    when (selectedTab) {
                        DataManagerTab.ACCOUNTS -> onDeleteAccount(deleteTarget.id)
                        DataManagerTab.CATEGORIES -> onDeleteCategory(deleteTarget.id)
                        DataManagerTab.TITLES -> onDeleteTitle(deleteTarget.id)
                        DataManagerTab.BUDGETS -> onDeleteBudget(deleteTarget.id)
                        DataManagerTab.GOALS -> onDeleteGoal(deleteTarget.id)
                        DataManagerTab.LOANS -> onDeleteLoan(deleteTarget.id)
                    }
                    deletingRow = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingRow = null }) { Text("Cancel") }
            }
        )
    }
}
