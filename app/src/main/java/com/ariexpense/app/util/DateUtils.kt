package com.ariexpense.app.util

import com.ariexpense.app.data.settings.ClockFormat
import com.ariexpense.app.data.settings.DateFormatStyle
import com.ariexpense.app.data.settings.FirstWeekday
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

data class DateTimeConfig(
    val dateFormatStyle: DateFormatStyle = DateFormatStyle.RELATIVE_LONG,
    val clockFormat: ClockFormat = ClockFormat.SYSTEM,
    val firstWeekday: FirstWeekday = FirstWeekday.DEFAULT,
    val isSystem24Hour: Boolean = false
)

object DateUtils {
    private val zone: ZoneId = ZoneId.systemDefault()
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)
    private val shortMonthYearFormatter = DateTimeFormatter.ofPattern("MMM ''yy", Locale.ENGLISH)
    private val dayMonthFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
    private val syncTimeFormatter = DateTimeFormatter.ofPattern("d MMM, h:mm a", Locale.ENGLISH)

    private val longMonthDayFormatter = DateTimeFormatter.ofPattern("MMMM d", Locale.ENGLISH)
    private val longMonthDayYearFormatter = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH)
    private val dmyShortFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val slashDmyFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH)
    private val isoYmdFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH)
    private val time12Formatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    private val time24Formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

    @Volatile
    var activeDateTimeConfig: DateTimeConfig = DateTimeConfig()

    fun greetingForNow(): String {
        return when (LocalTime.now().hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..20 -> "Good evening"
            else -> "Good night"
        }
    }

    fun currentMonthKey(): String = YearMonth.now().toString()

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

    fun formatDate(
        epochMillis: Long,
        config: DateTimeConfig = activeDateTimeConfig,
        zoneId: ZoneId = zone
    ): String {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        return formatLocalDate(date, config.dateFormatStyle)
    }

    fun formatLocalDate(date: LocalDate, style: DateFormatStyle): String {
        return when (style) {
            DateFormatStyle.RELATIVE_LONG -> date.format(longMonthDayYearFormatter)
            DateFormatStyle.DAY_MONTH_YEAR -> date.format(dmyShortFormatter)
            DateFormatStyle.SLASH_DMY -> date.format(slashDmyFormatter)
            DateFormatStyle.ISO_YMD -> date.format(isoYmdFormatter)
        }
    }

    fun formatDateHeader(
        epochMillis: Long,
        config: DateTimeConfig = activeDateTimeConfig,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = zone
    ): String {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        return when (config.dateFormatStyle) {
            DateFormatStyle.RELATIVE_LONG -> when (date) {
                today -> "Today, ${date.format(longMonthDayFormatter)}"
                today.minusDays(1) -> "Yesterday, ${date.format(longMonthDayFormatter)}"
                else -> date.format(longMonthDayYearFormatter)
            }
            DateFormatStyle.DAY_MONTH_YEAR -> date.format(dmyShortFormatter)
            DateFormatStyle.SLASH_DMY -> date.format(slashDmyFormatter)
            DateFormatStyle.ISO_YMD -> date.format(isoYmdFormatter)
        }
    }

    fun relativeDateHeader(epochMillis: Long): String = formatDateHeader(epochMillis)

    fun is24HourEffective(config: DateTimeConfig = activeDateTimeConfig): Boolean {
        return when (config.clockFormat) {
            ClockFormat.HOUR_24 -> true
            ClockFormat.HOUR_12 -> false
            ClockFormat.SYSTEM -> config.isSystem24Hour
        }
    }

    fun formatTime(
        epochMillis: Long,
        config: DateTimeConfig = activeDateTimeConfig,
        zoneId: ZoneId = zone
    ): String {
        val formatter = if (is24HourEffective(config)) time24Formatter else time12Formatter
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalTime().format(formatter)
    }

    fun formatHourMinute(
        hour: Int,
        minute: Int,
        config: DateTimeConfig = activeDateTimeConfig
    ): String {
        val formatter = if (is24HourEffective(config)) time24Formatter else time12Formatter
        return LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)).format(formatter)
    }

    fun firstDayOfWeek(
        firstWeekday: FirstWeekday = activeDateTimeConfig.firstWeekday,
        locale: Locale = Locale.getDefault()
    ): DayOfWeek {
        return when (firstWeekday) {
            FirstWeekday.MONDAY -> DayOfWeek.MONDAY
            FirstWeekday.SUNDAY -> DayOfWeek.SUNDAY
            FirstWeekday.SATURDAY -> DayOfWeek.SATURDAY
            FirstWeekday.DEFAULT -> WeekFields.of(locale).firstDayOfWeek
        }
    }

    fun startOfCurrentWeekMillis(
        firstWeekday: FirstWeekday = activeDateTimeConfig.firstWeekday,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = zone
    ): Long {
        val dow = firstDayOfWeek(firstWeekday)
        val startDay = today.with(TemporalAdjusters.previousOrSame(dow))
        return startDay.atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    fun formatDayMonth(epochMillis: Long): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate().format(dayMonthFormatter)
    }

    fun formatSyncTimestamp(
        epochMillis: Long?,
        config: DateTimeConfig = activeDateTimeConfig
    ): String {
        if (epochMillis == null || epochMillis <= 0L) return "Never synced"
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), zone)
        return if (is24HourEffective(config)) {
            dt.format(DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.ENGLISH))
        } else {
            dt.format(syncTimeFormatter)
        }
    }

    fun daysAgoMillis(daysAgo: Int, hour: Int = 12, minute: Int = 0): Long {
        val date = LocalDate.now().minusDays(daysAgo.toLong())
        return date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
    }

    fun startOfMonthMillis(monthKey: String, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        val ym = parseYearMonth(monthKey)
        return ym.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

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

    fun toLocalDate(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
    }
}
