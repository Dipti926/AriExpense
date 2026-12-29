package com.ariexpense.app.ui.components

import android.graphics.Paint
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.model.CategorySpendingSummary
import com.ariexpense.app.data.model.ChartPoint
import com.ariexpense.app.data.settings.AnimationLevel
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.floatSpringSpec
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import kotlin.math.max

/**
 * Smooth gradient area line chart with dashed horizontal gridlines and compact active currency labels.
 */
@Composable
fun CashFlowAreaChart(
    points: List<ChartPoint>,
    lineColor: Color,
    gridColor: Color = MaterialTheme.colorScheme.outlineVariant,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier
) {
    val settings = LocalAppSettings.current
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)

    if (points.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(170.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Add transactions to see your 30-day trend",
                style = MaterialTheme.typography.bodyMedium,
                color = labelColor
            )
        }
        return
    }

    var revealed by remember { mutableStateOf(settings.animationLevel == AnimationLevel.NONE) }
    LaunchedEffect(points.size, settings.animationLevel) {
        revealed = true
    }
    val revealProgress = if (settings.animationLevel == AnimationLevel.NONE) {
        1f
    } else {
        val anim by animateFloatAsState(
            targetValue = if (revealed) 1f else 0f,
            animationSpec = settings.floatSpringSpec(),
            label = "chart_reveal"
        )
        anim
    }

    val minVal = points.minOf { it.value }
    val maxVal = points.maxOf { it.value }
    val range = max(maxVal - minVal, 1000.0)
    val paddedMin = minVal - range * 0.12
    val paddedMax = maxVal + range * 0.12
    val span = paddedMax - paddedMin

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(185.dp)
    ) {
        val leftPad = 112f
        val rightPad = 18f
        val topPad = 18f
        val bottomPad = 38f
        val chartW = size.width - leftPad - rightPad
        val chartH = size.height - topPad - bottomPad

        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        val labelPaint = Paint().apply {
            isAntiAlias = true
            color = labelColor.toArgb()
            textSize = 27f
            textAlign = Paint.Align.RIGHT
        }
        val xLabelPaint = Paint().apply {
            isAntiAlias = true
            color = labelColor.toArgb()
            textSize = 25f
            textAlign = Paint.Align.CENTER
        }

        val gridSteps = 3
        for (i in 0..gridSteps) {
            val fraction = i.toFloat() / gridSteps
            val y = topPad + chartH * (1f - fraction)
            val tickVal = paddedMin + span * fraction
            drawLine(
                color = gridColor.copy(alpha = 0.7f),
                start = Offset(leftPad, y),
                end = Offset(size.width - rightPad, y),
                strokeWidth = 2f,
                pathEffect = dashEffect
            )
            drawContext.canvas.nativeCanvas.drawText(
                CurrencyFormatter.formatCompactAmount(tickVal, currCfg),
                leftPad - 16f,
                y + 9f,
                labelPaint
            )
        }

        val coords = points.mapIndexed { idx, pt ->
            val x = leftPad + (idx.toFloat() / (points.size - 1)) * chartW
            val norm = ((pt.value - paddedMin) / span).toFloat().coerceIn(0f, 1f)
            val y = topPad + chartH * (1f - norm)
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 0 until coords.size - 1) {
                val p0 = coords[i]
                val p1 = coords[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(coords.last().x, topPad + chartH)
            lineTo(coords.first().x, topPad + chartH)
            close()
        }

        clipRect(right = leftPad + chartW * revealProgress.coerceIn(0f, 1f) + 20f) {
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.32f), lineColor.copy(alpha = 0.01f)),
                    startY = topPad,
                    endY = topPad + chartH
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )
        }

        if (revealProgress > 0.9f) {
            val last = coords.last()
            drawCircle(color = lineColor.copy(alpha = 0.28f), radius = 16f, center = last)
            drawCircle(color = lineColor, radius = 8f, center = last)
        }

        val labelIndices = listOf(0, points.size / 3, (points.size * 2) / 3, points.size - 1).distinct()
        labelIndices.forEach { idx ->
            val label = if (idx == points.size - 1) "Today" else points[idx].label
            drawContext.canvas.nativeCanvas.drawText(
                label,
                coords[idx].x,
                size.height - 6f,
                xLabelPaint
            )
        }
    }
}

/**
 * Thick pill-shaped dual-color bar comparing total Assets vs Liabilities.
 */
@Composable
fun AssetsLiabilitiesRatioBar(
    assets: Double,
    liabilities: Double,
    assetColor: Color,
    liabilityColor: Color,
    modifier: Modifier = Modifier
) {
    val settings = LocalAppSettings.current
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
    val total = max(assets + liabilities, 1.0)
    val targetRatio = (assets / total).toFloat().coerceIn(0f, 1f)
    val assetRatio = if (settings.animationLevel == AnimationLevel.NONE) {
        targetRatio
    } else {
        val anim by animateFloatAsState(
            targetValue = targetRatio,
            animationSpec = settings.floatSpringSpec(),
            label = "asset_ratio"
        )
        anim
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            if (assetRatio > 0f) {
                Box(
                    modifier = Modifier
                        .weight(assetRatio.coerceAtLeast(0.02f))
                        .height(20.dp)
                        .background(assetColor)
                )
            }
            val liabWeight = (1f - assetRatio)
            if (liabWeight > 0.01f) {
                Spacer(Modifier.width(3.dp))
                Box(
                    modifier = Modifier
                        .weight(liabWeight.coerceAtLeast(0.02f))
                        .height(20.dp)
                        .background(liabilityColor)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(assetColor)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Assets ${CurrencyFormatter.formatCompactAmount(assets, currCfg)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(liabilityColor)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Liabilities ${CurrencyFormatter.formatCompactAmount(liabilities, currCfg)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = liabilityColor
                )
            }
        }
    }
}

/**
 * Interactive Expense Breakdown Donut Chart showing percentage distribution per category.
 */
@Composable
fun ExpenseDonutChart(
    summaries: List<CategorySpendingSummary>,
    modifier: Modifier = Modifier
) {
    val settings = LocalAppSettings.current
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)
    val active = summaries.filter { it.spent > 0.0 }.sortedByDescending { it.spent }
    val total = active.sumOf { it.spent }
    var selectedId by remember { mutableStateOf<String?>(null) }
    val selected = active.firstOrNull { it.categoryId == selectedId }

    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (active.isEmpty() || total <= 0.0) {
            Text(
                text = "No expenses recorded this month yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 28.dp)
            )
            return
        }

        Box(
            modifier = Modifier.size(196.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(180.dp)) {
                var startAngle = -90f
                val strokeBase = 34f
                active.forEach { item ->
                    val sweep = ((item.spent / total) * 360.0).toFloat()
                    val isSelected = selectedId == item.categoryId
                    drawArc(
                        color = Color(item.colorHex).copy(
                            alpha = if (selectedId == null || isSelected) 1f else 0.35f
                        ),
                        startAngle = startAngle,
                        sweepAngle = (sweep - 2.5f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = Offset(strokeBase / 2, strokeBase / 2),
                        size = Size(size.width - strokeBase, size.height - strokeBase),
                        style = Stroke(width = if (isSelected) strokeBase + 8f else strokeBase, cap = StrokeCap.Round)
                    )
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = selected?.categoryName?.substringBefore(" ") ?: "Total Spent",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = CurrencyFormatter.formatCompactAmount(selected?.spent ?: total, currCfg),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (selected != null) {
                    val pct = (selected.spent / total) * 100.0
                    Text(
                        text = String.format("%.1f%%", pct),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(selected.colorHex)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            active.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { item ->
                        val pct = (item.spent / total) * 100.0
                        val isSelected = selectedId == item.categoryId
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) Color(item.colorHex).copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .clickable {
                                    selectedId = if (isSelected) null else item.categoryId
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(item.colorHex))
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.categoryName.substringBefore(" "),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${String.format("%.0f", pct)}% • ${CurrencyFormatter.formatCompactAmount(item.spent, currCfg)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Semi-circular monthly savings rate gauge.
 */
@Composable
fun SavingsRateGauge(
    savingsRatePercent: Double,
    accentColor: Color,
    negativeColor: Color,
    modifier: Modifier = Modifier
) {
    val settings = LocalAppSettings.current
    val clamped = savingsRatePercent.coerceIn(0.0, 100.0)
    val targetSweep = (clamped / 100.0 * 180.0).toFloat()
    val animatedSweep = if (settings.animationLevel == AnimationLevel.NONE) {
        targetSweep
    } else {
        val anim by animateFloatAsState(
            targetValue = targetSweep,
            animationSpec = settings.floatSpringSpec(),
            label = "savings_gauge"
        )
        anim
    }
    val displayColor = if (savingsRatePercent >= 0) accentColor else negativeColor

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(145.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(width = 220.dp, height = 120.dp)) {
            val strokeW = 24f
            drawArc(
                color = Color.White.copy(alpha = 0.1f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(strokeW / 2, strokeW / 2),
                size = Size(size.width - strokeW, (size.height - strokeW / 2) * 2),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            drawArc(
                color = displayColor,
                startAngle = 180f,
                sweepAngle = animatedSweep.coerceAtLeast(if (savingsRatePercent > 0) 4f else 0f),
                useCenter = false,
                topLeft = Offset(strokeW / 2, strokeW / 2),
                size = Size(size.width - strokeW, (size.height - strokeW / 2) * 2),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }
        Column(
            modifier = Modifier.padding(top = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = String.format("%.1f%%", savingsRatePercent),
                style = MaterialTheme.typography.headlineLarge,
                color = displayColor,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Monthly Savings Rate",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
