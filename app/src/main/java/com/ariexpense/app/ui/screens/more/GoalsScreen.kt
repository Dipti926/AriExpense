package com.ariexpense.app.ui.screens.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.local.GoalEntity
import com.ariexpense.app.ui.components.AriDatePickerHost
import com.ariexpense.app.ui.components.CategoryIconBadge
import com.ariexpense.app.ui.components.ExpressiveProgressBar
import com.ariexpense.app.ui.components.GlassAlertDialog
import com.ariexpense.app.ui.components.GlassBottomSheet
import com.ariexpense.app.ui.components.GlassSurface
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateTimeConfig
import com.ariexpense.app.util.DateUtils

private data class GoalPreset(
    val name: String,
    val targetAmount: Double,
    val iconKey: String,
    val colorHex: Long
)

private val exampleGoals = listOf(
    GoalPreset("Trip Savings Jar", 50000.0, "flight", 0xFF6BB595L),
    GoalPreset("Car Loan Payment", 150000.0, "directions_car", 0xFFF2C17EL)
)

private val goalColors = listOf(0xFF6BB595L, 0xFF9EB5F8L, 0xFFF2C17EL, 0xFFE57373L, 0xFF81C784L, 0xFFBA68C8L)
private val goalIcons = listOf("savings", "flight", "directions_car", "home", "school", "devices")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GoalsScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onOpenDataManager: () -> Unit,
    onSaveGoal: (
        existingId: String?,
        name: String,
        targetAmount: Double,
        savedAmount: Double,
        targetDate: Long?,
        iconName: String,
        colorHex: Long
    ) -> Unit,
    onContribute: (goalId: String, deltaAmount: Double, postToAccountId: String?) -> Unit,
    onDeleteGoal: (String) -> Unit,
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

    var showCreateSheet by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var presetSeed by remember { mutableStateOf<GoalPreset?>(null) }
    var contributingGoal by remember { mutableStateOf<GoalEntity?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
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
                text = "Goals",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onBackground,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                haptics.tap()
                onOpenDataManager()
            }) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit or reorder goals", tint = cs.onBackground)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Prominent outlined rounded + card at top
            item(key = "add_goal_card") {
                GlassSurface(
                    shape = RoundedCornerShape(ExpressiveRadii.Card),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.5.dp, cs.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .clip(RoundedCornerShape(ExpressiveRadii.Card))
                        .clickable {
                            haptics.confirm()
                            editingGoal = null
                            presetSeed = null
                            showCreateSheet = true
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Create new goal",
                            tint = cs.primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            if (state.goals.isEmpty()) {
                item(key = "example_goals_header") {
                    Text(
                        text = "Example Goals",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp)
                    )
                }
                items(exampleGoals, key = { it.name }) { preset ->
                    GlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        color = cs.surfaceContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable {
                                haptics.tap()
                                editingGoal = null
                                presetSeed = preset
                                showCreateSheet = true
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryIconBadge(
                                iconKey = preset.iconKey,
                                tint = Color(preset.colorHex).copy(alpha = 0.7f),
                                size = 42.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onSurface.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = "Tap to customize • Target ${CurrencyFormatter.formatAmount(preset.targetAmount, currCfg, showDecimals = false)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = cs.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(state.goals, key = { it.id }) { goal ->
                    val ratio = (goal.savedAmount / goal.targetAmount.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                    val pct = (ratio * 100f).toInt()
                    val accent = Color(goal.colorHex)

                    GlassSurface(
                        shape = RoundedCornerShape(ExpressiveRadii.Card),
                        color = cs.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ExpressiveRadii.Card))
                            .clickable {
                                haptics.tap()
                                contributingGoal = goal
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CategoryIconBadge(iconKey = goal.iconName, tint = accent, size = 44.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = goal.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append("${goal.transactionCount} transaction${if (goal.transactionCount == 1) "" else "s"}")
                                            goal.targetDate?.let { append(" • By ${DateUtils.formatDate(it, dtCfg)}") }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accent
                                )
                            }
                            ExpressiveProgressBar(
                                ratio = ratio,
                                barColor = accent,
                                trackColor = cs.surfaceContainerHighest
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${CurrencyFormatter.formatAmount(goal.savedAmount, currCfg, showDecimals = false)} / ${CurrencyFormatter.formatAmount(goal.targetAmount, currCfg, showDecimals = false)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onSurface
                                )
                                IconButton(
                                    onClick = {
                                        editingGoal = goal
                                        presetSeed = null
                                        showCreateSheet = true
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit goal", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Contribution / withdrawal dialog
    val activeGoal = contributingGoal
    if (activeGoal != null) {
        var amountText by remember(activeGoal.id) { mutableStateOf("") }
        var isDeposit by remember(activeGoal.id) { mutableStateOf(true) }
        var postToAccount by remember(activeGoal.id) { mutableStateOf(true) }
        var selectedAccId by remember(activeGoal.id) { mutableStateOf(state.activeAccount?.id.orEmpty()) }

        GlassAlertDialog(
            onDismissRequest = { contributingGoal = null },
            title = { Text(activeGoal.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "${CurrencyFormatter.formatAmountAuto(activeGoal.savedAmount, currCfg)} saved of ${CurrencyFormatter.formatAmountAuto(activeGoal.targetAmount, currCfg)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = isDeposit, onClick = { isDeposit = true }, label = { Text("Add Funds") })
                        FilterChip(selected = !isDeposit, onClick = { isDeposit = false }, label = { Text("Withdraw") })
                    }
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountText = it },
                        label = { Text("Amount (${settings.primaryCurrencyCode})") },
                        prefix = { Text("${currCfg.symbol} ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (state.accounts.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = postToAccount, onCheckedChange = { postToAccount = it })
                            Text("Post transaction to account", style = MaterialTheme.typography.bodySmall)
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
                Button(
                    enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: return@Button
                        val signed = if (isDeposit) amt else -amt
                        onContribute(activeGoal.id, signed, if (postToAccount) selectedAccId.ifBlank { null } else null)
                        contributingGoal = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        onDeleteGoal(activeGoal.id)
                        contributingGoal = null
                    }) { Text("Delete", color = CoralPrimary) }
                    TextButton(onClick = { contributingGoal = null }) { Text("Cancel") }
                }
            }
        )
    }

    // Create / Edit Goal Sheet
    if (showCreateSheet) {
        val current = editingGoal
        val seed = presetSeed
        var name by remember(current, seed) { mutableStateOf(current?.name ?: seed?.name.orEmpty()) }
        var targetText by remember(current, seed) {
            val v = current?.targetAmount ?: seed?.targetAmount
            mutableStateOf(v?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }.orEmpty())
        }
        var savedText by remember(current) {
            mutableStateOf(current?.savedAmount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: "0")
        }
        var iconKey by remember(current, seed) { mutableStateOf(current?.iconName ?: seed?.iconKey ?: "savings") }
        var colorHex by remember(current, seed) { mutableLongStateOf(current?.colorHex ?: seed?.colorHex ?: goalColors.first()) }
        var targetDate by remember(current) { mutableStateOf(current?.targetDate) }
        var showDatePicker by remember { mutableStateOf(false) }

        GlassBottomSheet(
            onDismissRequest = { showCreateSheet = false },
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
                    text = if (current == null) "New Goal" else "Edit Goal",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Goal Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) targetText = it },
                    label = { Text("Target Amount (${settings.primaryCurrencyCode})") },
                    prefix = { Text("${currCfg.symbol} ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = savedText,
                    onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) savedText = it },
                    label = { Text("Starting Saved Amount") },
                    prefix = { Text("${currCfg.symbol} ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(ExpressiveRadii.Pill),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(targetDate?.let { "Target Date: ${DateUtils.formatDate(it, dtCfg)}" } ?: "Set Target Date (Optional)")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    goalIcons.forEach { ik ->
                        GlassSurface(
                            shape = CircleShape,
                            color = if (iconKey == ik) Color(colorHex).copy(alpha = 0.25f) else cs.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { iconKey = ik }
                                .padding(2.dp)
                        ) {
                            CategoryIconBadge(iconKey = ik, tint = Color(colorHex), size = 34.dp)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    goalColors.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .clickable { colorHex = hex }
                        )
                    }
                }
                Button(
                    onClick = {
                        val target = targetText.toDoubleOrNull() ?: return@Button
                        val saved = savedText.toDoubleOrNull() ?: 0.0
                        onSaveGoal(current?.id, name.trim(), target, saved, targetDate, iconKey, colorHex)
                        showCreateSheet = false
                    },
                    enabled = name.isNotBlank() && (targetText.toDoubleOrNull() ?: 0.0) > 0.0,
                    shape = RoundedCornerShape(ExpressiveRadii.Button),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Save Goal", fontWeight = FontWeight.Bold)
                }
                if (current != null) {
                    TextButton(
                        onClick = {
                            onDeleteGoal(current.id)
                            showCreateSheet = false
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CoralPrimary)
                        Spacer(Modifier.width(4.dp))
                        Text("Delete Goal", color = CoralPrimary)
                    }
                }
            }
        }

        if (showDatePicker) {
            AriDatePickerHost(
                currentMillis = targetDate ?: System.currentTimeMillis(),
                onDismiss = { showDatePicker = false },
                onPicked = {
                    targetDate = it
                    showDatePicker = false
                }
            )
        }
    }
}
