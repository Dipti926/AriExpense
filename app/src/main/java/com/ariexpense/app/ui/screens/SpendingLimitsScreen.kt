package com.ariexpense.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.FilterFrames
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.model.CategorySpendingSummary
import com.ariexpense.app.data.model.LimitTotalType
import com.ariexpense.app.data.model.SpendingLimitMode
import com.ariexpense.app.ui.components.CategoryIconBadge
import com.ariexpense.app.ui.components.iconForKey
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.util.CurrencyFormatter
import java.util.Locale
import kotlin.math.abs

/**
 * Exact reference parity SpendingLimitsScreen (Section 4.4):
 *  - Hero explainer & mode controls card:
 *    - Limit Total Type: Contributed / Budget
 *    - Spending Limit Type: Amount ▾ / Percentage ▾
 *  - Allocation summary header row
 *  - Parent category rows + hierarchical subcategory tree rows with Canvas branch connectors
 */
@Composable
fun SpendingLimitsScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onSetLimitTotalType: (LimitTotalType) -> Unit,
    onSetLimitMode: (SpendingLimitMode) -> Unit,
    onEditCategoryLimit: (CategorySpendingSummary) -> Unit
) {
    val limitTotalType = state.preferences.limitTotalType
    val limitMode = state.preferences.spendingLimitMode
    var modeMenuExpanded by remember { mutableStateOf(false) }

    val parents = remember(state.categorySummaries) {
        state.categorySummaries.filter { it.parentCategoryId == null }
    }
    val childrenByParent = remember(state.categorySummaries) {
        state.categorySummaries.filter { it.parentCategoryId != null }.groupBy { it.parentCategoryId!! }
    }

    val allocatedTotal = parents.sumOf { it.budgetLimit }
    val denominator = when (limitTotalType) {
        LimitTotalType.CONTRIBUTED -> allocatedTotal.takeIf { it > 0.0 } ?: state.overallBudgetLimit
        LimitTotalType.BUDGET -> state.overallBudgetLimit
    }
    val remaining = state.overallBudgetLimit - allocatedTotal
    val isOverAllocated = state.overallBudgetLimit > 0.0 && allocatedTotal > state.overallBudgetLimit

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Bar
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
        }

        // Hero Explainer & Mode Controls Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Spending Limits",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Set a category limit to allocate a specific amount or percentage of your total budget to a category. Once set, you can track your progress toward the limit throughout the budget period.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Spacer(Modifier.height(12.dp))

                    // Row 1: Limit Total Type (Contributed / Budget)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.FilterFrames,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Limit Total Type", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        }
                        Surface(
                            shape = RoundedCornerShape(ExpressiveRadii.Pill),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                                .clickable {
                                    val next = if (limitTotalType == LimitTotalType.BUDGET) {
                                        LimitTotalType.CONTRIBUTED
                                    } else {
                                        LimitTotalType.BUDGET
                                    }
                                    onSetLimitTotalType(next)
                                }
                        ) {
                            Text(
                                text = limitTotalType.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Row 2: Spending Limit Type (Amount ▾ / Percentage ▾)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ConfirmationNumber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Spending Limit Type", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        }
                        Box {
                            Surface(
                                shape = RoundedCornerShape(ExpressiveRadii.Pill),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                                    .clickable { modeMenuExpanded = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = limitMode.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            DropdownMenu(
                                expanded = modeMenuExpanded,
                                onDismissRequest = { modeMenuExpanded = false }
                            ) {
                                SpendingLimitMode.entries.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text(m.label) },
                                        onClick = { modeMenuExpanded = false; onSetLimitMode(m) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Allocation Summary Header Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Category Spending Limits",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${CurrencyFormatter.formatInr(allocatedTotal)} / ${CurrencyFormatter.formatInr(state.overallBudgetLimit)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isOverAllocated) "${CurrencyFormatter.formatInr(abs(remaining))} over budget"
                        else "${CurrencyFormatter.formatInr(remaining.coerceAtLeast(0.0))} left",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOverAllocated) CoralPrimary else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Flat Category & Hierarchical Subcategory Rows
        items(parents, key = { "sl_${it.categoryId}" }) { parent ->
            val tint = Color(parent.colorHex)
            val pct = if (denominator > 0.0) (parent.budgetLimit / denominator) * 100.0 else 0.0
            val displayVal = when (limitMode) {
                SpendingLimitMode.AMOUNT -> CurrencyFormatter.formatInr(parent.budgetLimit)
                SpendingLimitMode.PERCENTAGE -> String.format(Locale.US, "%.1f%%", pct)
            }
            val children = childrenByParent[parent.categoryId].orEmpty()

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onEditCategoryLimit(parent) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryIconBadge(iconKey = parent.iconKey, tint = tint, size = 42.dp, iconSize = 20.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(parent.categoryName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${String.format(Locale.US, "%.2f", pct)}% of ${limitTotalType.label.lowercase()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = displayVal,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline,
                        color = if (parent.budgetLimit > 0.0) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Hierarchical Subcategory Tree Rows
                if (children.isNotEmpty()) {
                    val subTotal = children.sumOf { it.budgetLimit }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 54.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${parent.categoryName} Total",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${CurrencyFormatter.formatInr(subTotal)} / ${CurrencyFormatter.formatInr(parent.budgetLimit)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    children.forEachIndexed { idx, child ->
                        val isLast = idx == children.lastIndex
                        val branchColor = MaterialTheme.colorScheme.outlineVariant
                        val childPct = if (parent.budgetLimit > 0.0) (child.budgetLimit / parent.budgetLimit) * 100.0 else 0.0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditCategoryLimit(child) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(36.dp)
                            ) {
                                val x = size.width * 0.5f
                                drawLine(branchColor, Offset(x, 0f), Offset(x, if (isLast) size.height * 0.5f else size.height), strokeWidth = 2.5f)
                                drawLine(branchColor, Offset(x, size.height * 0.5f), Offset(size.width, size.height * 0.5f), strokeWidth = 2.5f)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(child.colorHex).copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(iconForKey(child.iconKey), contentDescription = null, tint = Color(child.colorHex), modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(child.categoryName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CurrencyFormatter.formatInr(child.budgetLimit),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = TextDecoration.Underline
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.0f", childPct)}% of category",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            }
        }

        // Bottom Action Pill
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                FilledTonalButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(ExpressiveRadii.Pill)
                ) {
                    Text("Done Editing Limits", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
