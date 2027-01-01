package com.ariexpense.app.ui.screens.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.ariexpense.app.data.local.AccountEntity
import com.ariexpense.app.ui.components.GlassAlertDialog
import com.ariexpense.app.ui.components.GlassDropdownMenu
import com.ariexpense.app.ui.components.GlassSurface
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter

private val accountAccentColors = listOf(0xFF9EB5F8L, 0xFF6BB595L, 0xFFF2C17EL, 0xFFE57373L, 0xFFBA68C8L, 0xFF4DD0E1L)

@Composable
fun AccountsScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onOpenDataManager: () -> Unit,
    onAddAccountClick: () -> Unit,
    onOpenAccountTransactions: (String) -> Unit,
    onUpdateAccount: (accountId: String, name: String, institution: String, accountType: String, colorHex: Long) -> Unit,
    onSetPrimaryAccount: (String) -> Unit,
    onAdjustBalance: (String, Double) -> Unit,
    onDeleteAccount: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)

    var menuExpanded by remember { mutableStateOf(false) }
    var activeAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var showAdjustDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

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
                text = "Accounts",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onBackground,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                haptics.tap()
                onOpenDataManager()
            }) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit or reorder accounts", tint = cs.onBackground)
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = cs.onBackground)
                }
                GlassDropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Add Account") },
                        onClick = {
                            menuExpanded = false
                            onAddAccountClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Edit / Reorder Data") },
                        onClick = {
                            menuExpanded = false
                            onOpenDataManager()
                        }
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.accounts, key = { it.id }) { acc ->
                val txCount = state.transactions.count { it.accountId == acc.id || it.toAccountId == acc.id }
                val accent = Color(acc.colorHex)
                val isPositive = acc.currentBalance >= 0.0

                GlassSurface(
                    shape = RoundedCornerShape(ExpressiveRadii.Card),
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(ExpressiveRadii.Card))
                        .clickable {
                            haptics.tap()
                            activeAccount = acc
                        }
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .width(7.dp)
                                .fillMaxHeight()
                                .background(accent)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (acc.isDefault) {
                                        GlassSurface(
                                            shape = RoundedCornerShape(ExpressiveRadii.Pill),
                                            color = cs.primaryContainer
                                        ) {
                                            Text(
                                                text = "Primary",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${settings.primaryCurrencyCode} • $txCount transaction${if (txCount == 1) "" else "s"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${if (isPositive) "▲ " else "▼ "}${CurrencyFormatter.formatAmount(kotlin.math.abs(acc.currentBalance), currCfg, showDecimals = true)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isPositive) SageBright else CoralPrimary
                            )
                        }
                    }
                }
            }

            // Large outlined + card underneath
            item(key = "add_account_card") {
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
                            onAddAccountClick()
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Create new account",
                            tint = cs.primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
    }

    val selected = activeAccount
    if (selected != null && !showAdjustDialog && !showEditDialog && !showDeleteConfirm) {
        GlassAlertDialog(
            onDismissRequest = { activeAccount = null },
            title = { Text(selected.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Balance: ${CurrencyFormatter.formatAmount(selected.currentBalance, currCfg, showDecimals = true)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selected.currentBalance >= 0) SageBright else CoralPrimary
                    )
                    TextButton(onClick = {
                        val id = selected.id
                        activeAccount = null
                        onOpenAccountTransactions(id)
                    }) { Text("View Transactions") }
                    TextButton(onClick = { showEditDialog = true }) { Text("Edit Account Details") }
                    TextButton(onClick = { showAdjustDialog = true }) { Text("Adjust Balance") }
                    if (!selected.isDefault) {
                        TextButton(onClick = {
                            onSetPrimaryAccount(selected.id)
                            activeAccount = null
                        }) {
                            Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Set as Primary")
                        }
                    }
                    if (state.accounts.size > 1) {
                        TextButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CoralPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Delete Account", color = CoralPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeAccount = null }) { Text("Close") }
            }
        )
    }

    if (selected != null && showAdjustDialog) {
        var balText by remember(selected.id) { mutableStateOf(selected.currentBalance.toString()) }
        GlassAlertDialog(
            onDismissRequest = { showAdjustDialog = false },
            title = { Text("Adjust Balance") },
            text = {
                OutlinedTextField(
                    value = balText,
                    onValueChange = { if (it.matches(Regex("^-?\\d*\\.?\\d{0,2}$"))) balText = it },
                    label = { Text("New Balance (${settings.primaryCurrencyCode})") },
                    prefix = { Text("${currCfg.symbol} ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    balText.toDoubleOrNull()?.let { onAdjustBalance(selected.id, it) }
                    showAdjustDialog = false
                    activeAccount = null
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showAdjustDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (selected != null && showEditDialog) {
        var name by remember(selected.id) { mutableStateOf(selected.name) }
        var institution by remember(selected.id) { mutableStateOf(selected.institution) }
        var colorHex by remember(selected.id) { mutableLongStateOf(selected.colorHex) }
        GlassAlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Account Name") }, singleLine = true)
                    OutlinedTextField(value = institution, onValueChange = { institution = it }, label = { Text("Institution") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        accountAccentColors.forEach { hex ->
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
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = {
                    onUpdateAccount(selected.id, name.trim(), institution.trim(), selected.accountType, colorHex)
                    showEditDialog = false
                    activeAccount = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (selected != null && showDeleteConfirm) {
        val count = state.transactions.count { it.accountId == selected.id || it.toAccountId == selected.id }
        GlassAlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete '${selected.name}'?") },
            text = { Text("This account is linked to $count transaction(s). Deleting it removes it from active account selectors.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteAccount(selected.id)
                    showDeleteConfirm = false
                    activeAccount = null
                }) { Text("Delete", color = cs.onPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
