package com.ariexpense.app.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ariexpense.app.R
import com.ariexpense.app.data.settings.BiometricLockMode
import com.ariexpense.app.data.settings.DefaultHomeCardsOrder
import com.ariexpense.app.data.settings.DefaultNavTabsOrder
import com.ariexpense.app.data.settings.HomeCardType
import com.ariexpense.app.data.settings.WidgetCashFlowPeriod
import com.ariexpense.app.data.settings.WidgetNetWorthPeriod
import com.ariexpense.app.data.settings.WidgetTheme
import com.ariexpense.app.ui.components.ExpressivePillSelectorRow
import com.ariexpense.app.ui.components.ExpressiveSettingsSwitch
import com.ariexpense.app.ui.components.SettingsDivider
import com.ariexpense.app.ui.components.SettingsNavRow
import com.ariexpense.app.ui.components.SettingsScreenHeader
import com.ariexpense.app.ui.components.SettingsSectionCard
import com.ariexpense.app.ui.components.SettingsSectionHeader
import com.ariexpense.app.ui.components.SettingsToggleRow
import com.ariexpense.app.ui.navigation.AriDestination
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.theme.AmberPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.ui.theme.PeriwinklePrimary
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.util.BiometricAuthManager
import com.ariexpense.app.widget.BudgetWidgetReceiver
import com.ariexpense.app.widget.CashFlowWidgetReceiver
import com.ariexpense.app.widget.NetWorthWidgetReceiver
import com.ariexpense.app.widget.WidgetUpdater

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GeneralSettingsScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onBiometricLockChange: (BiometricLockMode) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onHomeCardsSave: (List<String>, Set<String>) -> Unit,
    onNavTabsSave: (List<String>, Set<String>) -> Unit,
    onNetWorthWidgetSave: (Set<String>, WidgetNetWorthPeriod) -> Unit,
    onCashFlowWidgetSave: (Set<String>, WidgetCashFlowPeriod) -> Unit,
    onBudgetWidgetSave: (String) -> Unit,
    onWidgetThemeChange: (WidgetTheme) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current

    var showHomeCardsSheet by remember { mutableStateOf(false) }
    var showNavTabsSheet by remember { mutableStateOf(false) }
    var showNetWorthWidgetDialog by remember { mutableStateOf(false) }
    var showCashFlowWidgetDialog by remember { mutableStateOf(false) }
    var showBudgetWidgetDialog by remember { mutableStateOf(false) }

    if (showHomeCardsSheet) {
        HomeCardsReorderSheet(
            initialOrder = settings.homeCardsOrder,
            initialHidden = settings.hiddenHomeCards,
            onDismiss = { showHomeCardsSheet = false },
            onSave = { order, hidden ->
                onHomeCardsSave(order, hidden)
                showHomeCardsSheet = false
            }
        )
    }

    if (showNavTabsSheet) {
        NavTabsReorderSheet(
            initialOrder = settings.navTabsOrder,
            initialHidden = settings.hiddenNavTabs,
            onDismiss = { showNavTabsSheet = false },
            onSave = { order, hidden ->
                onNavTabsSave(order, hidden)
                showNavTabsSheet = false
            }
        )
    }

    if (showNetWorthWidgetDialog) {
        val selectableItems = remember(state.wealthAssets, state.wealthLiabilities, state.accounts) {
            val wealth = (state.wealthAssets + state.wealthLiabilities).map { it.itemId to it.name }
            wealth.ifEmpty { state.accounts.map { it.id to it.name } }
        }
        var selectedIds by remember { mutableStateOf(settings.netWorthWidgetAccountIds) }
        var selectedPeriod by remember { mutableStateOf(settings.netWorthWidgetPeriod) }

        AlertDialog(
            onDismissRequest = { showNetWorthWidgetDialog = false },
            title = { Text("Net Worth Widget") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Time period", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetNetWorthPeriod.entries.forEach { p ->
                            FilterChip(
                                selected = selectedPeriod == p,
                                onClick = { selectedPeriod = p },
                                label = { Text(p.label) },
                                shape = RoundedCornerShape(ExpressiveRadii.Pill)
                            )
                        }
                    }
                    Text("Included accounts / items (none checked = all)", style = MaterialTheme.typography.labelLarge)
                    if (selectableItems.isEmpty()) {
                        Text("All current and future assets/accounts will be included.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        selectableItems.forEach { (id, name) ->
                            val checked = id in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds = if (checked) selectedIds - id else selectedIds + id
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        selectedIds = if (it) selectedIds + id else selectedIds - id
                                    }
                                )
                                Text(name)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val pinned = WidgetUpdater.requestPinWidget(context, NetWorthWidgetReceiver::class.java)
                            onMessage(if (pinned) "Add widget prompt opened" else "Add 'AriExpense Net Worth' from your launcher widget picker")
                        },
                        shape = RoundedCornerShape(ExpressiveRadii.Pill),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Pin to Home Screen")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onNetWorthWidgetSave(selectedIds, selectedPeriod)
                    showNetWorthWidgetDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNetWorthWidgetDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showCashFlowWidgetDialog) {
        var selectedIds by remember { mutableStateOf(settings.cashFlowWidgetAccountIds) }
        var selectedPeriod by remember { mutableStateOf(settings.cashFlowWidgetPeriod) }

        AlertDialog(
            onDismissRequest = { showCashFlowWidgetDialog = false },
            title = { Text("Income/Expense Widget") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Time period", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetCashFlowPeriod.entries.forEach { p ->
                            FilterChip(
                                selected = selectedPeriod == p,
                                onClick = { selectedPeriod = p },
                                label = { Text(p.label) },
                                shape = RoundedCornerShape(ExpressiveRadii.Pill)
                            )
                        }
                    }
                    Text("Accounts (none checked = all)", style = MaterialTheme.typography.labelLarge)
                    if (state.accounts.isEmpty()) {
                        Text("All future accounts will be included.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        state.accounts.forEach { acc ->
                            val checked = acc.id in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds = if (checked) selectedIds - acc.id else selectedIds + acc.id
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        selectedIds = if (it) selectedIds + acc.id else selectedIds - acc.id
                                    }
                                )
                                Text(acc.name)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val pinned = WidgetUpdater.requestPinWidget(context, CashFlowWidgetReceiver::class.java)
                            onMessage(if (pinned) "Add widget prompt opened" else "Add 'AriExpense Cash Flow' from your launcher widget picker")
                        },
                        shape = RoundedCornerShape(ExpressiveRadii.Pill),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Pin to Home Screen")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCashFlowWidgetSave(selectedIds, selectedPeriod)
                    showCashFlowWidgetDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCashFlowWidgetDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBudgetWidgetDialog) {
        var targetId by remember { mutableStateOf(settings.budgetWidgetTargetId) }
        AlertDialog(
            onDismissRequest = { showBudgetWidgetDialog = false },
            title = { Text("Budget Widget") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Choose which budget to display:", style = MaterialTheme.typography.labelLarge)
                    FilterChip(
                        selected = targetId.isBlank(),
                        onClick = { targetId = "" },
                        label = { Text("Primary Monthly Budget") },
                        shape = RoundedCornerShape(ExpressiveRadii.Pill)
                    )
                    state.categorySummaries.forEach { cat ->
                        FilterChip(
                            selected = targetId == cat.categoryId,
                            onClick = { targetId = cat.categoryId },
                            label = { Text(cat.categoryName) },
                            shape = RoundedCornerShape(ExpressiveRadii.Pill)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            val pinned = WidgetUpdater.requestPinWidget(context, BudgetWidgetReceiver::class.java)
                            onMessage(if (pinned) "Add widget prompt opened" else "Add 'AriExpense Budget' from your launcher widget picker")
                        },
                        shape = RoundedCornerShape(ExpressiveRadii.Pill),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Pin to Home Screen")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onBudgetWidgetSave(targetId)
                    showBudgetWidgetDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetWidgetDialog = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SettingsScreenHeader(
                title = stringResource(R.string.settings_general),
                subtitle = "Security, haptics, layout & home-screen widgets",
                onBack = onBack
            )
        }

        item { SettingsSectionHeader("App & Navigation") }
        item {
            SettingsSectionCard {
                ExpressivePillSelectorRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = "Biometric Lock",
                    subtitle = BiometricAuthManager.statusMessage(context),
                    selected = settings.biometricLockMode,
                    options = BiometricLockMode.entries,
                    labelFor = { it.label },
                    iconTint = PeriwinklePrimary,
                    onSelect = { mode ->
                        if (mode != BiometricLockMode.OFF && !BiometricAuthManager.canAuthenticate(context)) {
                            onMessage("Enroll biometrics or device screen lock in Android Settings first.")
                        } else {
                            onBiometricLockChange(mode)
                        }
                    }
                )
                SettingsDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.Vibration,
                    title = "Haptic Feedback",
                    subtitle = "Tactile ticks on buttons, tabs & keypads",
                    checked = settings.hapticFeedbackEnabled,
                    onCheckedChange = onHapticChange,
                    iconTint = SageBright
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.DashboardCustomize,
                    title = "Edit Home Page",
                    subtitle = "${settings.orderedVisibleHomeCards.size} of ${HomeCardType.entries.size} cards visible",
                    iconTint = AmberPrimary,
                    onClick = { showHomeCardsSheet = true }
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.Navigation,
                    title = "Edit Navigation Tabs",
                    subtitle = "Reorder & toggle tabs (Home & More stay anchored)",
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = { showNavTabsSheet = true }
                )
            }
        }

        item { SettingsSectionHeader("Widgets") }
        item {
            SettingsSectionCard {
                SettingsNavRow(
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    title = "Net Worth Widget",
                    subtitle = "Select accounts and time period • ${settings.netWorthWidgetPeriod.label}",
                    iconTint = AmberPrimary,
                    onClick = { showNetWorthWidgetDialog = true }
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "Income/Expense Widget",
                    subtitle = "Select accounts and time period • ${settings.cashFlowWidgetPeriod.label}",
                    iconTint = SageBright,
                    onClick = { showCashFlowWidgetDialog = true }
                )
                SettingsDivider()
                val budgetLabel = if (settings.budgetWidgetTargetId.isBlank()) {
                    "Primary Monthly Budget"
                } else {
                    state.categorySummaries.firstOrNull { it.categoryId == settings.budgetWidgetTargetId }?.categoryName
                        ?: "Selected Category"
                }
                SettingsNavRow(
                    icon = Icons.Rounded.DonutLarge,
                    title = "Budget Widget",
                    subtitle = budgetLabel,
                    iconTint = PeriwinklePrimary,
                    onClick = { showBudgetWidgetDialog = true }
                )
                SettingsDivider()
                ExpressivePillSelectorRow(
                    icon = Icons.Rounded.Palette,
                    title = "Widget Theme",
                    subtitle = "Applies instantly to all active Glance widgets",
                    selected = settings.widgetTheme,
                    options = WidgetTheme.entries,
                    labelFor = { it.label },
                    iconTint = MaterialTheme.colorScheme.primary,
                    onSelect = {
                        haptics.tick()
                        onWidgetThemeChange(it)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeCardsReorderSheet(
    initialOrder: List<String>,
    initialHidden: Set<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>, Set<String>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ordered = remember {
        val base = initialOrder.mapNotNull { name -> runCatching { HomeCardType.valueOf(name) }.getOrNull() }.distinct()
        val missing = HomeCardType.entries.filter { it !in base }
        mutableStateListOf<HomeCardType>().apply { addAll(base + missing) }
    }
    var hidden by remember { mutableStateOf(initialHidden) }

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Edit Home Page", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "Long-press drag handle or use arrows to reorder cards and toggle visibility.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ordered.forEachIndexed { index, card ->
                var dragOffset by remember { mutableFloatStateOf(0f) }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(card) {
                            detectDragGesturesAfterLongPress(
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffset += dragAmount.y
                                    val idx = ordered.indexOf(card)
                                    if (dragOffset > 90f && idx < ordered.lastIndex) {
                                        ordered.removeAt(idx)
                                        ordered.add(idx + 1, card)
                                        dragOffset = 0f
                                    } else if (dragOffset < -90f && idx > 0) {
                                        ordered.removeAt(idx)
                                        ordered.add(idx - 1, card)
                                        dragOffset = 0f
                                    }
                                },
                                onDragEnd = { dragOffset = 0f },
                                onDragCancel = { dragOffset = 0f }
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragHandle,
                            contentDescription = "Reorder",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(card.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(card.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = {
                                if (index > 0) {
                                    ordered.removeAt(index)
                                    ordered.add(index - 1, card)
                                }
                            },
                            enabled = index > 0
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                        }
                        IconButton(
                            onClick = {
                                if (index < ordered.lastIndex) {
                                    ordered.removeAt(index)
                                    ordered.add(index + 1, card)
                                }
                            },
                            enabled = index < ordered.lastIndex
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                        }
                        ExpressiveSettingsSwitch(
                            checked = card.name !in hidden,
                            onCheckedChange = { visible ->
                                hidden = if (visible) hidden - card.name else hidden + card.name
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    onSave(ordered.map { it.name }, hidden)
                },
                shape = RoundedCornerShape(ExpressiveRadii.Button),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Save Home Layout", fontWeight = FontWeight.Bold)
            }
            TextButton(
                onClick = { onSave(DefaultHomeCardsOrder, emptySet()) },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Reset to Default")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NavTabsReorderSheet(
    initialOrder: List<String>,
    initialHidden: Set<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>, Set<String>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ordered = remember {
        val base = initialOrder.mapNotNull { name -> runCatching { AriDestination.valueOf(name) }.getOrNull() }.distinct()
        val missing = AriDestination.entries.filter { it !in base }
        mutableStateListOf<AriDestination>().apply { addAll(base + missing) }
    }
    var hidden by remember { mutableStateOf(initialHidden - setOf("HOME", "MORE")) }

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Edit Navigation Tabs", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "Reorder bottom bar destinations. Home and More stay safely anchored.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ordered.forEachIndexed { index, dest ->
                val anchored = dest == AriDestination.HOME || dest == AriDestination.MORE
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(dest.labelRes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (anchored) "Anchored (always visible)" else "Optional tab",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                if (index > 0) {
                                    ordered.removeAt(index)
                                    ordered.add(index - 1, dest)
                                }
                            },
                            enabled = index > 0
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                        }
                        IconButton(
                            onClick = {
                                if (index < ordered.lastIndex) {
                                    ordered.removeAt(index)
                                    ordered.add(index + 1, dest)
                                }
                            },
                            enabled = index < ordered.lastIndex
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                        }
                        ExpressiveSettingsSwitch(
                            checked = anchored || dest.name !in hidden,
                            enabled = !anchored,
                            onCheckedChange = { visible ->
                                if (!anchored) {
                                    hidden = if (visible) hidden - dest.name else hidden + dest.name
                                }
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = { onSave(ordered.map { it.name }, hidden) },
                shape = RoundedCornerShape(ExpressiveRadii.Button),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Save Navigation Tabs", fontWeight = FontWeight.Bold)
            }
            TextButton(
                onClick = { onSave(DefaultNavTabsOrder, emptySet()) },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Reset to Default")
            }
        }
    }
}
