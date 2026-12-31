package com.ariexpense.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.model.ChartPoint
import com.ariexpense.app.ui.components.CashFlowAreaChart
import com.ariexpense.app.ui.components.CircularBudgetRing
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.SagePrimary
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateUtils
import kotlin.math.abs

/**
 * Exact reference parity BudgetHistoryScreen (Section 4.5):
 *  - Top bar: ← on left; Category filter icon + Edit pencil on right
 *  - Bold History title + active budget name
 *  - Smooth spline area chart with point markers, dashed target reference line, timeframe toggle
 *  - Reverse-chronological cycle cards with thick 56dp CircularBudgetRing + centered %
 *  - Bottom View More pill button
 */
@Composable
fun BudgetHistoryScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onEditBudget: () -> Unit,
    onOpenPeriodDetail: (String) -> Unit
) {
    var visibleCount by remember { mutableIntStateOf(6) }
    val periods = state.budgetHistoryPeriods.take(visibleCount)
    val chartPeriods = periods.reversed()
    val chartPoints = remember(chartPeriods) {
        chartPeriods.map { p ->
            ChartPoint(
                label = if (p.isCurrent) "Now" else DateUtils.formatShortMonthLabel(p.monthKey).substringBefore(" "),
                value = p.spent
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Row {
                    IconButton(onClick = { onOpenPeriodDetail(state.currentMonthKey) }) {
                        Icon(Icons.Rounded.Category, contentDescription = "Category Breakdown")
                    }
                    IconButton(onClick = onEditBudget) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Budget")
                    }
                }
            }
        }

        // Title Header
        item {
            Column {
                Text(
                    text = "History",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Budget",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Smooth Spline Area Chart Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Last $visibleCount Periods",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable {
                                    visibleCount = when (visibleCount) {
                                        6 -> 12
                                        else -> 6
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.History, contentDescription = "Toggle window", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    CashFlowAreaChart(
                        points = chartPoints,
                        lineColor = SagePrimary,
                        targetReferenceValue = state.overallBudgetLimit.takeIf { it > 0.0 },
                        showPointMarkers = true
                    )
                }
            }
        }

        // Cycle History Cards
        items(periods, key = { it.monthKey }) { period ->
            val ringColor = if (period.isOver) CoralPrimary else SagePrimary
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onOpenPeriodDetail(period.monthKey) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = period.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (period.limit <= 0.0) {
                                "${CurrencyFormatter.formatInr(period.spent)} spent"
                            } else if (period.isOver) {
                                "${CurrencyFormatter.formatInr(abs(period.remaining))} overspent of ${CurrencyFormatter.formatInr(period.limit)}"
                            } else {
                                "${CurrencyFormatter.formatInr(period.remaining)} remaining of ${CurrencyFormatter.formatInr(period.limit)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (period.isOver) CoralPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    CircularBudgetRing(
                        ratio = period.ratio,
                        ringColor = ringColor,
                        size = 56.dp
                    )
                }
            }
        }

        // View More pagination button
        if (visibleCount < state.budgetHistoryPeriods.size) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FilledTonalButton(
                        onClick = { visibleCount = state.budgetHistoryPeriods.size },
                        shape = RoundedCornerShape(ExpressiveRadii.Pill)
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("View More", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
