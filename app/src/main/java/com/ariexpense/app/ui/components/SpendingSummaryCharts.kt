package com.ariexpense.app.ui.components

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.settings.AnimationLevel
import com.ariexpense.app.data.settings.SummaryCycleUnit
import com.ariexpense.app.data.settings.SummaryHistoryChartMode
import com.ariexpense.app.ui.state.HistoricalPeriodSummary
import com.ariexpense.app.ui.state.SummaryCategoryBreakdown
import com.ariexpense.app.ui.state.SummaryChartPoint
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.ui.theme.floatSpringSpec
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateTimeConfig
import com.ariexpense.app.util.DateUtils
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Scrubbable Balance / Net Cash Flow area line chart with vertical gradient fill,
 * dashed horizontal gridlines, compact currency Y-axis labels, and touch tooltip pill.
 */
@Composable
fun InteractiveBalanceLineChart(
    points: List<SummaryChartPoint>,
    isPositiveOverall: Boolean,
    currCfg: CurrencyFormatConfig,
    dtCfg: DateTimeConfig,
    modifier: Modifier = Modifier
) {
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val lineColor = if (isPositiveOverall) SageBright else CoralPrimary

    Surface(
        shape = RoundedCornerShape(ExpressiveRadii.Card),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            var scrubbedIndex by remember(points) { mutableStateOf<Int?>(null) }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Balance & Cash Flow",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (scrubbedIndex == null) "Drag or tap along chart to inspect" else "Tap point again to clear",
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor
                    )
                }

                val activePt = scrubbedIndex?.let { points.getOrNull(it) }
                if (activePt != null) {
                    val ptColor = if (activePt.value >= -0.004) SageBright else CoralPrimary
                    Surface(
                        shape = RoundedCornerShape(ExpressiveRadii.Pill),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = DateUtils.formatDate(activePt.epochMillis, dtCfg),
                                style = MaterialTheme.typography.labelSmall,
                                color = labelColor
                            )
                            Text(
                                text = CurrencyFormatter.formatAmountAuto(activePt.value, currCfg, showSign = true),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = ptColor
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (points.size < 2) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Add transactions in this period to view cash flow trend",
                        style = MaterialTheme.typography.bodyMedium,
                        color = labelColor,
                        textAlign = TextAlign.Center
                    )
                }
                return@Column
            }

            var revealed by remember(points.size) {
                mutableStateOf(settings.animationLevel == AnimationLevel.NONE)
            }
            LaunchedEffect(points.size, settings.animationLevel) {
                revealed = true
            }
            val revealProgress = if (settings.animationLevel == AnimationLevel.NONE) {
                1f
            } else {
                val anim by animateFloatAsState(
                    targetValue = if (revealed) 1f else 0f,
                    animationSpec = settings.floatSpringSpec(),
                    label = "summary_line_reveal"
                )
                anim
            }

            val rawMin = points.minOf { it.value }
            val rawMax = points.maxOf { it.value }
            val spanRaw = max(rawMax - rawMin, 100.0)
            val paddedMin = if (rawMin >= 0.0 && rawMin < spanRaw * 0.15) 0.0 else rawMin - spanRaw * 0.12
            val paddedMax = rawMax + spanRaw * 0.14
            val span = max(paddedMax - paddedMin, 1.0)
            val density = LocalDensity.current

            val leftPadPx = with(density) { 58.dp.toPx() }
            val rightPadPx = with(density) { 12.dp.toPx() }
            val topPadPx = with(density) { 10.dp.toPx() }
            val bottomPadPx = with(density) { 26.dp.toPx() }
            val yTextSize = with(density) { 10.5.dp.toPx() }
            val xTextSize = with(density) { 10.dp.toPx() }

            fun resolveIndex(touchX: Float, widthPx: Float): Int {
                val chartW = (widthPx - leftPadPx - rightPadPx).coerceAtLeast(1f)
                val norm = ((touchX - leftPadPx) / chartW).coerceIn(0f, 1f)
                return (norm * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val idx = resolveIndex(offset.x, size.width.toFloat())
                            val next = if (scrubbedIndex == idx) null else idx
                            if (next != scrubbedIndex) haptics.tick()
                            scrubbedIndex = next
                        }
                    }
                    .pointerInput(points) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                val idx = resolveIndex(offset.x, size.width.toFloat())
                                if (idx != scrubbedIndex) haptics.tick()
                                scrubbedIndex = idx
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val idx = resolveIndex(change.position.x, size.width.toFloat())
                                if (idx != scrubbedIndex) {
                                    haptics.tick()
                                    scrubbedIndex = idx
                                }
                            }
                        )
                    }
            ) {
                val chartW = (size.width - leftPadPx - rightPadPx).coerceAtLeast(1f)
                val chartH = (size.height - topPadPx - bottomPadPx).coerceAtLeast(1f)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)

                val yLabelPaint = Paint().apply {
                    isAntiAlias = true
                    color = labelColor.toArgb()
                    textSize = yTextSize
                    textAlign = Paint.Align.RIGHT
                }
                val xLabelPaint = Paint().apply {
                    isAntiAlias = true
                    color = labelColor.toArgb()
                    textSize = xTextSize
                    textAlign = Paint.Align.CENTER
                }

                val gridSteps = 4
                for (i in 0..gridSteps) {
                    val frac = i.toFloat() / gridSteps
                    val y = topPadPx + chartH * (1f - frac)
                    val tickVal = paddedMin + span * frac
                    drawLine(
                        color = gridColor.copy(alpha = 0.65f),
                        start = Offset(leftPadPx, y),
                        end = Offset(size.width - rightPadPx, y),
                        strokeWidth = 2f,
                        pathEffect = dashEffect
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        CurrencyFormatter.formatCompactAmount(tickVal, currCfg),
                        leftPadPx - 10f,
                        y + yTextSize * 0.35f,
                        yLabelPaint
                    )
                }

                // Zero reference baseline when series crosses 0
                if (paddedMin < 0.0 && paddedMax > 0.0) {
                    val zeroNorm = ((0.0 - paddedMin) / span).toFloat().coerceIn(0f, 1f)
                    val zeroY = topPadPx + chartH * (1f - zeroNorm)
                    drawLine(
                        color = labelColor.copy(alpha = 0.45f),
                        start = Offset(leftPadPx, zeroY),
                        end = Offset(size.width - rightPadPx, zeroY),
                        strokeWidth = 2.5f
                    )
                }

                val coords = points.mapIndexed { idx, pt ->
                    val x = leftPadPx + (idx.toFloat() / (points.size - 1).coerceAtLeast(1)) * chartW
                    val norm = ((pt.value - paddedMin) / span).toFloat().coerceIn(0f, 1f)
                    val y = topPadPx + chartH * (1f - norm)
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
                    lineTo(coords.last().x, topPadPx + chartH)
                    lineTo(coords.first().x, topPadPx + chartH)
                    close()
                }

                clipRect(right = leftPadPx + chartW * revealProgress.coerceIn(0f, 1f) + 12f) {
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.30f), lineColor.copy(alpha = 0.02f)),
                            startY = topPadPx,
                            endY = topPadPx + chartH
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(width = 5.5f, cap = StrokeCap.Round)
                    )
                }

                val highlightedIdx = scrubbedIndex
                if (highlightedIdx != null && highlightedIdx in coords.indices) {
                    val ptOffset = coords[highlightedIdx]
                    val ptColor = if (points[highlightedIdx].value >= -0.004) SageBright else CoralPrimary
                    drawLine(
                        color = ptColor.copy(alpha = 0.7f),
                        start = Offset(ptOffset.x, topPadPx),
                        end = Offset(ptOffset.x, topPadPx + chartH),
                        strokeWidth = 2.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
                    drawCircle(color = ptColor.copy(alpha = 0.25f), radius = 18f, center = ptOffset)
                    drawCircle(color = ptColor, radius = 8.5f, center = ptOffset)
                    drawCircle(color = Color.White, radius = 3.5f, center = ptOffset)
                } else if (revealProgress > 0.9f) {
                    val last = coords.last()
                    drawCircle(color = lineColor.copy(alpha = 0.28f), radius = 14f, center = last)
                    drawCircle(color = lineColor, radius = 7f, center = last)
                }

                // Sparse X-axis labels
                val labelIndices = when {
                    points.size <= 3 -> points.indices.toList()
                    else -> listOf(
                        0,
                        points.size / 3,
                        (points.size * 2) / 3,
                        points.lastIndex
                    ).distinct()
                }
                labelIndices.forEach { idx ->
                    val x = coords[idx].x.coerceIn(leftPadPx + 20f, size.width - rightPadPx - 20f)
                    drawContext.canvas.nativeCanvas.drawText(
                        points[idx].axisLabel,
                        x,
                        size.height - 4f,
                        xLabelPaint
                    )
                }
            }
        }
    }
}

/**
 * Dual horizontal pill-shaped stacked bars comparing Outgoing vs Incoming categories.
 * Tapping any segment selects that category and direction below.
 */
@Composable
fun StackedComparisonBarsCard(
    outgoingTotal: Double,
    incomingTotal: Double,
    outgoingCategories: List<SummaryCategoryBreakdown>,
    incomingCategories: List<SummaryCategoryBreakdown>,
    selectedCategoryKey: String?,
    selectedDirectionIsIncoming: Boolean,
    currCfg: CurrencyFormatConfig,
    onSelectCategory: (normalizedKey: String, isIncoming: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val maxTotal = max(max(outgoingTotal, incomingTotal), 1.0)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(ExpressiveRadii.Card),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Outgoing vs. Incoming",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            StackedDirectionBar(
                label = "▼ Outgoing",
                total = outgoingTotal,
                maxScale = maxTotal,
                accentColor = CoralPrimary,
                categories = outgoingCategories,
                isIncoming = false,
                selectedKey = if (!selectedDirectionIsIncoming) selectedCategoryKey else null,
                currCfg = currCfg,
                onSelectCategory = { key -> onSelectCategory(key, false) }
            )

            StackedDirectionBar(
                label = "▲ Incoming",
                total = incomingTotal,
                maxScale = maxTotal,
                accentColor = SageBright,
                categories = incomingCategories,
                isIncoming = true,
                selectedKey = if (selectedDirectionIsIncoming) selectedCategoryKey else null,
                currCfg = currCfg,
                onSelectCategory = { key -> onSelectCategory(key, true) }
            )

            // Scale tick labels underneath
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = CurrencyFormatter.formatCompactAmount(0.0, currCfg),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
                Text(
                    text = CurrencyFormatter.formatCompactAmount(maxTotal / 2.0, currCfg),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
                Text(
                    text = CurrencyFormatter.formatCompactAmount(maxTotal, currCfg),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }
        }
    }
}

@Composable
private fun StackedDirectionBar(
    label: String,
    total: Double,
    maxScale: Double,
    accentColor: Color,
    categories: List<SummaryCategoryBreakdown>,
    isIncoming: Boolean,
    selectedKey: String?,
    currCfg: CurrencyFormatConfig,
    onSelectCategory: (String) -> Unit
) {
    val haptics = LocalAriHaptics.current
    val fillFraction = (total / maxScale).toFloat().coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = CurrencyFormatter.formatAmountAuto(total, currCfg),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            if (categories.isNotEmpty() && fillFraction > 0f) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth(fillFraction.coerceAtLeast(0.04f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(ExpressiveRadii.Pill)),
                    horizontalArrangement = Arrangement.spacedBy(1.5.dp)
                ) {
                    val activeCats = categories.filter { it.totalAmount > 0.0 }
                    val sum = activeCats.sumOf { it.totalAmount }.coerceAtLeast(1.0)
                    activeCats.forEach { cat ->
                        val weight = (cat.totalAmount / sum).toFloat().coerceAtLeast(0.015f)
                        val isDimmed = selectedKey != null && selectedKey != cat.normalizedKey
                        val segColor = Color(cat.colorHex).copy(alpha = if (isDimmed) 0.30f else 1f)
                        Box(
                            modifier = Modifier
                                .weight(weight)
                                .fillMaxHeight()
                                .background(segColor)
                                .clickable {
                                    haptics.tick()
                                    onSelectCategory(cat.normalizedKey)
                                }
                        )
                    }
                }
            } else if (total > 0.0 && fillFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fillFraction.coerceAtLeast(0.04f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                        .background(if (isIncoming) SageBright else CoralPrimary)
                )
            }
        }
    }
}

private data class DonutSliceArc(
    val breakdown: SummaryCategoryBreakdown,
    val startAngleDeg: Float,
    val sweepAngleDeg: Float,
    val midAngleDeg: Float
)

/**
 * Expressive multi-segment donut chart with circular CategoryIconBadge callouts positioned
 * cleanly around the outer perimeter using an angular anti-collision pass.
 */
@Composable
fun InteractiveDonutWithCallouts(
    categories: List<SummaryCategoryBreakdown>,
    totalAmount: Double,
    isIncoming: Boolean,
    selectedCategoryKey: String?,
    currCfg: CurrencyFormatConfig,
    onSelectCategory: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val active = remember(categories) {
        categories.filter { it.totalAmount > 0.0 }.sortedByDescending { it.totalAmount }
    }
    val effectiveTotal = remember(active, totalAmount) {
        max(totalAmount, active.sumOf { it.totalAmount }).coerceAtLeast(0.0)
    }

    if (active.isEmpty() || effectiveTotal <= 0.0) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(170.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isIncoming) "No incoming entries in this period." else "No outgoing entries in this period.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val slices = remember(active, effectiveTotal) {
        var angle = -90f
        active.map { cat ->
            val sweep = ((cat.totalAmount / effectiveTotal) * 360.0).toFloat()
            val mid = angle + sweep / 2f
            val arc = DonutSliceArc(cat, angle, sweep, mid)
            angle += sweep
            arc
        }
    }

    // Choose up to 8 perimeter callout badges and separate colliding angles cleanly
    val calloutItems = remember(slices) {
        val eligible = slices
            .filter { it.sweepAngleDeg >= 14f }
            .sortedByDescending { it.sweepAngleDeg }
            .take(8)
            .sortedBy { it.midAngleDeg }
            .toMutableList()
        val adjustedAngles = eligible.map { it.midAngleDeg }.toMutableList()
        val minGapDeg = 28f
        if (adjustedAngles.size > 1) {
            repeat(3) {
                for (i in adjustedAngles.indices) {
                    val nextIdx = (i + 1) % adjustedAngles.size
                    val a = adjustedAngles[i]
                    val b = if (nextIdx == 0) adjustedAngles[nextIdx] + 360f else adjustedAngles[nextIdx]
                    val diff = b - a
                    if (diff < minGapDeg) {
                        val push = (minGapDeg - diff) / 2f
                        adjustedAngles[i] = a - push
                        val nextRaw = adjustedAngles[nextIdx] + push
                        adjustedAngles[nextIdx] = nextRaw
                    }
                }
            }
        }
        eligible.mapIndexed { idx, arc -> arc to adjustedAngles[idx] }
    }

    val selectedSlice = slices.firstOrNull { it.breakdown.normalizedKey == selectedCategoryKey }
    val selectedBreakdown = selectedSlice?.breakdown

    // Rotate selected slice smoothly to the top (-90 deg)
    val rawTargetRotation = if (selectedSlice != null) {
        var delta = -90f - selectedSlice.midAngleDeg
        while (delta <= -180f) delta += 360f
        while (delta > 180f) delta -= 360f
        delta
    } else {
        0f
    }
    val rotationDeg = if (settings.animationLevel == AnimationLevel.NONE) {
        rawTargetRotation
    } else {
        val animatedRot by animateFloatAsState(
            targetValue = rawTargetRotation,
            animationSpec = settings.floatSpringSpec(),
            label = "donut_rotation"
        )
        animatedRot
    }
    val currentRotation by rememberUpdatedState(rotationDeg)

    val selectionExpandAnim = remember { Animatable(0f) }
    LaunchedEffect(selectedCategoryKey, settings.animationLevel) {
        if (selectedCategoryKey == null) {
            selectionExpandAnim.snapTo(0f)
        } else if (settings.animationLevel == AnimationLevel.NONE) {
            selectionExpandAnim.snapTo(1f)
        } else {
            selectionExpandAnim.snapTo(0f)
            selectionExpandAnim.animateTo(1f, settings.floatSpringSpec())
        }
    }
    val expandFactor = selectionExpandAnim.value

    val animProgress = if (settings.animationLevel == AnimationLevel.NONE) {
        1f
    } else {
        var started by remember(active.size, isIncoming) { mutableStateOf(false) }
        LaunchedEffect(active.size, isIncoming) { started = true }
        val animated by animateFloatAsState(
            targetValue = if (started) 1f else 0.08f,
            animationSpec = settings.floatSpringSpec(),
            label = "donut_sweep"
        )
        animated
    }

    val density = LocalDensity.current
    val donutDiameterDp = 192.dp
    val ringStrokeBaseDp = 28.dp
    val badgeSizeDp = 34.dp
    val badgeOrbitRadiusDp = 122.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(286.dp),
            contentAlignment = Alignment.Center
        ) {
            val centerX = with(density) { maxWidth.toPx() / 2f }
            val centerY = with(density) { maxHeight.toPx() / 2f }
            val donutPx = with(density) { donutDiameterDp.toPx() }
            val strokeBasePx = with(density) { ringStrokeBaseDp.toPx() }
            val orbitRadiusPx = with(density) { badgeOrbitRadiusDp.toPx() }
            val badgeHalfPx = with(density) { (badgeSizeDp / 2).toPx() }

            val hitOuterPx = donutPx / 2f + with(density) { 14.dp.toPx() }
            val hitInnerPx = donutPx / 2f - strokeBasePx - with(density) { 12.dp.toPx() }

            // Subtle connector ticks linking each slice's outer arc to its perimeter callout badge
            Canvas(modifier = Modifier.fillMaxSize()) {
                val canvasCenter = Offset(size.width / 2f, size.height / 2f)
                val arcOuterBase = donutPx / 2f
                val badgeEdgeRadius = orbitRadiusPx - badgeHalfPx
                calloutItems.forEach { (arc, placedAngleDeg) ->
                    val isSelected = selectedCategoryKey == arc.breakdown.normalizedKey
                    val isDimmed = selectedCategoryKey != null && !isSelected
                    val expandPx = if (isSelected) with(density) { 7.dp.toPx() } * expandFactor else 0f
                    val startR = arcOuterBase + expandPx * 0.5f + with(density) { 2.dp.toPx() }
                    val endR = (badgeEdgeRadius - with(density) { 2.dp.toPx() }).coerceAtLeast(startR)
                    val rad = (placedAngleDeg + rotationDeg) * (PI / 180.0)
                    val cosA = cos(rad).toFloat()
                    val sinA = sin(rad).toFloat()
                    drawLine(
                        color = Color(arc.breakdown.colorHex).copy(alpha = if (isDimmed) 0.15f else 0.55f),
                        start = Offset(canvasCenter.x + cosA * startR, canvasCenter.y + sinA * startR),
                        end = Offset(canvasCenter.x + cosA * endR, canvasCenter.y + sinA * endR),
                        strokeWidth = if (isSelected) with(density) { 2.dp.toPx() } else with(density) { 1.25.dp.toPx() },
                        cap = StrokeCap.Round
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .size(donutDiameterDp + 24.dp)
                    .pointerInput(slices, selectedCategoryKey) {
                        detectTapGestures { tap ->
                            val dx = tap.x - size.width / 2f
                            val dy = tap.y - size.height / 2f
                            val dist = hypot(dx, dy)
                            if (dist < hitInnerPx) {
                                if (selectedCategoryKey != null) {
                                    haptics.tick()
                                    onSelectCategory(null)
                                }
                                return@detectTapGestures
                            }
                            if (dist <= hitOuterPx) {
                                var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() - currentRotation
                                while (deg < -90f) deg += 360f
                                while (deg >= 270f) deg -= 360f
                                val hit = slices.firstOrNull { arc ->
                                    deg >= arc.startAngleDeg && deg < arc.startAngleDeg + arc.sweepAngleDeg
                                }
                                if (hit != null) {
                                    haptics.tick()
                                    val key = hit.breakdown.normalizedKey
                                    onSelectCategory(if (selectedCategoryKey == key) null else key)
                                }
                            }
                        }
                    }
            ) {
                val inset = with(density) { 12.dp.toPx() } + strokeBasePx / 2f
                val arcSize = size.width - inset * 2f
                slices.forEach { arc ->
                    val isSelected = selectedCategoryKey == arc.breakdown.normalizedKey
                    val isDimmed = selectedCategoryKey != null && !isSelected
                    val expandPx = if (isSelected) with(density) { 7.dp.toPx() } * expandFactor else 0f
                    val drawStroke = strokeBasePx + expandPx
                    val gapDeg = if (slices.size > 1) 2.2f else 0f
                    val sweep = ((arc.sweepAngleDeg * animProgress) - gapDeg).coerceAtLeast(1.2f)
                    val topLeftOffset = inset - expandPx / 2f
                    val drawSize = arcSize + expandPx

                    drawArc(
                        color = Color(arc.breakdown.colorHex).copy(alpha = if (isDimmed) 0.28f else 1f),
                        startAngle = arc.startAngleDeg + rotationDeg,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(topLeftOffset, topLeftOffset),
                        size = Size(drawSize, drawSize),
                        style = Stroke(width = drawStroke, cap = StrokeCap.Butt)
                    )
                }
            }

            // Perimeter CategoryIconBadge callouts (rotate cleanly with donut)
            calloutItems.forEach { (arc, placedAngleDeg) ->
                val rad = (placedAngleDeg + rotationDeg) * (PI / 180.0)
                val bx = (centerX + cos(rad) * orbitRadiusPx - badgeHalfPx).roundToInt()
                val by = (centerY + sin(rad) * orbitRadiusPx - badgeHalfPx).roundToInt()
                val isSelected = selectedCategoryKey == arc.breakdown.normalizedKey
                val isDimmed = selectedCategoryKey != null && !isSelected
                val tint = Color(arc.breakdown.colorHex)

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset { IntOffset(bx, by) }
                        .alpha(if (isDimmed) 0.32f else 1f)
                        .clip(CircleShape)
                        .then(
                            if (isSelected) Modifier.border(2.dp, tint, CircleShape) else Modifier
                        )
                        .clickable {
                            haptics.tick()
                            val key = arc.breakdown.normalizedKey
                            onSelectCategory(if (selectedCategoryKey == key) null else key)
                        }
                ) {
                    CategoryIconBadge(
                        iconKey = arc.breakdown.iconKey,
                        tint = tint,
                        size = badgeSizeDp,
                        iconSize = 18.dp
                    )
                }
            }

            // Center Readout
            Column(
                modifier = Modifier
                    .width(donutDiameterDp - ringStrokeBaseDp * 2f - 8.dp)
                    .clickable {
                        if (selectedCategoryKey != null) {
                            haptics.tick()
                            onSelectCategory(null)
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = selectedBreakdown?.name ?: if (isIncoming) "Total Incoming" else "Total Outgoing",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = CurrencyFormatter.formatCompactAmount(
                        selectedBreakdown?.totalAmount ?: effectiveTotal,
                        currCfg
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                if (selectedBreakdown != null) {
                    val pctText = if (selectedBreakdown.percentage > 0.0 && selectedBreakdown.percentage < 1.0) {
                        "< 1%"
                    } else {
                        String.format(java.util.Locale.ENGLISH, "%.1f%%", selectedBreakdown.percentage)
                    }
                    Text(
                        text = pctText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(selectedBreakdown.colorHex)
                    )
                } else {
                    Text(
                        text = "${active.size} ${if (active.size == 1) "category" else "categories"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Free interactive historical trend chart for the History tab.
 * Supports grouped Income vs. Expense pill bars and Net Total Bezier line/area modes.
 */
@Composable
fun HistoricalSummaryTrendChart(
    periodsReverseChron: List<HistoricalPeriodSummary>,
    mode: SummaryHistoryChartMode,
    currCfg: CurrencyFormatConfig,
    cycleUnit: SummaryCycleUnit = SummaryCycleUnit.MONTH,
    modifier: Modifier = Modifier
) {
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    val chronological = remember(periodsReverseChron) { periodsReverseChron.reversed() }
    var selectedIdx by remember(chronological.size, mode) { mutableStateOf<Int?>(null) }

    Surface(
        shape = RoundedCornerShape(ExpressiveRadii.Card),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap or scrub periods to compare totals",
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor
                    )
                }
                if (mode == SummaryHistoryChartMode.INCOME_VS_EXPENSE) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LegendDot(color = CoralPrimary, label = "Out")
                        LegendDot(color = SageBright, label = "In")
                    }
                }
            }

            // Interactive tooltip row
            val activePeriod = selectedIdx?.let { chronological.getOrNull(it) }
            if (activePeriod != null) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activePeriod.window.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = activePeriod.window.shortRangeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = labelColor
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = CurrencyFormatter.formatAmountAuto(activePeriod.netTotal, currCfg, showSign = true),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (activePeriod.netTotal >= -0.004) SageBright else CoralPrimary
                            )
                            Text(
                                text = "▼ ${CurrencyFormatter.formatCompactAmount(activePeriod.expenseTotal, currCfg)}  ▲ ${CurrencyFormatter.formatCompactAmount(activePeriod.incomeTotal, currCfg)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = labelColor
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (chronological.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No historical periods available yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = labelColor
                    )
                }
                return@Column
            }

            val density = LocalDensity.current
            val leftPadPx = with(density) { 54.dp.toPx() }
            val rightPadPx = with(density) { 10.dp.toPx() }
            val topPadPx = with(density) { 10.dp.toPx() }
            val bottomPadPx = with(density) { 26.dp.toPx() }
            val textSizePx = with(density) { 10.dp.toPx() }

            var revealStarted by remember(chronological.size, mode) {
                mutableStateOf(settings.animationLevel == AnimationLevel.NONE)
            }
            LaunchedEffect(chronological.size, mode) { revealStarted = true }
            val reveal = if (settings.animationLevel == AnimationLevel.NONE) {
                1f
            } else {
                val anim by animateFloatAsState(
                    targetValue = if (revealStarted) 1f else 0.1f,
                    animationSpec = settings.floatSpringSpec(),
                    label = "history_chart_reveal"
                )
                anim
            }

            fun resolveSlot(touchX: Float, widthPx: Float): Int {
                val chartW = (widthPx - leftPadPx - rightPadPx).coerceAtLeast(1f)
                val frac = ((touchX - leftPadPx) / chartW).coerceIn(0f, 0.999f)
                return (frac * chronological.size).toInt().coerceIn(0, chronological.lastIndex)
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .pointerInput(chronological, mode) {
                        detectTapGestures { tap ->
                            val idx = resolveSlot(tap.x, size.width.toFloat())
                            val next = if (selectedIdx == idx) null else idx
                            if (next != selectedIdx) haptics.tick()
                            selectedIdx = next
                        }
                    }
                    .pointerInput(chronological, mode) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                val idx = resolveSlot(offset.x, size.width.toFloat())
                                if (idx != selectedIdx) haptics.tick()
                                selectedIdx = idx
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val idx = resolveSlot(change.position.x, size.width.toFloat())
                                if (idx != selectedIdx) {
                                    haptics.tick()
                                    selectedIdx = idx
                                }
                            }
                        )
                    }
            ) {
                val chartW = (size.width - leftPadPx - rightPadPx).coerceAtLeast(1f)
                val chartH = (size.height - topPadPx - bottomPadPx).coerceAtLeast(1f)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                val yPaint = Paint().apply {
                    isAntiAlias = true
                    color = labelColor.toArgb()
                    textSize = textSizePx
                    textAlign = Paint.Align.RIGHT
                }
                val xPaint = Paint().apply {
                    isAntiAlias = true
                    color = labelColor.toArgb()
                    textSize = textSizePx
                    textAlign = Paint.Align.CENTER
                }

                val slotW = chartW / chronological.size.coerceAtLeast(1)

                val formatPeriodAxisLabel: (HistoricalPeriodSummary) -> String = { period ->
                    when {
                        period.window.isCurrent -> "Now"
                        cycleUnit == SummaryCycleUnit.YEAR -> period.window.startDate.year.toString()
                        cycleUnit == SummaryCycleUnit.MONTH -> period.window.startDate.month.name.take(3)
                            .lowercase().replaceFirstChar { it.uppercase() }
                        else -> {
                            val mon = period.window.startDate.month.name.take(3)
                                .lowercase().replaceFirstChar { it.uppercase() }
                            "$mon ${period.window.startDate.dayOfMonth}"
                        }
                    }
                }

                if (mode == SummaryHistoryChartMode.INCOME_VS_EXPENSE) {
                    val maxVal = max(
                        chronological.maxOf { max(it.expenseTotal, it.incomeTotal) },
                        100.0
                    ) * 1.12

                    for (i in 0..3) {
                        val frac = i / 3f
                        val y = topPadPx + chartH * (1f - frac)
                        drawLine(
                            color = gridColor.copy(alpha = 0.6f),
                            start = Offset(leftPadPx, y),
                            end = Offset(size.width - rightPadPx, y),
                            strokeWidth = 1.8f,
                            pathEffect = dashEffect
                        )
                        drawContext.canvas.nativeCanvas.drawText(
                            CurrencyFormatter.formatCompactAmount(maxVal * frac, currCfg),
                            leftPadPx - 8f,
                            y + textSizePx * 0.35f,
                            yPaint
                        )
                    }

                    val maxBarsWidth = (slotW * 0.30f).coerceAtMost(with(density) { 16.dp.toPx() })
                    val pairGap = with(density) { 3.dp.toPx() }
                    val labelStep = max(1, (chronological.size / 5))

                    chronological.forEachIndexed { idx, period ->
                        val cx = leftPadPx + slotW * idx + slotW / 2f
                        val isDimmed = selectedIdx != null && selectedIdx != idx
                        if (selectedIdx == idx) {
                            drawRoundRect(
                                color = gridColor.copy(alpha = 0.25f),
                                topLeft = Offset(cx - slotW * 0.44f, topPadPx),
                                size = Size(slotW * 0.88f, chartH),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                        }
                        val outH = ((period.expenseTotal / maxVal).toFloat() * chartH * reveal).coerceAtLeast(
                            if (period.expenseTotal > 0.0) 4f else 0f
                        )
                        val inH = ((period.incomeTotal / maxVal).toFloat() * chartH * reveal).coerceAtLeast(
                            if (period.incomeTotal > 0.0) 4f else 0f
                        )
                        if (outH > 0f) {
                            drawRoundRect(
                                color = CoralPrimary.copy(alpha = if (isDimmed) 0.32f else 0.95f),
                                topLeft = Offset(cx - pairGap / 2f - maxBarsWidth, topPadPx + chartH - outH),
                                size = Size(maxBarsWidth, outH),
                                cornerRadius = CornerRadius(maxBarsWidth / 2f, maxBarsWidth / 2f)
                            )
                        }
                        if (inH > 0f) {
                            drawRoundRect(
                                color = SageBright.copy(alpha = if (isDimmed) 0.32f else 0.95f),
                                topLeft = Offset(cx + pairGap / 2f, topPadPx + chartH - inH),
                                size = Size(maxBarsWidth, inH),
                                cornerRadius = CornerRadius(maxBarsWidth / 2f, maxBarsWidth / 2f)
                            )
                        }

                        if (idx % labelStep == 0 || idx == chronological.lastIndex) {
                            drawContext.canvas.nativeCanvas.drawText(
                                formatPeriodAxisLabel(period),
                                cx,
                                size.height - 4f,
                                xPaint
                            )
                        }
                    }
                } else {
                    val rawMin = chronological.minOf { it.netTotal }.coerceAtMost(0.0)
                    val rawMax = chronological.maxOf { it.netTotal }.coerceAtLeast(0.0)
                    val spanRaw = max(rawMax - rawMin, 100.0)
                    val paddedMin = rawMin - spanRaw * 0.14
                    val paddedMax = rawMax + spanRaw * 0.14
                    val span = max(paddedMax - paddedMin, 1.0)

                    for (i in 0..3) {
                        val frac = i / 3f
                        val y = topPadPx + chartH * (1f - frac)
                        drawLine(
                            color = gridColor.copy(alpha = 0.6f),
                            start = Offset(leftPadPx, y),
                            end = Offset(size.width - rightPadPx, y),
                            strokeWidth = 1.8f,
                            pathEffect = dashEffect
                        )
                        drawContext.canvas.nativeCanvas.drawText(
                            CurrencyFormatter.formatCompactAmount(paddedMin + span * frac, currCfg),
                            leftPadPx - 8f,
                            y + textSizePx * 0.35f,
                            yPaint
                        )
                    }

                    // Zero baseline
                    val zeroY = topPadPx + chartH * (1f - ((0.0 - paddedMin) / span).toFloat().coerceIn(0f, 1f))
                    drawLine(
                        color = labelColor.copy(alpha = 0.5f),
                        start = Offset(leftPadPx, zeroY),
                        end = Offset(size.width - rightPadPx, zeroY),
                        strokeWidth = 2.5f
                    )

                    val coords = chronological.mapIndexed { idx, period ->
                        val x = leftPadPx + slotW * idx + slotW / 2f
                        val norm = ((period.netTotal - paddedMin) / span).toFloat().coerceIn(0f, 1f)
                        val y = topPadPx + chartH * (1f - norm)
                        Offset(x, y)
                    }

                    val overallColor = if (chronological.last().netTotal >= -0.004) SageBright else CoralPrimary
                    if (coords.size >= 2) {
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
                            lineTo(coords.last().x, zeroY)
                            lineTo(coords.first().x, zeroY)
                            close()
                        }
                        clipRect(right = leftPadPx + chartW * reveal + 16f) {
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(overallColor.copy(alpha = 0.25f), overallColor.copy(alpha = 0.02f)),
                                    startY = topPadPx,
                                    endY = topPadPx + chartH
                                )
                            )
                            drawPath(
                                path = linePath,
                                color = overallColor,
                                style = Stroke(width = 5f, cap = StrokeCap.Round)
                            )
                        }
                    }

                    val labelStep = max(1, chronological.size / 5)
                    chronological.forEachIndexed { idx, period ->
                        val pt = coords[idx]
                        val dotColor = if (period.netTotal >= -0.004) SageBright else CoralPrimary
                        val isSel = selectedIdx == idx
                        if (isSel) {
                            drawCircle(color = dotColor.copy(alpha = 0.28f), radius = 16f, center = pt)
                        }
                        drawCircle(color = dotColor, radius = if (isSel) 8.5f else 6f, center = pt)
                        if (idx % labelStep == 0 || idx == chronological.lastIndex) {
                            drawContext.canvas.nativeCanvas.drawText(
                                formatPeriodAxisLabel(period),
                                pt.x,
                                size.height - 4f,
                                xPaint
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
    }
}
