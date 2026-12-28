package com.ariexpense.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.model.SyncState
import com.ariexpense.app.ui.components.AnimatedCurrencyText
import com.ariexpense.app.ui.components.BudgetCycleProgressBar
import com.ariexpense.app.ui.components.CashFlowAreaChart
import com.ariexpense.app.ui.components.ScallopedHeroCard
import com.ariexpense.app.ui.components.SyncAvatarChip
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.ui.theme.SagePrimary
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateUtils
import kotlin.math.abs

@Composable
fun HomeScreen(
    state: MainUiState,
    onSelectAccount: (String) -> Unit,
    onAddAccountClick: () -> Unit,
    onEditBudgetClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onSyncNowClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val greeting = remember { DateUtils.greetingForNow() }
    val (cycleStart, cycleEnd, daysLeft) = remember(state.currentMonthKey) {
        DateUtils.billingCycleBounds(state.currentMonthKey)
    }
    val todayCycleProgress = remember(state.currentMonthKey) {
        DateUtils.billingCycleProgress(state.currentMonthKey)
    }
    var menuExpanded by remember { mutableStateOf(false) }

    val primaryAccent = MaterialTheme.colorScheme.primary
    val activeAccount = state.activeAccount

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Greeting Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = state.preferences.displayName.ifBlank { "AriExpense" },
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSettingsClick()
                    }) {
                        SyncAvatarChip(
                            displayName = state.preferences.displayName,
                            isSignedIn = state.preferences.googleEmail != null,
                            isSyncing = state.syncState == SyncState.SYNCING,
                            accentColor = primaryAccent
                        )
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Sync to Google Drive") },
                                onClick = {
                                    menuExpanded = false
                                    onSyncNowClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Edit Monthly Budget") },
                                onClick = {
                                    menuExpanded = false
                                    onEditBudgetClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Settings & Themes") },
                                onClick = {
                                    menuExpanded = false
                                    onOpenSettingsClick()
                                }
                            )
                        }
                    }
                }
            }
        }

        // 2. Account Quick-Access Row (2-column chunky rounded cards)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Active account summary card (tap cycles through accounts)
                Surface(
                    shape = RoundedCornerShape(ExpressiveRadii.GridTile),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .weight(1.25f)
                        .border(
                            width = 1.dp,
                            color = primaryAccent.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(ExpressiveRadii.GridTile)
                        )
                        .clip(RoundedCornerShape(ExpressiveRadii.GridTile))
                        .clickable {
                            if (state.accounts.size > 1 && activeAccount != null) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val idx = state.accounts.indexOfFirst { it.id == activeAccount.id }
                                val next = state.accounts[(idx + 1) % state.accounts.size]
                                onSelectAccount(next.id)
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = primaryAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = activeAccount?.name ?: "Bank",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(primaryAccent)
                            )
                        }

                        val balance = activeAccount?.currentBalance ?: 0.0
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnimatedCurrencyText(
                                amount = balance,
                                showDecimals = true,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = if (balance >= 0) Icons.Rounded.ArrowDropUp else Icons.Rounded.ArrowDropDown,
                                contentDescription = null,
                                tint = if (balance >= 0) SageBright else CoralPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = "${state.activeAccountTxCount} transactions • tap to switch",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                // + Account card
                Surface(
                    shape = RoundedCornerShape(ExpressiveRadii.GridTile),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .weight(0.75f)
                        .height(114.dp)
                        .clip(RoundedCornerShape(ExpressiveRadii.GridTile))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAddAccountClick()
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(primaryAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add account",
                                tint = primaryAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Account",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${state.accounts.size} linked",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3. Hero Budget Card (Expressive Scalloped Container)
        item {
            val isOver = state.isOverBudget
            val budgetAccent = if (isOver) CoralPrimary else SagePrimary
            ScallopedHeroCard(
                accentColor = budgetAccent,
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(ExpressiveRadii.Pill),
                            color = budgetAccent.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "Budget",
                                style = MaterialTheme.typography.labelLarge,
                                color = budgetAccent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onEditBudgetClick()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Edit budget",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    if (state.overallBudgetLimit <= 0.0) {
                        Text(
                            text = "No budget set",
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap the settings icon above to set a monthly INR budget target.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val headlineAmount = abs(state.budgetRemaining)
                        AnimatedCurrencyText(
                            amount = headlineAmount,
                            showDecimals = false,
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (isOver) CoralPrimary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isOver) {
                                "overspent of ${CurrencyFormatter.formatInr(state.overallBudgetLimit)}"
                            } else {
                                "remaining of ${CurrencyFormatter.formatInr(state.overallBudgetLimit)}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isOver) CoralPrimary.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    BudgetCycleProgressBar(
                        spendRatio = state.budgetRatio,
                        todayRatio = todayCycleProgress,
                        startLabel = cycleStart,
                        endLabel = cycleEnd,
                        barColor = budgetAccent,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (daysLeft == 0) "Last day of billing cycle"
                        else "$daysLeft days left in billing cycle • ${CurrencyFormatter.formatCompact(state.currentMonthExpense)} spent",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 4. Cash Flow Trend Chart Card
        item {
            Surface(
                shape = RoundedCornerShape(ExpressiveRadii.Card),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Cash Flow Trend",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "30-day balance • ${activeAccount?.name ?: "Bank"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(ExpressiveRadii.Pill),
                            color = primaryAccent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = CurrencyFormatter.formatCompact(activeAccount?.currentBalance ?: 0.0),
                                style = MaterialTheme.typography.labelLarge,
                                color = primaryAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    CashFlowAreaChart(
                        points = state.cashFlowPoints,
                        lineColor = primaryAccent
                    )
                }
            }
        }

        // 5. Compact Monthly Income vs Expense Snapshot
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ExpressiveRadii.GridTile),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Income",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = CurrencyFormatter.formatInr(state.currentMonthIncome),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = SageBright
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(ExpressiveRadii.GridTile),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Expenses",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = CurrencyFormatter.formatInr(state.currentMonthExpense),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = CoralPrimary
                        )
                    }
                }
            }
        }
    }
}
