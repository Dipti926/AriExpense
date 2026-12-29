package com.ariexpense.app.ui.screens.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Attachment
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ariexpense.app.R
import com.ariexpense.app.data.settings.ConfirmAmountMode
import com.ariexpense.app.data.settings.InitialInputPrompt
import com.ariexpense.app.data.settings.ScheduledPaidDateMode
import com.ariexpense.app.data.settings.TransactionDensity
import com.ariexpense.app.data.sync.ScheduledTransactionWorker
import com.ariexpense.app.ui.components.ExpressivePillSelectorRow
import com.ariexpense.app.ui.components.ExpressiveSettingsSwitch
import com.ariexpense.app.ui.components.SettingsDivider
import com.ariexpense.app.ui.components.SettingsDropdownRow
import com.ariexpense.app.ui.components.SettingsNavRow
import com.ariexpense.app.ui.components.SettingsScreenHeader
import com.ariexpense.app.ui.components.SettingsSectionCard
import com.ariexpense.app.ui.components.SettingsSectionHeader
import com.ariexpense.app.ui.components.SettingsToggleRow
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.theme.AmberPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.PeriwinklePrimary
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsSettingsScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onTransactionLayoutSave: (TransactionDensity, Boolean, Boolean, Boolean) -> Unit,
    onAttachmentsChange: (Boolean) -> Unit,
    onAutoAddTitlesChange: (Boolean) -> Unit,
    onInitialPromptSelect: (InitialInputPrompt) -> Unit,
    onAutoPayChange: (Boolean) -> Unit,
    onPaidDateModeSelect: (ScheduledPaidDateMode) -> Unit,
    onConfirmAmountModeSelect: (ConfirmAmountMode) -> Unit,
    onBillRemindersSave: (Boolean, Int, Int, Int) -> Unit,
    onOpenPinnedTransactions: () -> Unit,
    onOpenScheduledTransactions: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current

    var showTxLayoutSheet by remember { mutableStateOf(false) }
    var showPromptSheet by remember { mutableStateOf(false) }
    var showRemindersDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onMessage("Notification permission granted")
        } else {
            onMessage("Enable notifications in Android Settings to receive bill reminders")
        }
    }

    if (showTxLayoutSheet) {
        TransactionLayoutSheet(
            onDismiss = { showTxLayoutSheet = false },
            onSave = { density, badges, account, group ->
                onTransactionLayoutSave(density, badges, account, group)
                showTxLayoutSheet = false
            }
        )
    }

    if (showPromptSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPromptSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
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
                Text("Initial Input Prompts", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Choose what focuses or expands automatically when tapping +",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                InitialInputPrompt.entries.forEach { prompt ->
                    val active = settings.initialInputPrompt == prompt
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onInitialPromptSelect(prompt)
                                showPromptSheet = false
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prompt.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(prompt.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (active) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (showRemindersDialog) {
        var enabled by remember { mutableStateOf(settings.billRemindersEnabled) }
        var daysBefore by remember { mutableFloatStateOf(settings.reminderDaysBefore.toFloat()) }
        var hour by remember { mutableFloatStateOf(settings.reminderHour.toFloat()) }
        var minute by remember { mutableStateOf(settings.reminderMinute) }

        AlertDialog(
            onDismissRequest = { showRemindersDialog = false },
            title = { Text("Bill Reminder Notifications") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable reminders", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        ExpressiveSettingsSwitch(
                            checked = enabled,
                            onCheckedChange = { checked ->
                                enabled = checked
                                if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !ScheduledTransactionWorker.hasNotificationPermission(context)
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        )
                    }
                    Column {
                        Text("Remind ${daysBefore.toInt()} day(s) before due date", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = daysBefore,
                            onValueChange = { daysBefore = it },
                            valueRange = 0f..7f,
                            steps = 6
                        )
                    }
                    Column {
                        Text(
                            "Preferred time: ${DateUtils.formatHourMinute(hour.toInt(), minute)}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = hour,
                            onValueChange = { hour = it },
                            valueRange = 6f..22f,
                            steps = 15
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !ScheduledTransactionWorker.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val sent = ScheduledTransactionWorker.sendTestReminderNotification(context)
                                onMessage(if (sent) "Test reminder sent" else "Notifications are disabled for AriExpense")
                            }
                        },
                        shape = RoundedCornerShape(ExpressiveRadii.Pill),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Send Test Notification")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onBillRemindersSave(enabled, daysBefore.toInt(), hour.toInt(), minute)
                    showRemindersDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRemindersDialog = false }) { Text("Cancel") }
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
                title = stringResource(R.string.settings_transactions),
                subtitle = "Entry defaults, attachments, bills & templates",
                onBack = onBack
            )
        }

        // Section: Layout
        item { SettingsSectionHeader("Layout") }
        item {
            SettingsSectionCard {
                SettingsNavRow(
                    icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                    title = "Transactions List & Layout",
                    subtitle = "${settings.txDensity.label} • ${if (settings.showCategoryBadges) "Badges on" else "Badges off"}",
                    iconTint = SageBright,
                    onClick = { showTxLayoutSheet = true }
                )
            }
        }

        // Section: Add New Transactions
        item { SettingsSectionHeader("Add New Transactions") }
        item {
            SettingsSectionCard {
                SettingsToggleRow(
                    icon = Icons.Rounded.Attachment,
                    title = "Add Attachments Button",
                    subtitle = "Show under the notes section",
                    checked = settings.showAttachmentsButton,
                    onCheckedChange = onAttachmentsChange,
                    iconTint = PeriwinklePrimary
                )
                SettingsDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.Title,
                    title = "Automatically Add Titles",
                    subtitle = "When a transaction is added with blank title",
                    checked = settings.autoAddTitles,
                    onCheckedChange = onAutoAddTitlesChange,
                    iconTint = AmberPrimary
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.Keyboard,
                    title = "Initial Input Prompts",
                    subtitle = "When first adding a transaction • ${settings.initialInputPrompt.label}",
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = { showPromptSheet = true }
                )
            }
        }

        // Section: Scheduled Transactions
        item { SettingsSectionHeader("Scheduled Transactions") }
        item {
            SettingsSectionCard {
                SettingsToggleRow(
                    icon = Icons.Rounded.AutoMode,
                    title = "Automatically Pay Transactions",
                    subtitle = "Automatically mark overdue transactions as paid",
                    checked = settings.autoPayScheduled,
                    onCheckedChange = onAutoPayChange,
                    iconTint = SageBright
                )
                SettingsDivider()
                SettingsDropdownRow(
                    icon = Icons.Rounded.EventAvailable,
                    title = "Paid Date",
                    subtitle = "When a transaction is manually marked",
                    selected = settings.scheduledPaidDateMode,
                    options = ScheduledPaidDateMode.entries,
                    labelFor = { it.label },
                    iconTint = PeriwinklePrimary,
                    onSelect = onPaidDateModeSelect
                )
                SettingsDivider()
                ExpressivePillSelectorRow(
                    icon = Icons.Rounded.Verified,
                    title = "Confirm Amount",
                    subtitle = "Prompt before marking a scheduled bill paid",
                    selected = settings.confirmAmountMode,
                    options = ConfirmAmountMode.entries,
                    labelFor = { it.label },
                    iconTint = AmberPrimary,
                    onSelect = onConfirmAmountModeSelect
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Notifications",
                    subtitle = if (settings.billRemindersEnabled) {
                        "${settings.reminderDaysBefore}d before • ${DateUtils.formatHourMinute(settings.reminderHour, settings.reminderMinute)}"
                    } else "Off • Tap to configure bill reminders",
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = { showRemindersDialog = true }
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Manage Scheduled Bills",
                    subtitle = "${state.scheduledTransactions.count { it.isActive }} active recurring schedules",
                    iconTint = SageBright,
                    onClick = onOpenScheduledTransactions
                )
            }
        }

        // Section: Pinned Transactions
        item { SettingsSectionHeader("Pinned Transactions") }
        item {
            SettingsSectionCard {
                SettingsNavRow(
                    icon = Icons.Rounded.PushPin,
                    title = "Manage Pinned Transactions",
                    subtitle = "${state.pinnedTransactions.size} quick-log templates saved",
                    iconTint = AmberPrimary,
                    onClick = onOpenPinnedTransactions
                )
            }
        }
    }
}
