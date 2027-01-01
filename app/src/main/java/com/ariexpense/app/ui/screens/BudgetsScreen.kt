package com.ariexpense.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ariexpense.app.R
import com.ariexpense.app.data.model.CategorySpendingSummary
import com.ariexpense.app.ui.components.CategoryIconBadge
import com.ariexpense.app.ui.components.ExpenseDonutChart
import com.ariexpense.app.ui.components.ExpressiveProgressBar
import com.ariexpense.app.ui.components.GlassSurface
import com.ariexpense.app.ui.components.SettingsIconBox
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateUtils
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

@Composable
fun BudgetsScreen(
    state: MainUiState,
    onEditOverallBudget: () -> Unit,
    onEditCategoryBudget: (CategorySpendingSummary) -> Unit,
    onOpenSummary: () -> Unit = {},
    showBackButton: Boolean = false,
    onBack: () -> Unit = {},
    onOpenDataManager: () -> Unit = {},
    onAddBudgetClick: () -> Unit = onEditOverallBudget,
    onOpenBudgetDetail: () -> Unit = onEditOverallBudget,
    onOpenBudgetHistory: () -> Unit = onOpenSummary,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val today = LocalDate.now()
    val ym = runCatching { YearMonth.parse(state.currentMonthKey) }.getOrDefault(YearMonth.from(today))
    val daysInMonth = ym.lengthOfMonth()
    val dayOfMonth = if (YearMonth.from(today) == ym) today.dayOfMonth else daysInMonth
    val todayFraction = (dayOfMonth.toFloat() / daysInMonth.toFloat()).coerceIn(0.08f, 0.92f)
    val daysRemaining = (daysInMonth - dayOfMonth).coerceAtLeast(0)
    val cycleRangeText = "${ym.atDay(1).format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH))} – ${ym.atEndOfMonth().format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH))}"

    LazyColumn(
        modifier = modifier
            .fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 16.dp,
            bottom = if (showBackButton) 36.dp else 120.dp + navBottom
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackButton) {
                    IconButton(onClick = {
                        haptics.tap()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onBackground)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.nav_budgets),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = DateUtils.formatMonthLabel(state.currentMonthKey) + " • Tap any card to adjust limit",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                if (showBackButton) {
                    IconButton(onClick = {
                        haptics.tap()
                        onOpenDataManager()
                    }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit or reorder budgets", tint = cs.onBackground)
                    }
                }
            }
        }

        // Expressive Gradient-Header Hero Budget Card with Today pill
        item {
            val isOver = state.isOverBudget
            val accent = if (isOver) CoralPrimary else cs.primary
            val pct = (state.budgetRatio * 100f).toInt()
            GlassSurface(
                shape = RoundedCornerShape(ExpressiveRadii.HeroCard),
                color = cs.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ExpressiveRadii.HeroCard))
                    .clickable {
                        haptics.tap()
                        onOpenBudgetDetail()
                    }
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        accent.copy(alpha = 0.28f),
                                        cs.primaryContainer.copy(alpha = 0.22f)
                                    )
                                )
                            )
                            .padding(horizontal = 20.dp, vertical = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Budget",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = if (isOver) {
                                        "${CurrencyFormatter.formatAmount(abs(state.budgetRemaining), currCfg, showDecimals = false)} overspent of ${CurrencyFormatter.formatAmount(state.overallBudgetLimit, currCfg, showDecimals = false)}"
                                    } else {
                                        "${CurrencyFormatter.formatAmount(state.budgetRemaining, currCfg, showDecimals = false)} remaining of ${CurrencyFormatter.formatAmount(state.overallBudgetLimit, currCfg, showDecimals = false)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                haptics.tap()
                                onOpenBudgetHistory()
                            }) {
                                Icon(Icons.Rounded.History, contentDescription = "Budget history", tint = accent)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = CurrencyFormatter.formatAmount(state.currentMonthExpense, currCfg, showDecimals = false),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = accent
                            )
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = accent
                            )
                        }

                        // Progress bar with floating Today pill marker
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val pillOffsetX = ((maxWidth * todayFraction) - 24.dp)
                                .coerceIn(0.dp, (maxWidth - 48.dp).coerceAtLeast(0.dp))
                            Column {
                                GlassSurface(
                                    shape = RoundedCornerShape(ExpressiveRadii.Pill),
                                    color = cs.surfaceContainerHighest,
                                    modifier = Modifier.offset(x = pillOffsetX)
                                ) {
                                    Text(
                                        text = "Today",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                ExpressiveProgressBar(
                                    ratio = state.budgetRatio,
                                    barColor = accent,
                                    trackColor = cs.surfaceContainerHighest
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = cycleRangeText,
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                text = "$daysRemaining day${if (daysRemaining == 1) "" else "s"} left",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                }
            }
        }

        // Expense Breakdown Donut Chart Card
        item {
            GlassSurface(
                shape = RoundedCornerShape(ExpressiveRadii.Card),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Expense Breakdown",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap a category pill to inspect percentage",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    ExpenseDonutChart(summaries = state.categorySummaries)
                }
            }
        }

        item(key = "budgets_summary_entry") {
            GlassSurface(
                shape = RoundedCornerShape(ExpressiveRadii.Card),
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ExpressiveRadii.Card))
                    .clickable {
                        haptics.tap()
                        onOpenSummary()
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBox(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.summary_entry_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.summary_entry_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Text(
                text = "Category Budgets",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(state.categorySummaries, key = { it.categoryId }) { cat ->
            val ratio = if (cat.budgetLimit > 0.0) (cat.spent / cat.budgetLimit).toFloat().coerceAtLeast(0f) else 0f
            val over = cat.budgetLimit > 0.0 && cat.spent > cat.budgetLimit
            val barColor = if (over) CoralPrimary else Color(cat.colorHex)
            val remaining = cat.budgetLimit - cat.spent

            GlassSurface(
                shape = RoundedCornerShape(ExpressiveRadii.GridTile),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ExpressiveRadii.GridTile))
                    .clickable {
                        haptics.tap()
                        onEditCategoryBudget(cat)
                    }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryIconBadge(
                            iconKey = cat.iconKey,
                            tint = Color(cat.colorHex),
                            size = 42.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cat.categoryName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${CurrencyFormatter.formatAmount(cat.spent, currCfg, showDecimals = false)} of ${CurrencyFormatter.formatAmount(cat.budgetLimit, currCfg, showDecimals = false)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (over) "-${CurrencyFormatter.formatCompactAmount(abs(remaining), currCfg)}"
                            else "${CurrencyFormatter.formatCompactAmount(remaining, currCfg)} left",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (over) CoralPrimary else barColor
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    ExpressiveProgressBar(
                        ratio = ratio,
                        barColor = barColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                }
            }
        }

        item(key = "add_budget_card") {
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
                        onAddBudgetClick()
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add budget",
                        tint = cs.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }
}
