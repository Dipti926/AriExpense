package com.ariexpense.app.ui.components

import android.app.DatePickerDialog as PlatformDatePickerDialog
import android.app.TimePickerDialog as PlatformTimePickerDialog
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.settings.DateTimePickerStyle
import com.ariexpense.app.data.settings.FirstWeekday
import com.ariexpense.app.data.settings.KeypadLayout
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.util.DateUtils
import com.ariexpense.app.util.MathExpressionEvaluator
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Calendar
import java.util.Locale

@Composable
fun ExpressiveAmountKeypad(
    layout: KeypadLayout,
    mathOperatorsEnabled: Boolean,
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEvaluate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalAriHaptics.current
    val rows = remember(layout) {
        if (layout == KeypadLayout.CALCULATOR_789) {
            listOf(
                listOf("7", "8", "9"),
                listOf("4", "5", "6"),
                listOf("1", "2", "3"),
                listOf(".", "0", "⌫")
            )
        } else {
            listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf(".", "0", "⌫")
            )
        }
    }
    val ops = listOf("+", "-", "×", "÷")

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (mathOperatorsEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ops.forEach { op ->
                        KeypadKey(
                            label = op,
                            isAccent = true,
                            onClick = {
                                haptics.keypadPress()
                                onKey(op)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    KeypadKey(
                        label = "=",
                        isPrimary = true,
                        onClick = {
                            haptics.tick()
                            onEvaluate()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { key ->
                        if (key == "⌫") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptics.keypadPress()
                                        onBackspace()
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "Backspace",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        } else {
                            KeypadKey(
                                label = key,
                                onClick = {
                                    haptics.keypadPress()
                                    onKey(key)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            if (mathOperatorsEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = {
                        haptics.tap()
                        onClear()
                    }) {
                        Text("Clear amount")
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadKey(
    label: String,
    isAccent: Boolean = false,
    isPrimary: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = when {
        isPrimary -> MaterialTheme.colorScheme.primary
        isAccent -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val fg = when {
        isPrimary -> MaterialTheme.colorScheme.onPrimary
        isAccent -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

fun formatEvaluatedAmount(raw: String): String {
    val value = MathExpressionEvaluator.evaluate(raw) ?: return raw
    return if (value % 1.0 == 0.0) value.toLong().toString()
    else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AriDatePickerHost(
    currentMillis: Long,
    onDismiss: () -> Unit,
    onPicked: (Long) -> Unit
) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current
    val zone = ZoneId.systemDefault()
    val currentDate = remember(currentMillis) {
        Instant.ofEpochMilli(currentMillis).atZone(zone).toLocalDate()
    }
    val currentTime = remember(currentMillis) {
        Instant.ofEpochMilli(currentMillis).atZone(zone).toLocalTime()
    }

    when (settings.dateTimePickerStyle) {
        DateTimePickerStyle.EXPRESSIVE_CALENDAR -> {
            val initialUtcMillis = remember(currentDate) {
                currentDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
            }
            val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
            DatePickerDialog(
                onDismissRequest = onDismiss,
                confirmButton = {
                    TextButton(onClick = {
                        val selectedMs = pickerState.selectedDateMillis ?: initialUtcMillis
                        val pickedDate = Instant.ofEpochMilli(selectedMs).atZone(ZoneId.of("UTC")).toLocalDate()
                        onPicked(pickedDate.atTime(currentTime).atZone(zone).toInstant().toEpochMilli())
                    }) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                }
            ) {
                DatePicker(state = pickerState)
            }
        }
        DateTimePickerStyle.COMPACT_WHEEL -> {
            var day by remember { mutableIntStateOf(currentDate.dayOfMonth) }
            var month by remember { mutableIntStateOf(currentDate.monthValue) }
            var year by remember { mutableIntStateOf(currentDate.year) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Select Date") },
                text = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        WheelCounter("Day", day, 1..31) { day = it }
                        WheelCounter("Month", month, 1..12) { month = it }
                        WheelCounter("Year", year, 2000..2040) { year = it }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val maxDay = LocalDate.of(year, month, 1).lengthOfMonth()
                        val safeDate = LocalDate.of(year, month, day.coerceAtMost(maxDay))
                        onPicked(safeDate.atTime(currentTime).atZone(zone).toInstant().toEpochMilli())
                    }) { Text("Apply") }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                }
            )
        }
        DateTimePickerStyle.SYSTEM_DEFAULT -> {
            androidx.compose.runtime.LaunchedEffect(Unit) {
                val cal = Calendar.getInstance().apply { timeInMillis = currentMillis }
                val firstDow = when (DateUtils.firstDayOfWeek(settings.firstWeekday)) {
                    DayOfWeek.MONDAY -> Calendar.MONDAY
                    DayOfWeek.SUNDAY -> Calendar.SUNDAY
                    DayOfWeek.SATURDAY -> Calendar.SATURDAY
                    else -> cal.firstDayOfWeek
                }
                val dialog = PlatformDatePickerDialog(
                    context,
                    { _, y, m, d ->
                        val pickedDate = LocalDate.of(y, m + 1, d)
                        onPicked(pickedDate.atTime(currentTime).atZone(zone).toInstant().toEpochMilli())
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                )
                dialog.datePicker.firstDayOfWeek = firstDow
                dialog.setOnCancelListener { onDismiss() }
                dialog.show()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AriTimePickerHost(
    currentMillis: Long,
    onDismiss: () -> Unit,
    onPicked: (Long) -> Unit
) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current
    val is24Hour = DateUtils.is24HourEffective(DateUtils.activeDateTimeConfig)
    val zone = ZoneId.systemDefault()
    val currentDate = remember(currentMillis) {
        Instant.ofEpochMilli(currentMillis).atZone(zone).toLocalDate()
    }
    val currentTime = remember(currentMillis) {
        Instant.ofEpochMilli(currentMillis).atZone(zone).toLocalTime()
    }

    when (settings.dateTimePickerStyle) {
        DateTimePickerStyle.EXPRESSIVE_CALENDAR -> {
            val state = rememberTimePickerState(
                initialHour = currentTime.hour,
                initialMinute = currentTime.minute,
                is24Hour = is24Hour
            )
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Select Time") },
                text = {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        TimePicker(state = state)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val t = LocalTime.of(state.hour, state.minute)
                        onPicked(currentDate.atTime(t).atZone(zone).toInstant().toEpochMilli())
                    }) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                }
            )
        }
        DateTimePickerStyle.COMPACT_WHEEL -> {
            var hour by remember { mutableIntStateOf(currentTime.hour) }
            var minute by remember { mutableIntStateOf(currentTime.minute) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Select Time") },
                text = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        WheelCounter("Hour", hour, 0..23) { hour = it }
                        WheelCounter("Minute", minute, 0..59) { minute = it }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val t = LocalTime.of(hour, minute)
                        onPicked(currentDate.atTime(t).atZone(zone).toInstant().toEpochMilli())
                    }) { Text("Apply") }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                }
            )
        }
        DateTimePickerStyle.SYSTEM_DEFAULT -> {
            androidx.compose.runtime.LaunchedEffect(Unit) {
                val dialog = PlatformTimePickerDialog(
                    context,
                    { _, h, m ->
                        val t = LocalTime.of(h, m)
                        onPicked(currentDate.atTime(t).atZone(zone).toInstant().toEpochMilli())
                    },
                    currentTime.hour,
                    currentTime.minute,
                    is24Hour
                )
                dialog.setOnCancelListener { onDismiss() }
                dialog.show()
            }
        }
    }
}

@Composable
private fun WheelCounter(
    label: String,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit
) {
    val haptics = LocalAriHaptics.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        IconButton(onClick = {
            haptics.tick()
            onChange(if (value + 1 > range.last) range.first else value + 1)
        }) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Increase $label")
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = value.toString().padStart(2, '0'),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        IconButton(onClick = {
            haptics.tick()
            onChange(if (value - 1 < range.first) range.last else value - 1)
        }) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Decrease $label")
        }
    }
}
