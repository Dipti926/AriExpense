package com.ariexpense.app.data.settings

import kotlinx.serialization.Serializable

@Serializable
enum class BiometricLockMode(val label: String) {
    OFF("Off"),
    APP_OPEN("App Open"),
    APP_OPEN_AND_RESUME("App Open & Resume")
}

@Serializable
enum class HomeCardType(val label: String, val subtitle: String) {
    ACCOUNT_SUMMARY("Account Summary", "Quick-access balances & add account"),
    HERO_BUDGET("Hero Budget Card", "Scalloped monthly target & progress"),
    CASH_FLOW_TREND("Cash Flow Trend Chart", "30-day rolling balance chart"),
    RECENT_TRANSACTIONS("Recent Transactions", "Latest entries & quick edit"),
    NET_WORTH_SNAPSHOT("Net Worth Snapshot", "Assets, liabilities & monthly delta")
}

@Serializable
enum class WidgetNetWorthPeriod(val label: String, val months: Int) {
    ONE_MONTH("1M", 1),
    SIX_MONTHS("6M", 6),
    ONE_YEAR("1Y", 12),
    ALL("ALL", 0)
}

@Serializable
enum class WidgetCashFlowPeriod(val label: String) {
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    LAST_30_DAYS("Last 30 Days")
}

@Serializable
enum class WidgetTheme(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light"),
    MATERIAL_YOU("Material You Dynamic"),
    AMOLED("AMOLED Black")
}

@Serializable
enum class AccentColorOption(
    val label: String,
    val description: String,
    val primaryHex: Long,
    val brightHex: Long,
    val containerDarkHex: Long,
    val onPrimaryDarkHex: Long,
    val primaryLightHex: Long,
    val containerLightHex: Long
) {
    SAGE_GREEN(
        label = "Sage Green",
        description = "Obsidian & soft sage mint",
        primaryHex = 0xFF8EC18B,
        brightHex = 0xFFA7D8A4,
        containerDarkHex = 0xFF213421,
        onPrimaryDarkHex = 0xFF0E2610,
        primaryLightHex = 0xFF336A34,
        containerLightHex = 0xFFCDEAC9
    ),
    WARM_AMBER(
        label = "Warm Amber",
        description = "Charcoal & warm sand gold",
        primaryHex = 0xFFF6D096,
        brightHex = 0xFFFFE2B3,
        containerDarkHex = 0xFF382C19,
        onPrimaryDarkHex = 0xFF332200,
        primaryLightHex = 0xFF805612,
        containerLightHex = 0xFFFDE2B5
    ),
    PERIWINKLE_BLUE(
        label = "Periwinkle Blue",
        description = "Calm dusk indigo & sky tint",
        primaryHex = 0xFF9AC5F4,
        brightHex = 0xFFBFDDFB,
        containerDarkHex = 0xFF1D2F45,
        onPrimaryDarkHex = 0xFF0B2542,
        primaryLightHex = 0xFF2D5E96,
        containerLightHex = 0xFFD4E6FA
    ),
    CRIMSON(
        label = "Crimson",
        description = "Bold rose & ruby accents",
        primaryHex = 0xFFF27D8F,
        brightHex = 0xFFFFAEB9,
        containerDarkHex = 0xFF3F1D24,
        onPrimaryDarkHex = 0xFF470B16,
        primaryLightHex = 0xFF9D2D44,
        containerLightHex = 0xFFFBD9DF
    ),
    TEAL(
        label = "Teal",
        description = "Crisp aqua & mineral slate",
        primaryHex = 0xFF7CD4C8,
        brightHex = 0xFFA8ECE2,
        containerDarkHex = 0xFF183632,
        onPrimaryDarkHex = 0xFF042925,
        primaryLightHex = 0xFF1D6E64,
        containerLightHex = 0xFFC6EFE9
    ),
    VIOLET(
        label = "Violet",
        description = "Expressive lavender & plum",
        primaryHex = 0xFFC5A3FF,
        brightHex = 0xFFDEC9FF,
        containerDarkHex = 0xFF2F2344,
        onPrimaryDarkHex = 0xFF2A124D,
        primaryLightHex = 0xFF6340A6,
        containerLightHex = 0xFFE8DCFF
    )
}

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light"),
    PITCH_BLACK_AMOLED("Pitch-Black AMOLED")
}

@Serializable
enum class IconStyle(val label: String) {
    ROUNDED("Rounded"),
    OUTLINED("Outlined"),
    FILLED("Filled"),
    TWO_TONE("Two-Tone")
}

@Serializable
enum class CategoryIconPack(val label: String, val description: String) {
    MATERIAL_EXPRESSIVE("Material Expressive", "Soft tonal circles with bold glyphs"),
    MINIMAL_LINE("Minimal Line", "Crisp bordered outlines with airy spacing"),
    VIBRANT_FILLED("Vibrant Filled", "Saturated solid badges with high contrast")
}

@Serializable
enum class TransactionDensity(val label: String) {
    COMPACT("Compact"),
    COMFORTABLE("Comfortable")
}

@Serializable
enum class NetTotalStyle(val label: String) {
    COLORFUL("Colorful"),
    MONOCHROME("Monochrome"),
    BADGE_PILL("Badge Pill")
}

@Serializable
enum class ProgressBarStyle(val label: String) {
    SIMPLE("Simple"),
    THICK_PILL("Thick Expressive Pill"),
    SEGMENTED("Segmented")
}

@Serializable
enum class AnimationLevel(val label: String) {
    ALL("All"),
    REDUCED("Reduced"),
    NONE("None")
}

@Serializable
enum class InitialInputPrompt(val label: String, val description: String) {
    AMOUNT_KEYPAD("Amount Keypad First", "Expand numeric keypad immediately"),
    CATEGORY_PICKER("Category Picker First", "Highlight category selection first"),
    TITLE_INPUT("Title Input First", "Focus the merchant/title field"),
    NONE("None", "Open sheet without auto-focus")
}

@Serializable
enum class ScheduledPaidDateMode(val label: String) {
    CURRENT_DATE("Current Date"),
    SCHEDULED_DUE_DATE("Scheduled Due Date")
}

@Serializable
enum class ConfirmAmountMode(val label: String) {
    NEVER("Never"),
    ALWAYS("Always"),
    VARIABLE_ONLY("Variable Amounts Only")
}

@Serializable
enum class AppLanguage(val tag: String, val label: String) {
    SYSTEM("", "System"),
    ENGLISH_INDIA("en-IN", "English (India)"),
    BENGALI("bn", "বাংলা (Bengali)"),
    HINDI("hi", "हिन्दी (Hindi)")
}

@Serializable
enum class DateTimePickerStyle(val label: String, val description: String) {
    EXPRESSIVE_CALENDAR("Material 3 Expressive Calendar/Clock", "Modern M3 calendar grid & clock dial"),
    COMPACT_WHEEL("Compact Wheel/Spinner", "Quick vertical scroll selectors"),
    SYSTEM_DEFAULT("System Default", "Native Android date & time dialogs")
}

@Serializable
enum class ClockFormat(val label: String) {
    SYSTEM("System"),
    HOUR_12("12-Hour (AM/PM)"),
    HOUR_24("24-Hour")
}

@Serializable
enum class DateFormatStyle(val label: String) {
    RELATIVE_LONG("Today, December 29"),
    DAY_MONTH_YEAR("29 Dec 2026"),
    SLASH_DMY("29/12/2026"),
    ISO_YMD("2026-12-29")
}

@Serializable
enum class FirstWeekday(val label: String) {
    DEFAULT("Default"),
    MONDAY("Monday"),
    SUNDAY("Sunday"),
    SATURDAY("Saturday")
}

@Serializable
enum class KeypadLayout(val label: String, val description: String) {
    PHONE_123("Standard Phone 1-2-3 Top", "1 2 3 on top row, 7 8 9 below"),
    CALCULATOR_789("Calculator 7-8-9 Top", "7 8 9 on top row, 1 2 3 below")
}

@Serializable
enum class NumberFormatStyle(val label: String) {
    INDIAN_GROUPED("1,234.56"),
    NO_DECIMALS("1,235"),
    EUROPEAN("1.234,56"),
    PLAIN("1234.56")
}

@Serializable
enum class SummaryCycleUnit(val singular: String, val plural: String) {
    DAY("day", "days"),
    WEEK("week", "weeks"),
    MONTH("month", "months"),
    YEAR("year", "years");

    fun formatCycle(count: Int): String = if (count == 1) "1 $singular" else "$count $plural"
}

@Serializable
enum class SummaryHistoryChartMode(val label: String) {
    INCOME_VS_EXPENSE("Income vs. Expense Bars"),
    NET_TOTAL("Net Total Trend")
}

@Serializable
data class CurrencyOption(
    val code: String,
    val symbol: String,
    val name: String
)

object SupportedCurrencies {
    val all: List<CurrencyOption> = listOf(
        CurrencyOption("INR", "₹", "Indian Rupee"),
        CurrencyOption("USD", "$", "US Dollar"),
        CurrencyOption("EUR", "€", "Euro"),
        CurrencyOption("GBP", "£", "British Pound"),
        CurrencyOption("AED", "د.إ", "UAE Dirham"),
        CurrencyOption("SGD", "S$", "Singapore Dollar"),
        CurrencyOption("JPY", "¥", "Japanese Yen"),
        CurrencyOption("AUD", "A$", "Australian Dollar"),
        CurrencyOption("CAD", "C$", "Canadian Dollar"),
        CurrencyOption("CHF", "Fr", "Swiss Franc"),
        CurrencyOption("BDT", "৳", "Bangladeshi Taka"),
        CurrencyOption("NZD", "NZ$", "New Zealand Dollar"),
        CurrencyOption("MYR", "RM", "Malaysian Ringgit"),
        CurrencyOption("THB", "฿", "Thai Baht"),
        CurrencyOption("SAR", "﷼", "Saudi Riyal"),
        CurrencyOption("QAR", "ر.ق", "Qatari Riyal")
    )

    val byCode: Map<String, CurrencyOption> = all.associateBy { it.code }

    fun find(code: String): CurrencyOption = byCode[code.uppercase()] ?: all.first()

    /**
     * Approximate baseline conversion rates relative to 1 unit of base INR
     * (i.e., value = how many units of target currency equal 1 INR).
     */
    val defaultRatesPerInr: Map<String, Double> = mapOf(
        "INR" to 1.0,
        "USD" to 0.0118,
        "EUR" to 0.0109,
        "GBP" to 0.0093,
        "AED" to 0.0433,
        "SGD" to 0.0159,
        "JPY" to 1.82,
        "AUD" to 0.0182,
        "CAD" to 0.0165,
        "CHF" to 0.0104,
        "BDT" to 1.41,
        "NZD" to 0.0199,
        "MYR" to 0.0525,
        "THB" to 0.405,
        "SAR" to 0.0443,
        "QAR" to 0.0430
    )

    fun defaultRatesForBase(baseCode: String): Map<String, Double> {
        val basePerInr = defaultRatesPerInr[baseCode.uppercase()] ?: 1.0
        return defaultRatesPerInr.mapValues { (code, perInr) ->
            if (code == baseCode.uppercase()) 1.0 else perInr / basePerInr
        }
    }

    fun rebaseRates(currentRates: Map<String, Double>, newBaseCode: String): Map<String, Double> {
        val normalizedBase = newBaseCode.uppercase()
        val divisor = currentRates[normalizedBase]?.takeIf { it > 0.0 }
            ?: return defaultRatesForBase(normalizedBase)
        val merged = defaultRatesPerInr.keys.associateWith { code ->
            val oldRate = currentRates[code] ?: defaultRatesForBase(normalizedBase)[code]?.times(divisor) ?: 1.0
            if (code == normalizedBase) 1.0 else oldRate / divisor
        }
        return merged
    }
}

val DefaultHomeCardsOrder: List<String> = listOf(
    HomeCardType.ACCOUNT_SUMMARY.name,
    HomeCardType.HERO_BUDGET.name,
    HomeCardType.CASH_FLOW_TREND.name,
    HomeCardType.RECENT_TRANSACTIONS.name,
    HomeCardType.NET_WORTH_SNAPSHOT.name
)

val DefaultNavTabsOrder: List<String> = listOf(
    "HOME",
    "TRANSACTIONS",
    "BUDGETS",
    "WEALTH",
    "MORE"
)

@Serializable
data class AppSettings(
    // Screen 1: General — App & Navigation
    val biometricLockMode: BiometricLockMode = BiometricLockMode.OFF,
    val hapticFeedbackEnabled: Boolean = true,
    val homeCardsOrder: List<String> = DefaultHomeCardsOrder,
    val hiddenHomeCards: Set<String> = emptySet(),
    val navTabsOrder: List<String> = DefaultNavTabsOrder,
    val hiddenNavTabs: Set<String> = emptySet(),

    // Screen 1: General — Widgets
    val netWorthWidgetAccountIds: Set<String> = emptySet(), // empty = all
    val netWorthWidgetPeriod: WidgetNetWorthPeriod = WidgetNetWorthPeriod.SIX_MONTHS,
    val cashFlowWidgetAccountIds: Set<String> = emptySet(), // empty = all
    val cashFlowWidgetPeriod: WidgetCashFlowPeriod = WidgetCashFlowPeriod.THIS_MONTH,
    val budgetWidgetTargetId: String = "", // "" = Overall Monthly Budget, else categoryId
    val widgetTheme: WidgetTheme = WidgetTheme.SYSTEM,

    // Screen 2: Theme & Style
    val accentColor: AccentColorOption = AccentColorOption.SAGE_GREEN,
    val materialYouEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val iconStyle: IconStyle = IconStyle.ROUNDED,
    val categoryIconPack: CategoryIconPack = CategoryIconPack.MATERIAL_EXPRESSIVE,
    val txDensity: TransactionDensity = TransactionDensity.COMFORTABLE,
    val showCategoryBadges: Boolean = true,
    val showAccountNameInTx: Boolean = true,
    val groupTxByDateHeader: Boolean = true,
    val netTotalStyle: NetTotalStyle = NetTotalStyle.COLORFUL,
    val progressBarStyle: ProgressBarStyle = ProgressBarStyle.THICK_PILL,
    val animationLevel: AnimationLevel = AnimationLevel.ALL,

    // Screen 3: Transactions
    val showAttachmentsButton: Boolean = true,
    val autoAddTitles: Boolean = true,
    val initialInputPrompt: InitialInputPrompt = InitialInputPrompt.AMOUNT_KEYPAD,
    val autoPayScheduled: Boolean = false,
    val scheduledPaidDateMode: ScheduledPaidDateMode = ScheduledPaidDateMode.CURRENT_DATE,
    val confirmAmountMode: ConfirmAmountMode = ConfirmAmountMode.VARIABLE_ONLY,
    val billRemindersEnabled: Boolean = false,
    val reminderDaysBefore: Int = 1,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,

    // Screen 4: Localization
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val primaryCurrencyCode: String = "INR",
    val exchangeRates: Map<String, Double> = SupportedCurrencies.defaultRatesForBase("INR"),
    val ratesLastUpdatedAt: Long? = null,
    val dateTimePickerStyle: DateTimePickerStyle = DateTimePickerStyle.EXPRESSIVE_CALENDAR,
    val clockFormat: ClockFormat = ClockFormat.SYSTEM,
    val dateFormatStyle: DateFormatStyle = DateFormatStyle.RELATIVE_LONG,
    val firstWeekday: FirstWeekday = FirstWeekday.DEFAULT,
    val keypadLayout: KeypadLayout = KeypadLayout.PHONE_123,
    val keypadMathOperatorsEnabled: Boolean = true,
    val numberFormatStyle: NumberFormatStyle = NumberFormatStyle.INDIAN_GROUPED,

    // All Spending Summary
    val summaryIsAllTime: Boolean = true,
    val summaryCycleCount: Int = 1,
    val summaryCycleUnit: SummaryCycleUnit = SummaryCycleUnit.MONTH,
    val summaryCycleStartEpochDay: Long = 20240L, // 2025-06-01
    val summaryIncludeSavingsInOutgoing: Boolean = false,
    val summaryIncludeTransfersInOutgoing: Boolean = false,
    val summaryHistoryChartMode: SummaryHistoryChartMode = SummaryHistoryChartMode.INCOME_VS_EXPENSE
) {
    val primaryCurrency: CurrencyOption
        get() = SupportedCurrencies.find(primaryCurrencyCode)

    val orderedVisibleHomeCards: List<HomeCardType>
        get() {
            val mapped = homeCardsOrder.mapNotNull { name ->
                runCatching { HomeCardType.valueOf(name) }.getOrNull()
            }.distinct()
            val missing = HomeCardType.entries.filter { it !in mapped }
            return (mapped + missing).filterNot { it.name in hiddenHomeCards }
        }

    val orderedVisibleNavTabs: List<String>
        get() {
            val safe = navTabsOrder.filter { it in DefaultNavTabsOrder }.distinct()
            val withMissing = safe + DefaultNavTabsOrder.filter { it !in safe }
            // Keep HOME and MORE safely anchored (always visible)
            return withMissing.filter { it == "HOME" || it == "MORE" || it !in hiddenNavTabs }
        }
}
