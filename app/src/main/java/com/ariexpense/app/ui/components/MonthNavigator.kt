package com.ariexpense.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.ui.theme.transitionDurationMs
import com.ariexpense.app.util.DateUtils
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** Swipe left for the next month, right for the previous one. */
@Composable
fun Modifier.monthSwipe(onShiftMonth: (Long) -> Unit): Modifier {
    val currentOnShift by rememberUpdatedState(onShiftMonth)
    return pointerInput(Unit) {
        val threshold = 48.dp.toPx()
        var dragged = 0f
        detectHorizontalDragGestures(
            onDragStart = { dragged = 0f },
            onDragEnd = {
                if (dragged <= -threshold) currentOnShift(1L)
                if (dragged >= threshold) currentOnShift(-1L)
            }
        ) { change, amount ->
            change.consume()
            dragged += amount
        }
    }
}

/**
 * Previous / next arrows around a tappable month label. [periodLabel] replaces the month name while a
 * custom period such as "All time" is showing.
 */
@Composable
fun MonthNavigatorBar(
    monthKey: String,
    periodLabel: String?,
    onShiftMonth: (Long) -> Unit,
    onOpenPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalAriHaptics.current
    val durationMs = LocalAppSettings.current.transitionDurationMs()
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = {
            haptics.tick()
            onShiftMonth(-1L)
        }) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Previous month",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                .clickable(onClickLabel = "Choose month") {
                    haptics.tap()
                    onOpenPicker()
                }
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedContent(
                targetState = monthKey to periodLabel,
                transitionSpec = {
                    // Month keys are ISO "yyyy-MM", so they compare chronologically.
                    val direction = if (targetState.first >= initialState.first) 1 else -1
                    (slideInHorizontally(tween(durationMs)) { direction * it / 2 } + fadeIn(tween(durationMs)))
                        .togetherWith(
                            slideOutHorizontally(tween(durationMs)) { -direction * it / 2 } + fadeOut(tween(durationMs))
                        )
                        .using(SizeTransform(clip = false))
                },
                modifier = Modifier.weight(1f, fill = false),
                label = "month_label"
            ) { (key, period) ->
                Text(
                    text = period ?: DateUtils.formatMonthLabel(key),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.Rounded.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = {
            haptics.tick()
            onShiftMonth(1L)
        }) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Next month",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/** Year-by-year month grid. Months that contain entries are marked with a dot. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthPickerSheet(
    selectedMonthKey: String?,
    currentMonthKey: String,
    monthsWithEntries: Set<String>,
    onSelectMonth: (String) -> Unit,
    onShowAllTime: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalAriHaptics.current
    val cs = MaterialTheme.colorScheme
    var year by remember {
        mutableIntStateOf(DateUtils.parseYearMonth(selectedMonthKey ?: currentMonthKey).year)
    }
    fun shiftYear(delta: Int) {
        haptics.tick()
        year += delta
    }

    GlassBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { shiftYear(-1) }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous year")
                }
                Text(
                    text = year.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { shiftYear(1) }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next year")
                }
            }

            Month.entries.chunked(3).forEach { rowMonths ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowMonths.forEach { month ->
                        val key = YearMonth.of(year, month).toString()
                        val selected = key == selectedMonthKey
                        val contentColor = when {
                            selected -> cs.onPrimary
                            key == currentMonthKey -> cs.primary
                            else -> cs.onSurface
                        }
                        GlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) cs.primary else cs.surfaceContainerHigh,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    haptics.tick()
                                    onSelectMonth(key)
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = contentColor
                                )
                                Spacer(Modifier.height(5.dp))
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (key in monthsWithEntries) contentColor else Color.Transparent
                                        )
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.tap()
                        onShowAllTime()
                    },
                    shape = RoundedCornerShape(ExpressiveRadii.Button),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("All time", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        haptics.tap()
                        onSelectMonth(currentMonthKey)
                    },
                    shape = RoundedCornerShape(ExpressiveRadii.Button),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("This month", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
