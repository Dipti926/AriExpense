package com.ariexpense.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.ui.components.CategoryIconBadge
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    state: MainUiState,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onImportClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf<String>("ALL") }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }

    val accountMap = remember(state.accounts) { state.accounts.associateBy { it.id } }
    val categoryMap = remember(state.categories) { state.categories.associateBy { it.id } }

    val filtered = remember(state.transactions, searchQuery, selectedTypeFilter, selectedCategoryFilter) {
        state.transactions.filter { tx ->
            val matchesQuery = searchQuery.isBlank() ||
                tx.title.contains(searchQuery, ignoreCase = true) ||
                tx.notes.contains(searchQuery, ignoreCase = true) ||
                (categoryMap[tx.categoryId]?.name?.contains(searchQuery, ignoreCase = true) == true)
            val matchesType = selectedTypeFilter == "ALL" || tx.type == selectedTypeFilter
            val matchesCat = selectedCategoryFilter == null || tx.categoryId == selectedCategoryFilter
            matchesQuery && matchesType && matchesCat
        }
    }

    val grouped = remember(filtered) {
        filtered.groupBy { DateUtils.relativeDateHeader(it.timestamp) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Transactions",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${filtered.size} entries • Swipe left to delete",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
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
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Type & Category Filter Chips
        item {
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
                            onClick = { selectedTypeFilter = key },
                            label = { Text(label) },
                            shape = RoundedCornerShape(ExpressiveRadii.Pill)
                        )
                    }
                state.categories.filter { it.id != "cat_transfer" }.forEach { cat ->
                    FilterChip(
                        selected = selectedCategoryFilter == cat.id,
                        onClick = {
                            selectedCategoryFilter = if (selectedCategoryFilter == cat.id) null else cat.id
                        },
                        label = { Text(cat.name.substringBefore(" ")) },
                        shape = RoundedCornerShape(ExpressiveRadii.Pill)
                    )
                }
            }
        }

        if (grouped.isEmpty()) {
            item {
                Surface(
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
                            text = if (state.transactions.isEmpty()) "No transactions yet"
                            else "No matching transactions",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (state.transactions.isEmpty()) {
                                "Tap + to log your first entry, or import a backup (.json, Cashew .csv, or .sql)."
                            } else {
                                "Try clearing your search or filter chips."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.transactions.isEmpty()) {
                            androidx.compose.material3.OutlinedButton(
                                onClick = onImportClick,
                                shape = RoundedCornerShape(ExpressiveRadii.Button)
                            ) {
                                Text("Import Backup / CSV / SQL")
                            }
                        }
                    }
                }
            }
        } else {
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
                        val dayExpense = txList
                            .filter { it.type == TransactionType.EXPENSE.name }
                            .sumOf { it.amount }
                        if (dayExpense > 0) {
                            Text(
                                text = "-${CurrencyFormatter.formatInr(dayExpense)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(txList, key = { it.id }) { tx ->
                    val category = categoryMap[tx.categoryId]
                    val account = accountMap[tx.accountId]
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            if (value == SwipeToDismissBoxValue.EndToStart) {
                                onDeleteTransaction(tx.id)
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
                        Surface(
                            shape = RoundedCornerShape(ExpressiveRadii.GridTile),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ExpressiveRadii.GridTile))
                                .clickable { onEditTransaction(tx) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIconBadge(
                                    iconKey = category?.iconKey ?: "payments",
                                    tint = Color(category?.colorHex ?: 0xFF8EC18B),
                                    size = 44.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${account?.name ?: "Account"} • ${DateUtils.formatTime(tx.timestamp)}" +
                                            if (tx.notes.isNotBlank()) " • ${tx.notes}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                val (prefix, amountColor) = when (tx.type) {
                                    TransactionType.INCOME.name -> "+" to SageBright
                                    TransactionType.TRANSFER.name -> "↔ " to MaterialTheme.colorScheme.secondary
                                    TransactionType.SAVINGS.name -> "★ " to Color(0xFF7CD4C8)
                                    else -> "-" to MaterialTheme.colorScheme.onSurface
                                }
                                Text(
                                    text = "$prefix${CurrencyFormatter.formatInrAuto(tx.amount)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = amountColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
