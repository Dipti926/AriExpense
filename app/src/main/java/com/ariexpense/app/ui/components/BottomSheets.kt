package com.ariexpense.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.local.AccountEntity
import com.ariexpense.app.data.local.CategoryEntity
import com.ariexpense.app.data.local.SeedData
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.AccountType
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.model.WealthBucketType
import com.ariexpense.app.data.model.WealthItemWithDelta
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.SagePrimary
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionSheet(
    existing: TransactionEntity?,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    defaultAccountId: String?,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        title: String,
        amount: Double,
        type: TransactionType,
        categoryId: String,
        accountId: String,
        toAccountId: String?,
        timestamp: Long,
        notes: String
    ) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current

    var type by remember {
        mutableStateOf(
            existing?.let { runCatching { TransactionType.valueOf(it.type) }.getOrNull() }
                ?: TransactionType.EXPENSE
        )
    }
    var amountText by remember {
        mutableStateOf(existing?.amount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: "")
    }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var selectedCategoryId by remember {
        mutableStateOf(
            existing?.categoryId
                ?: categories.firstOrNull { !it.isIncome }?.id
                ?: "cat_food"
        )
    }
    var selectedAccountId by remember {
        mutableStateOf(
            existing?.accountId ?: defaultAccountId ?: accounts.firstOrNull()?.id ?: ""
        )
    }
    var toAccountId by remember {
        mutableStateOf(
            existing?.toAccountId
                ?: accounts.firstOrNull { it.id != selectedAccountId }?.id
        )
    }
    var timestamp by remember {
        mutableLongStateOf(existing?.timestamp ?: System.currentTimeMillis())
    }

    val filteredCategories = remember(categories, type) {
        when (type) {
            TransactionType.INCOME -> categories.filter { it.isIncome }.ifEmpty { categories }
            TransactionType.TRANSFER -> categories.filter { it.id == "cat_transfer" }.ifEmpty { categories }
            TransactionType.SAVINGS -> categories.filter {
                it.id == "cat_savings" || it.name.trim().equals("savings", true) || it.name.trim().equals("saving", true)
            }.ifEmpty { categories }
            TransactionType.EXPENSE -> categories.filter {
                !com.ariexpense.app.data.model.isNonExpenseCategory(it.name, it.isIncome, it.id)
            }.ifEmpty { categories }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) "Log Transaction" else "Edit Transaction",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                if (existing != null && onDelete != null) {
                    IconButton(onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDelete(existing.id)
                        onDismiss()
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete",
                            tint = CoralPrimary
                        )
                    }
                }
            }

            // Expressive Pill Type Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TransactionType.entries.forEach { option ->
                    val selected = type == option
                    val activeColor = when (option) {
                        TransactionType.EXPENSE -> CoralPrimary
                        TransactionType.INCOME -> SagePrimary
                        TransactionType.TRANSFER -> MaterialTheme.colorScheme.secondary
                        TransactionType.SAVINGS -> Color(0xFF7CD4C8)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                            .background(if (selected) activeColor else Color.Transparent)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                type = option
                                if (option == TransactionType.INCOME) {
                                    categories.firstOrNull { it.isIncome }?.let { selectedCategoryId = it.id }
                                } else if (option == TransactionType.TRANSFER) {
                                    selectedCategoryId = "cat_transfer"
                                } else {
                                    categories.firstOrNull { !it.isIncome && it.id != "cat_transfer" }?.let {
                                        selectedCategoryId = it.id
                                    }
                                }
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color(0xFF111311) else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Large INR Amount Field
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountText = input
                },
                label = { Text("Amount (INR)") },
                prefix = {
                    Text(
                        "₹ ",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title / Merchant") },
                placeholder = { Text("e.g., Swiggy, Rent, Salary") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Quick Date Picker Chips
            Text(
                text = "Date",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Today" to DateUtils.daysAgoMillis(0, 12, 0),
                    "Yesterday" to DateUtils.daysAgoMillis(1, 12, 0),
                    "2 days ago" to DateUtils.daysAgoMillis(2, 12, 0)
                ).forEach { (label, ms) ->
                    val isSelected = DateUtils.toLocalDate(timestamp) == DateUtils.toLocalDate(ms)
                    FilterChip(
                        selected = isSelected,
                        onClick = { timestamp = ms },
                        label = { Text(label) },
                        shape = RoundedCornerShape(ExpressiveRadii.Pill)
                    )
                }
            }

            // Category Icon Grid
            if (type != TransactionType.TRANSFER) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filteredCategories.forEach { cat ->
                        val isSelected = selectedCategoryId == cat.id
                        val tint = Color(cat.colorHex)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) tint.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .border(
                                    width = if (isSelected) 1.5.dp else 0.dp,
                                    color = if (isSelected) tint else Color.Transparent,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { selectedCategoryId = cat.id }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = iconForKey(cat.iconKey),
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = cat.name.substringBefore(" "),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Account Selector
            Text(
                text = if (type == TransactionType.TRANSFER) "From Account" else "Account",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                accounts.forEach { acc ->
                    FilterChip(
                        selected = selectedAccountId == acc.id,
                        onClick = { selectedAccountId = acc.id },
                        label = { Text(acc.name) },
                        shape = RoundedCornerShape(ExpressiveRadii.Pill),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            if (type == TransactionType.TRANSFER) {
                Text(
                    text = "To Account",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    accounts.filter { it.id != selectedAccountId }.forEach { acc ->
                        FilterChip(
                            selected = toAccountId == acc.id,
                            onClick = { toAccountId = acc.id },
                            label = { Text(acc.name) },
                            shape = RoundedCornerShape(ExpressiveRadii.Pill)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                singleLine = false,
                maxLines = 2,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: 0.0
                    if (amount > 0.0 && selectedAccountId.isNotBlank()) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(
                            existing?.id,
                            title,
                            amount,
                            type,
                            selectedCategoryId,
                            selectedAccountId,
                            if (type == TransactionType.TRANSFER) toAccountId else null,
                            timestamp,
                            notes
                        )
                        onDismiss()
                    }
                },
                enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
                shape = RoundedCornerShape(ExpressiveRadii.Button),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(
                    text = if (existing == null) "Save Transaction" else "Update Transaction",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddAccountSheet(
    onDismiss: () -> Unit,
    onCreate: (name: String, institution: String, type: String, balance: Double, colorHex: Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var institution by remember { mutableStateOf("") }
    var balanceText by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(AccountType.SAVINGS) }
    val palette = listOf(0xFF8EC18B, 0xFFF6D096, 0xFF9AC5F4, 0xFFC5A3FF, 0xFFF26E84)
    var selectedColor by remember { mutableLongStateOf(palette.first()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Add Account",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Account Name") },
                placeholder = { Text("e.g., SBI Savings, Paytm UPI") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = institution,
                onValueChange = { institution = it },
                label = { Text("Bank / Provider") },
                placeholder = { Text("e.g., HDFC Bank ••1234") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = balanceText,
                onValueChange = { if (it.matches(Regex("^-?\\d*\\.?\\d{0,2}$"))) balanceText = it },
                label = { Text("Current Balance (INR)") },
                prefix = { Text("₹ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Account Type", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccountType.entries.forEach { accType ->
                    FilterChip(
                        selected = selectedType == accType,
                        onClick = { selectedType = accType },
                        label = { Text(accType.label) },
                        shape = RoundedCornerShape(ExpressiveRadii.Pill)
                    )
                }
            }

            Text("Accent Color", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                palette.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (selectedColor == hex) 3.dp else 0.dp,
                                color = Color.White,
                                shape = CircleShape
                            )
                            .clickable { selectedColor = hex }
                    )
                }
            }

            Button(
                onClick = {
                    onCreate(
                        name.trim(),
                        institution.trim(),
                        selectedType.name,
                        balanceText.toDoubleOrNull() ?: 0.0,
                        selectedColor
                    )
                    onDismiss()
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(ExpressiveRadii.Button),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Create Account", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateWealthValuationSheet(
    item: WealthItemWithDelta,
    monthLabel: String,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var valueText by remember {
        mutableStateOf(
            if (item.currentValue % 1.0 == 0.0) item.currentValue.toLong().toString()
            else item.currentValue.toString()
        )
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryIconBadge(iconKey = item.iconKey, tint = Color(item.colorHex))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Valuation for $monthLabel • Prev: ${CurrencyFormatter.formatInr(item.previousValue)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = valueText,
                onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) valueText = it },
                label = { Text("Current Value (INR)") },
                prefix = { Text("₹ ", style = MaterialTheme.typography.headlineMedium) },
                textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        valueText.toDoubleOrNull()?.let { onSave(it) }
                        onDismiss()
                    },
                    shape = RoundedCornerShape(ExpressiveRadii.Button)
                ) {
                    Text("Update Value", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditBudgetSheet(
    title: String,
    currentLimit: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var limitText by remember {
        mutableStateOf(
            if (currentLimit % 1.0 == 0.0) currentLimit.toLong().toString()
            else currentLimit.toString()
        )
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Set Budget: $title",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = limitText,
                onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) limitText = it },
                label = { Text("Monthly Limit (INR)") },
                prefix = { Text("₹ ", style = MaterialTheme.typography.headlineMedium) },
                textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    limitText.toDoubleOrNull()?.let { onSave(it) }
                    onDismiss()
                },
                shape = RoundedCornerShape(ExpressiveRadii.Button),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Save Budget", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddWealthItemSheet(
    onDismiss: () -> Unit,
    onCreate: (
        name: String,
        subtitle: String,
        bucketType: WealthBucketType,
        iconKey: String,
        colorHex: Long,
        initialValue: Double
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var bucketType by remember { mutableStateOf(WealthBucketType.ASSET) }
    var name by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var valueText by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf("savings") }
    var selectedColor by remember { mutableLongStateOf(0xFF8EC18B) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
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
                text = "Add Asset / Liability",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = bucketType == WealthBucketType.ASSET,
                    onClick = {
                        bucketType = WealthBucketType.ASSET
                        selectedIcon = "savings"
                        selectedColor = 0xFF8EC18B
                    },
                    label = { Text("Asset") },
                    shape = RoundedCornerShape(ExpressiveRadii.Pill)
                )
                FilterChip(
                    selected = bucketType == WealthBucketType.LIABILITY,
                    onClick = {
                        bucketType = WealthBucketType.LIABILITY
                        selectedIcon = "credit_card"
                        selectedColor = 0xFFF26E84
                    },
                    label = { Text("Liability") },
                    shape = RoundedCornerShape(ExpressiveRadii.Pill)
                )
            }

            Text(
                text = "Quick Templates",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SeedData.wealthSuggestions
                    .filter { it.bucketType == bucketType }
                    .forEach { tpl ->
                        FilterChip(
                            selected = name.equals(tpl.name, ignoreCase = true),
                            onClick = {
                                name = tpl.name
                                subtitle = tpl.subtitle
                                selectedIcon = tpl.iconKey
                                selectedColor = tpl.colorHex
                            },
                            label = { Text(tpl.name) },
                            shape = RoundedCornerShape(ExpressiveRadii.Pill)
                        )
                    }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                placeholder = { Text("e.g., HDFC Savings, Nifty 50 SIP") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it },
                label = { Text("Details (optional)") },
                placeholder = { Text("Institution or account note") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = valueText,
                onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) valueText = it },
                label = { Text("Current Value (INR)") },
                prefix = { Text("₹ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onCreate(
                        name.trim(),
                        subtitle.trim(),
                        bucketType,
                        selectedIcon,
                        selectedColor,
                        valueText.toDoubleOrNull() ?: 0.0
                    )
                    onDismiss()
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(ExpressiveRadii.Button),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Add to Net Worth", fontWeight = FontWeight.Bold)
            }
        }
    }
}

