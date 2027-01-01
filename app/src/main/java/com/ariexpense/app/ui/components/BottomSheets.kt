package com.ariexpense.app.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.ariexpense.app.data.local.AccountEntity
import com.ariexpense.app.data.local.CategoryEntity
import com.ariexpense.app.data.local.SeedData
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.AccountType
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.model.WealthBucketType
import com.ariexpense.app.data.model.WealthItemWithDelta
import com.ariexpense.app.data.model.isNonExpenseCategory
import com.ariexpense.app.data.settings.InitialInputPrompt
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.ui.theme.SagePrimary
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateTimeConfig
import com.ariexpense.app.util.DateUtils
import com.ariexpense.app.util.MathExpressionEvaluator
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionSheet(
    existing: TransactionEntity?,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    defaultAccountId: String?,
    defaultTimestampMillis: Long? = null,
    transactions: List<TransactionEntity> = emptyList(),
    onDismiss: () -> Unit,
    onBeforeExternalActivity: () -> Unit = {},
    onPinAsTemplate: ((title: String, amount: Double, type: TransactionType, categoryId: String, accountId: String, toAccountId: String?, notes: String) -> Unit)? = null,
    onSave: (
        existingId: String?,
        title: String,
        amount: Double,
        type: TransactionType,
        categoryId: String,
        accountId: String,
        toAccountId: String?,
        timestamp: Long,
        notes: String,
        attachmentUri: String?
    ) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
    val dtCfg = DateTimeConfig(
        dateFormatStyle = settings.dateFormatStyle,
        clockFormat = settings.clockFormat,
        firstWeekday = settings.firstWeekday,
        isSystem24Hour = DateUtils.activeDateTimeConfig.isSystem24Hour
    )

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
    var attachmentUri by remember { mutableStateOf(existing?.attachmentUri) }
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
        mutableLongStateOf(existing?.timestamp ?: defaultTimestampMillis ?: System.currentTimeMillis())
    }

    var showKeypad by remember {
        mutableStateOf(existing == null && settings.initialInputPrompt == InitialInputPrompt.AMOUNT_KEYPAD)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val titleFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (existing == null && settings.initialInputPrompt == InitialInputPrompt.TITLE_INPUT) {
            runCatching { titleFocusRequester.requestFocus() }
        }
    }

    // Receipt gallery & camera launchers
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = copyReceiptToInternalStorage(context, uri)
            if (savedPath != null) attachmentUri = savedPath
        }
    }

    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile
        if (success && file != null && file.exists()) {
            attachmentUri = file.absolutePath
        }
        pendingCameraFile = null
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

    val evaluatedAmount = remember(amountText) {
        MathExpressionEvaluator.evaluate(amountText) ?: amountText.toDoubleOrNull() ?: 0.0
    }

    if (showDatePicker) {
        AriDatePickerHost(
            currentMillis = timestamp,
            onDismiss = { showDatePicker = false },
            onPicked = {
                timestamp = it
                showDatePicker = false
            }
        )
    }

    if (showTimePicker) {
        AriTimePickerHost(
            currentMillis = timestamp,
            onDismiss = { showTimePicker = false },
            onPicked = {
                timestamp = it
                showTimePicker = false
            }
        )
    }

    val categoryHighlight = existing == null && settings.initialInputPrompt == InitialInputPrompt.CATEGORY_PICKER

    GlassBottomSheet(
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
                Row {
                    if (onPinAsTemplate != null && evaluatedAmount > 0.0 && selectedAccountId.isNotBlank()) {
                        IconButton(onClick = {
                            haptics.confirm()
                            val fallbackTitle = title.ifBlank {
                                categories.firstOrNull { it.id == selectedCategoryId }?.name ?: type.label
                            }
                            onPinAsTemplate(
                                fallbackTitle,
                                evaluatedAmount,
                                type,
                                selectedCategoryId,
                                selectedAccountId,
                                if (type == TransactionType.TRANSFER) toAccountId else null,
                                notes
                            )
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pin as template",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (existing != null && onDelete != null) {
                        IconButton(onClick = {
                            haptics.confirm()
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
                                haptics.tick()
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
                            color = if (selected) Color(0xFF0D0F14) else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Large Active Currency Amount Field + keypad toggle
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (settings.keypadMathOperatorsEnabled) {
                        if (input.matches(Regex("^[0-9.+\\-*/×÷\\s()]*$"))) amountText = input
                    } else {
                        if (input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountText = input
                    }
                },
                label = { Text("Amount (${settings.primaryCurrencyCode})") },
                prefix = {
                    Text(
                        "${currCfg.symbol} ",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    IconButton(onClick = {
                        haptics.tap()
                        showKeypad = !showKeypad
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.Dialpad,
                            contentDescription = "Toggle keypad",
                            tint = if (showKeypad) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                supportingText = if (MathExpressionEvaluator.containsOperator(amountText)) {
                    { Text("= ${CurrencyFormatter.formatAmount(evaluatedAmount, currCfg)}") }
                } else null,
                textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (settings.keypadMathOperatorsEnabled) KeyboardType.Text else KeyboardType.Decimal
                ),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (showKeypad) {
                ExpressiveAmountKeypad(
                    layout = settings.keypadLayout,
                    mathOperatorsEnabled = settings.keypadMathOperatorsEnabled,
                    onKey = { key -> amountText += key },
                    onBackspace = { if (amountText.isNotEmpty()) amountText = amountText.dropLast(1) },
                    onClear = { amountText = "" },
                    onEvaluate = { amountText = formatEvaluatedAmount(amountText) }
                )
            }

            // Category section placed right below amount if user picked CATEGORY_PICKER prompt
            val categorySection: @Composable () -> Unit = {
                if (type != TransactionType.TRANSFER) {
                    Text(
                        text = if (categoryHighlight) "Category • Pick first" else "Category",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (categoryHighlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (categoryHighlight) FontWeight.Bold else FontWeight.Medium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filteredCategories.forEach { cat ->
                            val isSelected = selectedCategoryId == cat.id
                            val tint = Color(cat.colorHex)
                            GlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) tint.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.dp,
                                        color = if (isSelected) tint else Color.Transparent,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        haptics.tick()
                                        selectedCategoryId = cat.id
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = IconProvider.iconFor(cat.iconKey, settings.iconStyle),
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
            }

            if (categoryHighlight) {
                categorySection()
            }

            TitleFieldWithSuggestions(
                title = title,
                onTitleChange = { title = it },
                transactions = transactions,
                categories = categories,
                type = type,
                excludeTransactionId = existing?.id,
                onPick = { picked ->
                    title = picked.title
                    if (filteredCategories.any { it.id == picked.categoryId }) {
                        selectedCategoryId = picked.categoryId
                    }
                },
                label = {
                    Text(if (settings.autoAddTitles) "Title / Merchant (auto-fills if blank)" else "Title / Merchant")
                },
                placeholder = { Text("e.g., Swiggy, Rent, Salary") },
                fieldModifier = Modifier.focusRequester(titleFocusRequester)
            )

            // Date & Time picker chips honoring DateTimePickerStyle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = false,
                    onClick = {
                        haptics.tap()
                        showDatePicker = true
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(DateUtils.formatDate(timestamp, dtCfg)) },
                    shape = RoundedCornerShape(ExpressiveRadii.Pill),
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        haptics.tap()
                        showTimePicker = true
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(DateUtils.formatTime(timestamp, dtCfg)) },
                    shape = RoundedCornerShape(ExpressiveRadii.Pill)
                )
            }

            if (!categoryHighlight) {
                categorySection()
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
                        onClick = {
                            haptics.tick()
                            selectedAccountId = acc.id
                        },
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
                            onClick = {
                                haptics.tick()
                                toAccountId = acc.id
                            },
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

            // Receipt Attachment Picker (controlled by settings.showAttachmentsButton)
            if (settings.showAttachmentsButton) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                haptics.tap()
                                onBeforeExternalActivity()
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(ExpressiveRadii.Pill),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Receipt")
                        }
                        OutlinedButton(
                            onClick = {
                                haptics.tap()
                                val receiptsDir = File(context.filesDir, "receipts").apply { mkdirs() }
                                val file = File(receiptsDir, "receipt_${UUID.randomUUID().toString().take(8)}.jpg")
                                pendingCameraFile = file
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file
                                )
                                onBeforeExternalActivity()
                                cameraLauncher.launch(uri)
                            },
                            shape = RoundedCornerShape(ExpressiveRadii.Pill),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Camera")
                        }
                    }
                    attachmentUri?.let { path ->
                        val bitmap = remember(path) {
                            runCatching {
                                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                                BitmapFactory.decodeFile(path, opts)
                            }.getOrNull()
                        }
                        GlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (bitmap != null) {
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = "Receipt preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }
                                Text(
                                    text = File(path).name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1
                                )
                                IconButton(onClick = { attachmentUri = null }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove attachment")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val amount = evaluatedAmount
                    if (amount > 0.0 && selectedAccountId.isNotBlank()) {
                        haptics.confirm()
                        onSave(
                            existing?.id,
                            title,
                            amount,
                            type,
                            selectedCategoryId,
                            selectedAccountId,
                            if (type == TransactionType.TRANSFER) toAccountId else null,
                            timestamp,
                            notes,
                            attachmentUri
                        )
                        onDismiss()
                    }
                },
                enabled = evaluatedAmount > 0.0 && selectedAccountId.isNotBlank(),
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

private fun copyReceiptToInternalStorage(context: android.content.Context, uri: Uri): String? {
    return runCatching {
        val receiptsDir = File(context.filesDir, "receipts").apply { mkdirs() }
        val target = File(receiptsDir, "receipt_${UUID.randomUUID().toString().take(8)}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        target.absolutePath
    }.getOrNull()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddAccountSheet(
    onDismiss: () -> Unit,
    onCreate: (name: String, institution: String, type: String, balance: Double, colorHex: Long) -> Unit
) {
    val settings = LocalAppSettings.current
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var institution by remember { mutableStateOf("") }
    var balanceText by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(AccountType.SAVINGS) }
    val palette = listOf(0xFF8EC18B, 0xFFF6D096, 0xFF9AC5F4, 0xFFC5A3FF, 0xFFF26E84)
    var selectedColor by remember { mutableLongStateOf(palette.first()) }

    GlassBottomSheet(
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
                label = { Text("Current Balance (${settings.primaryCurrencyCode})") },
                prefix = { Text("${currCfg.symbol} ") },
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
    val settings = LocalAppSettings.current
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var valueText by remember {
        mutableStateOf(
            if (item.currentValue % 1.0 == 0.0) item.currentValue.toLong().toString()
            else item.currentValue.toString()
        )
    }

    GlassBottomSheet(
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
                        text = "Valuation for $monthLabel • Prev: ${CurrencyFormatter.formatAmount(item.previousValue, currCfg, showDecimals = false)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = valueText,
                onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) valueText = it },
                label = { Text("Current Value (${settings.primaryCurrencyCode})") },
                prefix = { Text("${currCfg.symbol} ", style = MaterialTheme.typography.headlineMedium) },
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
    val settings = LocalAppSettings.current
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var limitText by remember {
        mutableStateOf(
            if (currentLimit % 1.0 == 0.0) currentLimit.toLong().toString()
            else currentLimit.toString()
        )
    }

    GlassBottomSheet(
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
                label = { Text("Monthly Limit (${settings.primaryCurrencyCode})") },
                prefix = { Text("${currCfg.symbol} ", style = MaterialTheme.typography.headlineMedium) },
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
    val settings = LocalAppSettings.current
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var bucketType by remember { mutableStateOf(WealthBucketType.ASSET) }
    var name by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var valueText by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf("savings") }
    var selectedColor by remember { mutableLongStateOf(0xFF8EC18B) }

    GlassBottomSheet(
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
                label = { Text("Current Value (${settings.primaryCurrencyCode})") },
                prefix = { Text("${currCfg.symbol} ") },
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddBudgetSheet(
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSaveOverall: (Double) -> Unit,
    onSaveCategory: (categoryId: String, limit: Double) -> Unit
) {
    val settings = LocalAppSettings.current
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isOverall by remember { mutableStateOf(true) }
    val expenseCategories = remember(categories) {
        categories.filter { !isNonExpenseCategory(it.name, it.isIncome, it.id) }
    }
    var selectedCategoryId by remember {
        mutableStateOf(expenseCategories.firstOrNull()?.id.orEmpty())
    }
    var amountText by remember { mutableStateOf("") }

    GlassBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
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
                text = "Add Budget",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = isOverall,
                    onClick = { isOverall = true },
                    label = { Text("Overall Monthly") },
                    shape = RoundedCornerShape(ExpressiveRadii.Pill)
                )
                FilterChip(
                    selected = !isOverall,
                    onClick = { isOverall = false },
                    label = { Text("Category Budget") },
                    enabled = expenseCategories.isNotEmpty(),
                    shape = RoundedCornerShape(ExpressiveRadii.Pill)
                )
            }
            if (!isOverall) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    expenseCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = { selectedCategoryId = cat.id },
                            label = { Text(cat.name) },
                            shape = RoundedCornerShape(ExpressiveRadii.Pill)
                        )
                    }
                }
            }
            OutlinedTextField(
                value = amountText,
                onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountText = it },
                label = { Text("Monthly Limit (${settings.primaryCurrencyCode})") },
                prefix = { Text("${currCfg.symbol} ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val limit = amountText.toDoubleOrNull() ?: return@Button
                    if (isOverall) onSaveOverall(limit) else if (selectedCategoryId.isNotBlank()) onSaveCategory(selectedCategoryId, limit)
                    onDismiss()
                },
                enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0.0 && (isOverall || selectedCategoryId.isNotBlank()),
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

