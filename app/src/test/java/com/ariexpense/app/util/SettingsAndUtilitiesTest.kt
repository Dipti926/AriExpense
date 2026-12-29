package com.ariexpense.app.util

import com.ariexpense.app.data.local.AccountEntity
import com.ariexpense.app.data.local.BudgetEntity
import com.ariexpense.app.data.local.CategoryEntity
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.RecurrenceFrequency
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.data.settings.ClockFormat
import com.ariexpense.app.data.settings.DateFormatStyle
import com.ariexpense.app.data.settings.FirstWeekday
import com.ariexpense.app.data.settings.NumberFormatStyle
import com.ariexpense.app.data.sync.ExternalDataExporters
import com.ariexpense.app.data.sync.ExternalDataParsers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class SettingsAndUtilitiesTest {

    private val ist: ZoneId = ZoneId.of("Asia/Kolkata")

    @Test
    fun currencyFormatter_supportsAllNumberFormatStylesAndCurrencies() {
        assertEquals(
            "₹1,23,456.78",
            CurrencyFormatter.formatAmount(123456.78, CurrencyFormatConfig("INR", NumberFormatStyle.INDIAN_GROUPED))
        )
        assertEquals(
            "₹1,23,457",
            CurrencyFormatter.formatAmount(123456.78, CurrencyFormatConfig("INR", NumberFormatStyle.NO_DECIMALS))
        )
        assertEquals(
            "₹123.456,78",
            CurrencyFormatter.formatAmount(123456.78, CurrencyFormatConfig("INR", NumberFormatStyle.EUROPEAN))
        )
        assertEquals(
            "₹123456.78",
            CurrencyFormatter.formatAmount(123456.78, CurrencyFormatConfig("INR", NumberFormatStyle.PLAIN))
        )
        assertEquals(
            "$1,234.56",
            CurrencyFormatter.formatAmount(1234.56, CurrencyFormatConfig("USD", NumberFormatStyle.INDIAN_GROUPED))
        )
        assertEquals(
            "€1.234,56",
            CurrencyFormatter.formatAmount(1234.56, CurrencyFormatConfig("EUR", NumberFormatStyle.EUROPEAN))
        )
        assertEquals(
            "¥1,235",
            CurrencyFormatter.formatAmount(1234.6, CurrencyFormatConfig("JPY", NumberFormatStyle.NO_DECIMALS))
        )
        assertEquals(
            "$2.5M",
            CurrencyFormatter.formatCompactAmount(2_500_000.0, CurrencyFormatConfig("USD", NumberFormatStyle.INDIAN_GROUPED))
        )
    }

    @Test
    fun dateUtils_formatsAllDateStylesClockFormatsAndFirstWeekday() {
        val today = LocalDate.of(2026, 12, 29)
        val ms = LocalDateTime.of(2026, 12, 29, 14, 30).atZone(ist).toInstant().toEpochMilli()

        assertEquals(
            "Today, December 29",
            DateUtils.formatDateHeader(ms, DateTimeConfig(DateFormatStyle.RELATIVE_LONG), today, ist)
        )
        assertEquals(
            "29 Dec 2026",
            DateUtils.formatDateHeader(ms, DateTimeConfig(DateFormatStyle.DAY_MONTH_YEAR), today, ist)
        )
        assertEquals(
            "29/12/2026",
            DateUtils.formatDateHeader(ms, DateTimeConfig(DateFormatStyle.SLASH_DMY), today, ist)
        )
        assertEquals(
            "2026-12-29",
            DateUtils.formatDateHeader(ms, DateTimeConfig(DateFormatStyle.ISO_YMD), today, ist)
        )

        assertEquals("2:30 PM", DateUtils.formatTime(ms, DateTimeConfig(clockFormat = ClockFormat.HOUR_12), ist))
        assertEquals("14:30", DateUtils.formatTime(ms, DateTimeConfig(clockFormat = ClockFormat.HOUR_24), ist))

        assertEquals(DayOfWeek.MONDAY, DateUtils.firstDayOfWeek(FirstWeekday.MONDAY))
        assertEquals(DayOfWeek.SUNDAY, DateUtils.firstDayOfWeek(FirstWeekday.SUNDAY))
        assertEquals(DayOfWeek.SATURDAY, DateUtils.firstDayOfWeek(FirstWeekday.SATURDAY))

        val weekStartMonMs = DateUtils.startOfCurrentWeekMillis(FirstWeekday.MONDAY, today, ist)
        assertEquals(LocalDate.of(2026, 12, 28), DateUtils.toLocalDate(weekStartMonMs, ist))
    }

    @Test
    fun mathExpressionEvaluator_handlesPrecedenceUnicodeAndErrors() {
        assertEquals(490.0, MathExpressionEvaluator.evaluate("250+120*2")!!, 0.001)
        assertEquals(125.0, MathExpressionEvaluator.evaluate("100+50÷2")!!, 0.001)
        assertEquals(50.0, MathExpressionEvaluator.evaluate("(100+50)/3")!!, 0.001)
        assertEquals(18.75, MathExpressionEvaluator.evaluate("7.5×2.5")!!, 0.001)
        assertNull(MathExpressionEvaluator.evaluate("100/0"))
        assertNull(MathExpressionEvaluator.evaluate("abc+5"))
        assertTrue(MathExpressionEvaluator.containsOperator("120+40"))
    }

    @Test
    fun exporters_googleSheetUrlConversionCsvTemplateAndSqlRoundTrip() {
        val urlWithGid = "https://docs.google.com/spreadsheets/d/1AbCdEf_12345/edit#gid=98765"
        assertEquals(
            "https://docs.google.com/spreadsheets/d/1AbCdEf_12345/export?format=csv&gid=98765",
            ExternalDataExporters.convertGoogleSheetUrlToCsvExportUrl(urlWithGid)
        )
        val urlNoGid = "https://docs.google.com/spreadsheets/d/1XyZ999/view"
        assertEquals(
            "https://docs.google.com/spreadsheets/d/1XyZ999/export?format=csv",
            ExternalDataExporters.convertGoogleSheetUrlToCsvExportUrl(urlNoGid)
        )
        assertNull(ExternalDataExporters.convertGoogleSheetUrlToCsvExportUrl("https://example.com/file.csv"))

        val templateCsv = ExternalDataExporters.csvTemplateContent()
        assertTrue(templateCsv.startsWith("Date,Title,Amount,Type,Category,Account,Notes"))
        val (tplSnap, tplSummary) = ExternalDataParsers.parseCsvToSnapshot(templateCsv)
        assertEquals(3, tplSummary.transactionsImported)
        assertEquals(3, tplSnap.transactions.size)

        // Cashew SQL round-trip test
        val accounts = listOf(AccountEntity("a1", "HDFC Bank", "HDFC", "SAVINGS", 10000.0, 9500.0, 0xFF8EC18B))
        val categories = listOf(CategoryEntity("c1", "Food & Dining", "restaurant", 0xFFF6D096))
        val txTime = LocalDateTime.of(2026, 12, 10, 12, 0).atZone(ist).toInstant().toEpochMilli()
        val txs = listOf(
            TransactionEntity("t1", "Joe's Cafe", 500.0, TransactionType.EXPENSE.name, "c1", "a1", null, txTime, "Latte 'n muffin")
        )
        val budgets = listOf(BudgetEntity("b1", "2026-12", null, 30000.0))

        val sqlDump = ExternalDataExporters.exportCashewSqlDump(accounts, categories, txs, budgets, ist)
        val (parsed, summary) = ExternalDataParsers.parseSqlDumpToSnapshot(sqlDump)
        assertEquals(1, summary.accountsImported)
        assertEquals(1, summary.categoriesImported)
        assertEquals(1, summary.transactionsImported)
        assertEquals(1, summary.budgetsImported)
        assertEquals("Joe's Cafe", parsed.transactions.first().title)
        assertEquals(500.0, parsed.transactions.first().amount, 0.01)
    }

    @Test
    fun recurrenceFrequency_advancesCorrectly() {
        val base = LocalDateTime.of(2026, 12, 15, 9, 0).atZone(ist).toInstant().toEpochMilli()
        assertNull(RecurrenceFrequency.ONCE.advanceMillis(base, ist))

        val nextDay = RecurrenceFrequency.DAILY.advanceMillis(base, ist)
        assertNotNull(nextDay)
        assertEquals(LocalDate.of(2026, 12, 16), java.time.Instant.ofEpochMilli(nextDay!!).atZone(ist).toLocalDate())

        val nextWeek = RecurrenceFrequency.WEEKLY.advanceMillis(base, ist)
        assertEquals(LocalDate.of(2026, 12, 22), java.time.Instant.ofEpochMilli(nextWeek!!).atZone(ist).toLocalDate())

        val nextMonth = RecurrenceFrequency.MONTHLY.advanceMillis(base, ist)
        assertEquals(LocalDate.of(2027, 1, 15), java.time.Instant.ofEpochMilli(nextMonth!!).atZone(ist).toLocalDate())

        val nextYear = RecurrenceFrequency.YEARLY.advanceMillis(base, ist)
        assertEquals(LocalDate.of(2027, 12, 15), java.time.Instant.ofEpochMilli(nextYear!!).atZone(ist).toLocalDate())
    }
}
