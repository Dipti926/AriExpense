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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ariexpense.app.R
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.SyncState
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.settings.HomeCardType
import com.ariexpense.app.ui.components.AnimatedCurrencyText
import com.ariexpense.app.ui.components.AssetsLiabilitiesRatioBar
import com.ariexpense.app.ui.components.BudgetCycleProgressBar
import com.ariexpense.app.ui.components.CashFlowAreaChart
import com.ariexpense.app.ui.components.CategoryIconBadge
import com.ariexpense.app.ui.components.GlassDropdownMenu
import com.ariexpense.app.ui.components.GlassSurface
import com.ariexpense.app.ui.components.NetTotalDisplay
import com.ariexpense.app.ui.components.ScallopedHeroCard
import com.ariexpense.app.ui.components.SyncAvatarChip
import com.ariexpense.app.ui.components.TrendPillBadge
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.theme.AmberPrimary
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.ui.theme.SagePrimary
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateTimeConfig
import com.ariexpense.app.util.DateUtils
import kotlin.math.abs

@Composable
fun HomeScreen(
    state: MainUiState,
    onSelectAccount: (String) -> Unit,
    onAddAccountClick: () -> Unit,
    onEditBudgetClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onOpenTransactionsClick: () -> Unit = {},
    onOpenWealthClick: () -> Unit = {},
    onOpenSummary: () -> Unit = {},
    onEditTransactionClick: (TransactionEntity) -> Unit = {},
    onSyncNowClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
    val dtCfg = DateTimeConfig(
        dateFormatStyle = settings.dateFormatStyle,
        clockFormat = settings.clockFormat,
        firstWeekday = settings.firstWeekday,
        isSystem24Hour = DateUtils.activeDateTimeConfig.isSystem24Hour
    )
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
    val visibleCards = settings.orderedVisibleHomeCards
    val categoryMap = remember(state.categories) { state.categories.associateBy { it.id } }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = modifier
            .fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 120.dp + navBottom),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Greeting Header
        item(key = "header") {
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
                        text = state.preferences.displayName.ifBlank { stringResource(R.string.app_name) },
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.clickable {
                        haptics.tap()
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
                        IconButton(onClick = {
                            haptics.tap()
                            menuExpanded = true
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        GlassDropdownMenu(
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
                                text = { Text("All Spending Summary") },
                                onClick = {
                                    menuExpanded = false
                                    onOpenSummary()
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

        // Ordered, customizable Home Page Cards
        visibleCards.forEach { cardType ->
            when (cardType) {
                HomeCardType.ACCOUNT_SUMMARY -> item(key = "card_accounts") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GlassSurface(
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
                                        haptics.tap()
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
                                    text = "${state.activeAccountTxCount} entries • tap to switch",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }

                        GlassSurface(
                            shape = RoundedCornerShape(ExpressiveRadii.GridTile),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .weight(0.75f)
                                .height(114.dp)
                                .clip(RoundedCornerShape(ExpressiveRadii.GridTile))
                                .clickable {
                                    haptics.tap()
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

                HomeCardType.HERO_BUDGET -> item(key = "card_budget") {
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
                                GlassSurface(
                                    shape = RoundedCornerShape(ExpressiveRadii.Pill),
                                    color = budgetAccent.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.label_budget),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = budgetAccent,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics.tap()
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
                                    text = "Tap the tune icon above to set a monthly ${settings.primaryCurrencyCode} budget target.",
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
                                        "overspent of ${CurrencyFormatter.formatAmount(state.overallBudgetLimit, currCfg, showDecimals = false)}"
                                    } else {
                                        "remaining of ${CurrencyFormatter.formatAmount(state.overallBudgetLimit, currCfg, showDecimals = false)}"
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
                                else "$daysLeft days left in billing cycle • ${CurrencyFormatter.formatCompactAmount(state.currentMonthExpense, currCfg)} spent",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HomeCardType.CASH_FLOW_TREND -> item(key = "card_cashflow") {
                    GlassSurface(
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
                                NetTotalDisplay(
                                    text = CurrencyFormatter.formatCompactAmount(activeAccount?.currentBalance ?: 0.0, currCfg),
                                    isPositive = (activeAccount?.currentBalance ?: 0.0) >= 0,
                                    positiveColor = primaryAccent,
                                    negativeColor = CoralPrimary,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            Spacer(Modifier.height(14.dp))
                            CashFlowAreaChart(
                                points = state.cashFlowPoints,
                                lineColor = primaryAccent
                            )

                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                GlassSurface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = stringResource(R.string.label_income),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        NetTotalDisplay(
                                            text = CurrencyFormatter.formatAmountAuto(state.currentMonthIncome, currCfg),
                                            isPositive = true,
                                            positiveColor = SageBright,
                                            negativeColor = CoralPrimary,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }
                                GlassSurface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = stringResource(R.string.label_expenses),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        NetTotalDisplay(
                                            text = CurrencyFormatter.formatAmountAuto(state.currentMonthExpense, currCfg),
                                            isPositive = false,
                                            positiveColor = SageBright,
                                            negativeColor = CoralPrimary,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HomeCardType.RECENT_TRANSACTIONS -> item(key = "card_recent") {
                    GlassSurface(
                        shape = RoundedCornerShape(ExpressiveRadii.Card),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Recent Transactions",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = {
                                    haptics.tap()
                                    onOpenTransactionsClick()
                                }) {
                                    Text("See all")
                                }
                            }
                            val recent = state.transactions.take(4)
                            if (recent.isEmpty()) {
                                Text(
                                    text = "No transactions logged yet. Tap + to add your first entry.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                recent.forEach { tx ->
                                    val cat = categoryMap[tx.categoryId]
                                    val isPositive = tx.type == TransactionType.INCOME.name
                                    val prefix = when (tx.type) {
                                        TransactionType.INCOME.name -> "+"
                                        TransactionType.TRANSFER.name -> "↔ "
                                        TransactionType.SAVINGS.name -> "★ "
                                        else -> "-"
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                haptics.tap()
                                                onEditTransactionClick(tx)
                                            }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (settings.showCategoryBadges) {
                                            CategoryIconBadge(
                                                iconKey = cat?.iconKey ?: "payments",
                                                tint = Color(cat?.colorHex ?: 0xFF8EC18B),
                                                size = 38.dp,
                                                iconSize = 20.dp
                                            )
                                            Spacer(Modifier.width(10.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = tx.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = "${DateUtils.formatDate(tx.timestamp, dtCfg)} • ${DateUtils.formatTime(tx.timestamp, dtCfg)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        NetTotalDisplay(
                                            text = "$prefix${CurrencyFormatter.formatAmountAuto(tx.amount, currCfg)}",
                                            isPositive = isPositive,
                                            positiveColor = SageBright,
                                            negativeColor = CoralPrimary,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HomeCardType.NET_WORTH_SNAPSHOT -> item(key = "card_networth") {
                    GlassSurface(
                        shape = RoundedCornerShape(ExpressiveRadii.Card),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ExpressiveRadii.Card))
                            .clickable {
                                haptics.tap()
                                onOpenWealthClick()
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.label_net_worth),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberPrimary
                                )
                                TrendPillBadge(
                                    text = "${if (state.netWorthDelta >= 0) "+" else "-"}${CurrencyFormatter.formatCompactAmount(abs(state.netWorthDelta), currCfg)}",
                                    isPositive = state.netWorthDelta >= 0,
                                    positiveColor = SageBright,
                                    negativeColor = CoralPrimary
                                )
                            }
                            AnimatedCurrencyText(
                                amount = state.netWorth,
                                showDecimals = false,
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            AssetsLiabilitiesRatioBar(
                                assets = state.totalAssets,
                                liabilities = state.totalLiabilities,
                                assetColor = AmberPrimary,
                                liabilityColor = CoralPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
