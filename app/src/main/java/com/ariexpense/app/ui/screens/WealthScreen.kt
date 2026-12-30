package com.ariexpense.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ariexpense.app.R
import com.ariexpense.app.data.model.WealthItemWithDelta
import com.ariexpense.app.ui.components.AnimatedCurrencyText
import com.ariexpense.app.ui.components.AssetsLiabilitiesRatioBar
import com.ariexpense.app.ui.components.CategoryIconBadge
import com.ariexpense.app.ui.components.NetTotalDisplay
import com.ariexpense.app.ui.components.ScallopedHeroCard
import com.ariexpense.app.ui.components.TrendPillBadge
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.theme.AmberPrimary
import com.ariexpense.app.ui.theme.CharcoalContainer
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateUtils
import kotlin.math.abs

@Composable
fun WealthScreen(
    state: MainUiState,
    onShiftMonth: (Long) -> Unit,
    onWealthItemClick: (WealthItemWithDelta) -> Unit,
    onAddWealthItemClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
    val monthUpper = DateUtils.formatMonthLabel(state.selectedWealthMonthKey, uppercase = true)
    val monthDisplay = DateUtils.formatMonthLabel(state.selectedWealthMonthKey, uppercase = false)
    val prevMonthShort = DateUtils.formatShortMonthLabel(
        DateUtils.shiftMonthKey(state.selectedWealthMonthKey, -1)
    )
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 132.dp + navBottom),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.nav_wealth),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (state.wealthAssets.isEmpty() && state.wealthLiabilities.isEmpty()) {
                                "Add assets or liabilities to track your net worth"
                            } else {
                                "Tap any card to update valuation for $monthDisplay"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            haptics.tap()
                            onAddWealthItemClick()
                        },
                        shape = RoundedCornerShape(ExpressiveRadii.Pill)
                    ) {
                        Text("+ Add", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 1. Hero Net Worth Card
            item {
                ScallopedHeroCard(
                    accentColor = AmberPrimary,
                    containerColor = CharcoalContainer
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "${stringResource(R.string.label_net_worth).uppercase()} • $monthUpper",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(10.dp))
                        AnimatedCurrencyText(
                            amount = state.netWorth,
                            showDecimals = false,
                            style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFFF5EFE6)
                        )
                        Spacer(Modifier.height(12.dp))
                        val isPositive = state.netWorthDelta >= 0.0
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrendPillBadge(
                                text = CurrencyFormatter.formatCompactAmount(abs(state.netWorthDelta), currCfg),
                                isPositive = isPositive,
                                positiveColor = SageBright,
                                negativeColor = CoralPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(ExpressiveRadii.Pill),
                                color = AmberPrimary.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "${if (isPositive) "+" else "-"}${String.format("%.1f%%", abs(state.netWorthDeltaPercent))} vs $prevMonthShort",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Assets vs Liabilities Ratio Bar
            item {
                Surface(
                    shape = RoundedCornerShape(ExpressiveRadii.Card),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "${stringResource(R.string.label_assets)} vs ${stringResource(R.string.label_liabilities)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(12.dp))
                        AssetsLiabilitiesRatioBar(
                            assets = state.totalAssets,
                            liabilities = state.totalLiabilities,
                            assetColor = AmberPrimary,
                            liabilityColor = CoralPrimary
                        )
                    }
                }
            }

            // 3. Assets 2-Column Grid
            item {
                Text(
                    text = stringResource(R.string.label_assets),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = AmberPrimary
                )
            }

            val assetPairs = state.wealthAssets.chunked(2)
            if (assetPairs.isEmpty()) {
                item(key = "assets_empty") {
                    Surface(
                        shape = RoundedCornerShape(ExpressiveRadii.GridTile),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ExpressiveRadii.GridTile))
                            .clickable { onAddWealthItemClick() }
                    ) {
                        Text(
                            text = "No assets added yet. Tap + Add to track Savings, FD/RD, Stocks, Mutual Funds, PPF, or Gold.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                assetPairs.forEach { pair ->
                    item(key = "assets_${pair.joinToString("_") { it.itemId }}") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { item ->
                                WealthGridCard(
                                    item = item,
                                    isLiability = false,
                                    currCfg = currCfg,
                                    onClick = {
                                        haptics.tap()
                                        onWealthItemClick(item)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // 4. Liabilities Section
            item {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.label_liabilities),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = CoralPrimary
                )
            }

            if (state.wealthLiabilities.isEmpty()) {
                item(key = "liabilities_empty") {
                    Surface(
                        shape = RoundedCornerShape(ExpressiveRadii.GridTile),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ExpressiveRadii.GridTile))
                            .clickable { onAddWealthItemClick() }
                    ) {
                        Text(
                            text = "No liabilities added yet. Tap + Add to track Credit Cards, Loans, or EMIs.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else state.wealthLiabilities.forEach { item ->
                item(key = item.itemId) {
                    Surface(
                        shape = RoundedCornerShape(ExpressiveRadii.GridTile),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ExpressiveRadii.GridTile))
                            .clickable {
                                haptics.tap()
                                onWealthItemClick(item)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryIconBadge(
                                iconKey = item.iconKey,
                                tint = CoralPrimary,
                                size = 44.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CurrencyFormatter.formatAmount(item.currentValue, currCfg, showDecimals = false),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = CoralPrimary
                                )
                                val deltaText = if (item.delta == 0.0) "No change"
                                else "${if (item.delta > 0) "+" else "-"}${CurrencyFormatter.formatCompactAmount(abs(item.delta), currCfg)}"
                                NetTotalDisplay(
                                    text = deltaText,
                                    isPositive = item.delta <= 0,
                                    positiveColor = SageBright,
                                    negativeColor = CoralPrimary,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Floating Month Selector Pill
        Surface(
            shape = RoundedCornerShape(ExpressiveRadii.Pill),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            tonalElevation = 8.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                IconButton(
                    onClick = {
                        haptics.tick()
                        onShiftMonth(-1)
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = "Previous month",
                        tint = AmberPrimary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = monthDisplay,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.UnfoldMore,
                        contentDescription = null,
                        tint = AmberPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = {
                        haptics.tick()
                        onShiftMonth(1)
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Next month",
                        tint = AmberPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun WealthGridCard(
    item: WealthItemWithDelta,
    isLiability: Boolean,
    currCfg: CurrencyFormatConfig,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (isLiability) CoralPrimary else Color(item.colorHex)
    val positiveDelta = item.delta >= 0.0

    Surface(
        shape = RoundedCornerShape(ExpressiveRadii.GridTile),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .clip(RoundedCornerShape(ExpressiveRadii.GridTile))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryIconBadge(iconKey = item.iconKey, tint = tint, size = 38.dp, iconSize = 20.dp)
                if (item.delta != 0.0) {
                    TrendPillBadge(
                        text = "${if (positiveDelta) "+" else "-"}${CurrencyFormatter.formatCompactAmount(abs(item.delta), currCfg)}",
                        isPositive = positiveDelta,
                        positiveColor = SageBright,
                        negativeColor = CoralPrimary
                    )
                }
            }
            Column {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = CurrencyFormatter.formatAmount(item.currentValue, currCfg, showDecimals = false),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
