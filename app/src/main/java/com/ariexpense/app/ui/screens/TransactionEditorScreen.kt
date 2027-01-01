package com.ariexpense.app.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.local.AccountEntity
import com.ariexpense.app.data.local.CategoryEntity
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.model.isNonExpenseCategory
import com.ariexpense.app.ui.components.GlassSurface
import com.ariexpense.app.ui.components.TitleFieldWithSuggestions
import com.ariexpense.app.ui.components.glassBorder
import com.ariexpense.app.ui.components.iconForKey
import com.ariexpense.app.ui.state.TitleSuggestion
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.SagePrimary
import com.ariexpense.app.util.DateUtils

/**
 * Full-screen Add / Edit Transaction flow matching Master Specification Section 5:
 *  - Hides bottom nav bar
 *  - Clean ← + trash (on edit) top bar
 *  - Flush ▼ Expense | ▲ Income | Transfer | Savings tabs
 *  - Auto-launches docked "Enter Title" sheet above soft keyboard on Add
 *  - Docked bottom Save button
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorScreen(
    existing: TransactionEntity?,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    defaultAccountId: String?,
    transactions: List<TransactionEntity> = emptyList(),
    onBack: () -> Unit,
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
    val haptics = LocalHapticFeedback.current
    val isAddMode = existing == null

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
                ?: categories.firstOrNull { !isNonExpenseCategory(it.name, it.isIncome, it.id) }?.id
                ?: "cat_food"
        )
    }
    var selectedAccountId by remember {
        mutableStateOf(existing?.accountId ?: defaultAccountId ?: accounts.firstOrNull()?.id ?: "")
    }
    var toAccountId by remember {
        mutableStateOf(existing?.toAccountId ?: accounts.firstOrNull { it.id != selectedAccountId }?.id)
    }
    var timestamp by remember {
        mutableLongStateOf(existing?.timestamp ?: System.currentTimeMillis())
    }
    var showTitlePrompt by remember { mutableStateOf(isAddMode) }
    val titleFocusRequester = remember { FocusRequester() }

    LaunchedEffect(showTitlePrompt) {
        if (showTitlePrompt) {
            runCatching { titleFocusRequester.requestFocus() }
        }
    }

    val filteredCategories = remember(categories, type) {
        when (type) {
            TransactionType.INCOME -> categories.filter { it.isIncome }.ifEmpty { categories }
            TransactionType.TRANSFER -> categories.filter { it.id == "cat_transfer" }.ifEmpty { categories }
            TransactionType.SAVINGS -> categories.filter {
                it.id == "cat_savings" || it.name.trim().equals("savings", true) || it.name.trim().equals("saving", true)
            }.ifEmpty { categories }
            TransactionType.EXPENSE -> categories.filter {
                !isNonExpenseCategory(it.name, it.isIncome, it.id)
            }.ifEmpty { categories }
        }
    }

    val applySuggestion: (TitleSuggestion) -> Unit = { picked ->
        title = picked.title
        if (filteredCategories.any { it.id == picked.categoryId }) {
            selectedCategoryId = picked.categoryId
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = if (isAddMode) "Add Transaction" else "Edit Transaction",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                if (!isAddMode && onDelete != null) {
                    IconButton(onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDelete(existing!!.id)
                        onBack()
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = CoralPrimary)
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
            }

            // Flush Type Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp)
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
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color(0xFF111311) else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            // Scrollable Form
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountText = it },
                    label = { Text("Amount (INR)") },
                    prefix = {
                        Text(
                            "₹ ",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                TitleFieldWithSuggestions(
                    title = title,
                    onTitleChange = { title = it },
                    transactions = transactions,
                    categories = categories,
                    type = type,
                    excludeTransactionId = existing?.id,
                    onPick = applySuggestion,
                    label = { Text("Title / Merchant") },
                    placeholder = { Text("e.g., Swiggy, Metro, Salary") }
                )

                Text("Date", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Today" to DateUtils.daysAgoMillis(0, 12, 0),
                        "Yesterday" to DateUtils.daysAgoMillis(1, 12, 0),
                        "2 days ago" to DateUtils.daysAgoMillis(2, 12, 0)
                    ).forEach { (label, ms) ->
                        FilterChip(
                            selected = DateUtils.toLocalDate(timestamp) == DateUtils.toLocalDate(ms),
                            onClick = { timestamp = ms },
                            label = { Text(label) },
                            shape = RoundedCornerShape(ExpressiveRadii.Pill)
                        )
                    }
                }

                if (type != TransactionType.TRANSFER) {
                    Text("Category", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filteredCategories.forEach { cat ->
                            val isSel = selectedCategoryId == cat.id
                            val tint = Color(cat.colorHex)
                            GlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSel) tint.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .border(
                                        width = if (isSel) 1.5.dp else 0.dp,
                                        color = if (isSel) tint else Color.Transparent,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { selectedCategoryId = cat.id }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(iconForKey(cat.iconKey), contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(cat.name.substringBefore(" "), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                Text(
                    if (type == TransactionType.TRANSFER) "From Account" else "Account",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Text("To Account", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    maxLines = 3,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Docked Bottom Save Bar
            GlassSurface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0 && selectedAccountId.isNotBlank()) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSave(
                                existing?.id,
                                title,
                                amt,
                                type,
                                selectedCategoryId,
                                selectedAccountId,
                                if (type == TransactionType.TRANSFER) toAccountId else null,
                                timestamp,
                                notes
                            )
                            onBack()
                        }
                    },
                    enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0.0 && selectedAccountId.isNotBlank(),
                    shape = RoundedCornerShape(ExpressiveRadii.Button),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                        .height(54.dp)
                ) {
                    Text(
                        text = if (isAddMode) "Add Transaction" else "Save Changes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Auto-Launched Guided "Enter Title" Sheet docked above the soft keyboard on Add
        if (showTitlePrompt) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable { showTitlePrompt = false },
                contentAlignment = Alignment.BottomCenter
            ) {
                GlassSurface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    // Sits directly over the form, so it stays nearly opaque to remain readable.
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.97f),
                    border = glassBorder(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Enter Title",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { showTitlePrompt = false }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Skip")
                            }
                        }
                        TitleFieldWithSuggestions(
                            title = title,
                            onTitleChange = { title = it },
                            transactions = transactions,
                            categories = categories,
                            type = type,
                            onPick = applySuggestion,
                            placeholder = { Text("What was this for? (e.g. Metro, Lunch)") },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { showTitlePrompt = false }),
                            fieldModifier = Modifier.focusRequester(titleFocusRequester)
                        )
                        Button(
                            onClick = { showTitlePrompt = false },
                            shape = RoundedCornerShape(ExpressiveRadii.Button),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Continue", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
