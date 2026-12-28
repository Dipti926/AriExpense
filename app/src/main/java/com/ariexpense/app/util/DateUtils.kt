package com.ariexpense.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateUtils {
    private val zone: ZoneId = ZoneId.systemDefault()
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)
    private val shortMonthYearFormatter = DateTimeFormatter.ofPattern("MMM ''yy", Locale.ENGLISH)
    private val dayMonthFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
    private val dateHeaderFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)
    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    private val syncTimeFormatter = DateTimeFormatter.ofPattern("d MMM, h:mm a", Locale.ENGLISH)

    fun greetingForNow(): String {
        return when (LocalTime.now().hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..20 -> "Good evening"
            else -> "Good night"
        }
    }

    fun currentMonthKey(): String = YearMonth.now().toString() // e.g., "2026-12"

    fun monthKeyOf(epochMillis: Long): String {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
        return YearMonth.from(date).toString()
    }

    fun formatMonthLabel(monthKey: String, uppercase: Boolean = false): String {
        val ym = parseYearMonth(monthKey)
        val formatted = ym.format(monthYearFormatter)
        return if (uppercase) formatted.uppercase(Locale.ENGLISH) else formatted
    }

    fun formatShortMonthLabel(monthKey: String): String {
        return parseYearMonth(monthKey).format(shortMonthYearFormatter)
    }

    fun shiftMonthKey(monthKey: String, deltaMonths: Long): String {
        return parseYearMonth(monthKey).plusMonths(deltaMonths).toString()
    }

    fun parseYearMonth(monthKey: String): YearMonth {
        return runCatching { YearMonth.parse(monthKey) }.getOrDefault(YearMonth.now())
    }

    fun billingCycleBounds(monthKey: String = currentMonthKey()): Triple<String, String, Int> {
        val ym = parseYearMonth(monthKey)
        val start = ym.atDay(1).format(dayMonthFormatter)
        val end = ym.atEndOfMonth().format(dayMonthFormatter)
        val today = LocalDate.now()
        val daysLeft = when {
            ym == YearMonth.from(today) -> (ym.lengthOfMonth() - today.dayOfMonth).coerceAtLeast(0)
            ym.isAfter(YearMonth.from(today)) -> ym.lengthOfMonth()
            else -> 0
        }
        return Triple(start, end, daysLeft)
    }

    fun billingCycleProgress(monthKey: String = currentMonthKey()): Float {
        val ym = parseYearMonth(monthKey)
        val today = LocalDate.now()
        return when {
            ym == YearMonth.from(today) -> today.dayOfMonth.toFloat() / ym.lengthOfMonth().toFloat()
            ym.isBefore(YearMonth.from(today)) -> 1f
            else -> 0f
        }.coerceIn(0f, 1f)
    }

    fun relativeDateHeader(epochMillis: Long): String {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
        val today = LocalDate.now()
        return when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> date.format(dateHeaderFormatter)
        }
    }

    fun formatTime(epochMillis: Long): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalTime().format(timeFormatter)
    }

    fun formatDayMonth(epochMillis: Long): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate().format(dayMonthFormatter)
    }

    fun formatSyncTimestamp(epochMillis: Long?): String {
        if (epochMillis == null || epochMillis <= 0L) return "Never synced"
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), zone)
        return dt.format(syncTimeFormatter)
    }

    fun daysAgoMillis(daysAgo: Int, hour: Int = 12, minute: Int = 0): Long {
        val date = LocalDate.now().minusDays(daysAgo.toLong())
        return date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
    }

    fun startOfMonthMillis(monthKey: String, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        val ym = parseYearMonth(monthKey)
        return ym.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    /** Exclusive upper bound: start of the first day of the next month. */
    fun endOfMonthMillisExclusive(monthKey: String, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        val ym = parseYearMonth(monthKey)
        return ym.plusMonths(1).atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    fun isInMonth(
        epochMillis: Long,
        monthKey: String,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        val start = startOfMonthMillis(monthKey, zoneId)
        val endExclusive = endOfMonthMillisExclusive(monthKey, zoneId)
        return epochMillis in start until endExclusive
    }

    fun endOfMonthMillis(monthKey: String, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        return endOfMonthMillisExclusive(monthKey, zoneId) - 1L
    }

    fun toLocalDate(epochMillis: Long): LocalDate {
        return Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    }
}
