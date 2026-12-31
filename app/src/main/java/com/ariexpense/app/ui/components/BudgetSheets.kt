package com.ariexpense.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.local.AccountEntity
import com.ariexpense.app.data.local.CategoryEntity
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.HeatmapDay
import com.ariexpense.app.data.model.SortField
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.util.CurrencyFormatter
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Exact reference parity Sort Transactions modal bottom sheet:
 *  - 4 radio rows: Date Created, Date Updated, Amount, Title
 *  - Active row inside rounded tonal pill with trailing ↓/↑ toggle
 *  - Equal-width Clear + Apply pill buttons
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortTransactionsBottomSheet(
    currentField: SortField,
    currentAscending: Boolean,
    onDismiss: () -> Unit,
    onApply: (SortField, Boolean) -> Unit,
    onClear: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current

    var selectedField by remember { mutableStateOf(currentField) }
    var ascending by remember { mutableStateOf(currentAscending) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Sort Transactions",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            SortField.entries.forEach { field ->
                val isSelected = selectedField == field
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (isSelected) {
                                ascending = !ascending
                            } else {
                                selectedField = field
                                ascending = field == SortField.TITLE
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (isSelected) ascending = !ascending
                                else {
                                    selectedField = field
                                    ascending = field == SortField.TITLE
                                }
                            }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = field.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = if (ascending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                contentDescription = if (ascending) "Ascending" else "Descending",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClear()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = CoralPrimary.copy(alpha = 0.18f),
                        contentColor = CoralPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Clear", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onApply(selectedField, ascending)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Apply", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Day breakdown modal bottom sheet opened when tapping any tile on the Home Spending Heatmap.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeatmapDaySheet(
    day: HeatmapDay,
    transactions: List<TransactionEntity>,
    categoryMap: Map<String, CategoryEntity>,
    accountMap: Map<String, AccountEntity>,
    onDismiss: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onQuickAdd: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.ENGLISH) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = day.date.format(dateFmt),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniStatChip("Expense", CurrencyFormatter.formatInr(day.expense), CoralPrimary, Modifier.weight(1f))
                    MiniStatChip("Income", CurrencyFormatter.formatInr(day.income), SageBright, Modifier.weight(1f))
                    MiniStatChip(
                        "Net",
                        CurrencyFormatter.formatInr(day.net, showSign = true),
                        if (day.net >= 0) SageBright else CoralPrimary,
                        Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            if (transactions.isEmpty()) {
                Text(
                    text = "No activity recorded on this day.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                )
            } else {
                transactions.forEach { tx ->
                    FlatTransactionRow(
                        transaction = tx,
                        category = categoryMap[tx.categoryId],
                        account = accountMap[tx.accountId],
                        onClick = {
                            onDismiss()
                            onEditTransaction(tx)
                        }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    onDismiss()
                    onQuickAdd()
                },
                shape = RoundedCornerShape(ExpressiveRadii.Button),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(48.dp)
            ) {
                Text("Add Transaction", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MiniStatChip(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = tint, maxLines = 1)
        }
    }
}
