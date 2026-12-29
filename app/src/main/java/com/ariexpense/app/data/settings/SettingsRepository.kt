package com.ariexpense.app.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ariexpense.app.ui.theme.ThemeStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.ariSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ariexpense_settings"
)

class SettingsRepository(
    private val context: Context,
    scope: CoroutineScope,
    private val onWidgetRelevantSettingChanged: () -> Unit = {}
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val BIOMETRIC_LOCK_MODE = stringPreferencesKey("biometric_lock_mode")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback_enabled")
        val HOME_CARDS_ORDER = stringPreferencesKey("home_cards_order_json")
        val HIDDEN_HOME_CARDS = stringSetPreferencesKey("hidden_home_cards")
        val NAV_TABS_ORDER = stringPreferencesKey("nav_tabs_order_json")
        val HIDDEN_NAV_TABS = stringSetPreferencesKey("hidden_nav_tabs")

        val NW_WIDGET_ACCOUNTS = stringSetPreferencesKey("nw_widget_accounts")
        val NW_WIDGET_PERIOD = stringPreferencesKey("nw_widget_period")
        val CF_WIDGET_ACCOUNTS = stringSetPreferencesKey("cf_widget_accounts")
        val CF_WIDGET_PERIOD = stringPreferencesKey("cf_widget_period")
        val BUDGET_WIDGET_TARGET = stringPreferencesKey("budget_widget_target")
        val WIDGET_THEME = stringPreferencesKey("widget_theme")

        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val MATERIAL_YOU = booleanPreferencesKey("material_you_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val CATEGORY_ICON_PACK = stringPreferencesKey("category_icon_pack")
        val TX_DENSITY = stringPreferencesKey("tx_density")
        val SHOW_CATEGORY_BADGES = booleanPreferencesKey("show_category_badges")
        val SHOW_ACCOUNT_NAME = booleanPreferencesKey("show_account_name_in_tx")
        val GROUP_BY_DATE = booleanPreferencesKey("group_tx_by_date")
        val NET_TOTAL_STYLE = stringPreferencesKey("net_total_style")
        val PROGRESS_BAR_STYLE = stringPreferencesKey("progress_bar_style")
        val ANIMATION_LEVEL = stringPreferencesKey("animation_level")

        val SHOW_ATTACHMENTS_BUTTON = booleanPreferencesKey("show_attachments_button")
        val AUTO_ADD_TITLES = booleanPreferencesKey("auto_add_titles")
        val INITIAL_INPUT_PROMPT = stringPreferencesKey("initial_input_prompt")
        val AUTO_PAY_SCHEDULED = booleanPreferencesKey("auto_pay_scheduled")
        val SCHEDULED_PAID_DATE = stringPreferencesKey("scheduled_paid_date_mode")
        val CONFIRM_AMOUNT_MODE = stringPreferencesKey("confirm_amount_mode")
        val BILL_REMINDERS_ENABLED = booleanPreferencesKey("bill_reminders_enabled")
        val REMINDER_DAYS_BEFORE = intPreferencesKey("reminder_days_before")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")

        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val PRIMARY_CURRENCY = stringPreferencesKey("primary_currency_code")
        val EXCHANGE_RATES_JSON = stringPreferencesKey("exchange_rates_json")
        val RATES_LAST_UPDATED_AT = longPreferencesKey("rates_last_updated_at")
        val DATETIME_PICKER_STYLE = stringPreferencesKey("datetime_picker_style")
        val CLOCK_FORMAT = stringPreferencesKey("clock_format")
        val DATE_FORMAT_STYLE = stringPreferencesKey("date_format_style")
        val FIRST_WEEKDAY = stringPreferencesKey("first_weekday")
        val KEYPAD_LAYOUT = stringPreferencesKey("keypad_layout")
        val KEYPAD_MATH_OPERATORS = booleanPreferencesKey("keypad_math_operators")
        val NUMBER_FORMAT_STYLE = stringPreferencesKey("number_format_style")

        // All Spending Summary preferences
        val SUMMARY_IS_ALL_TIME = booleanPreferencesKey("summary_is_all_time")
        val SUMMARY_CYCLE_COUNT = intPreferencesKey("summary_cycle_count")
        val SUMMARY_CYCLE_UNIT = stringPreferencesKey("summary_cycle_unit")
        val SUMMARY_CYCLE_START_EPOCH_DAY = longPreferencesKey("summary_cycle_start_epoch_day")
        val SUMMARY_INCLUDE_SAVINGS = booleanPreferencesKey("summary_include_savings_in_outgoing")
        val SUMMARY_INCLUDE_TRANSFERS = booleanPreferencesKey("summary_include_transfers_in_outgoing")
        val SUMMARY_HISTORY_CHART_MODE = stringPreferencesKey("summary_history_chart_mode")

        val LEGACY_THEME_MIGRATED = booleanPreferencesKey("legacy_theme_migrated")
    }

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    val settingsFlow: Flow<AppSettings> = context.ariSettingsDataStore.data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .map { prefs -> mapPreferences(prefs) }
        .onEach { _isLoaded.value = true }

    val settings: StateFlow<AppSettings> = settingsFlow.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = AppSettings()
    )

    suspend fun getCurrentSettings(): AppSettings = settingsFlow.first()

    private fun mapPreferences(prefs: Preferences): AppSettings {
        val primaryCurrency = prefs[Keys.PRIMARY_CURRENCY]?.takeIf { it.isNotBlank() } ?: "INR"
        val homeOrder = prefs[Keys.HOME_CARDS_ORDER]?.let { raw ->
            runCatching { json.decodeFromString<List<String>>(raw) }.getOrNull()
        }?.takeIf { it.isNotEmpty() } ?: DefaultHomeCardsOrder
        val navOrder = prefs[Keys.NAV_TABS_ORDER]?.let { raw ->
            runCatching { json.decodeFromString<List<String>>(raw) }.getOrNull()
        }?.takeIf { it.isNotEmpty() } ?: DefaultNavTabsOrder
        val ratesMap = prefs[Keys.EXCHANGE_RATES_JSON]?.let { raw ->
            runCatching { json.decodeFromString<Map<String, Double>>(raw) }.getOrNull()
        }?.takeIf { it.isNotEmpty() } ?: SupportedCurrencies.defaultRatesForBase(primaryCurrency)

        return AppSettings(
            biometricLockMode = prefs.enumValue(Keys.BIOMETRIC_LOCK_MODE, BiometricLockMode.OFF),
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            homeCardsOrder = homeOrder,
            hiddenHomeCards = prefs[Keys.HIDDEN_HOME_CARDS] ?: emptySet(),
            navTabsOrder = navOrder,
            hiddenNavTabs = prefs[Keys.HIDDEN_NAV_TABS] ?: emptySet(),

            netWorthWidgetAccountIds = prefs[Keys.NW_WIDGET_ACCOUNTS] ?: emptySet(),
            netWorthWidgetPeriod = prefs.enumValue(Keys.NW_WIDGET_PERIOD, WidgetNetWorthPeriod.SIX_MONTHS),
            cashFlowWidgetAccountIds = prefs[Keys.CF_WIDGET_ACCOUNTS] ?: emptySet(),
            cashFlowWidgetPeriod = prefs.enumValue(Keys.CF_WIDGET_PERIOD, WidgetCashFlowPeriod.THIS_MONTH),
            budgetWidgetTargetId = prefs[Keys.BUDGET_WIDGET_TARGET].orEmpty(),
            widgetTheme = prefs.enumValue(Keys.WIDGET_THEME, WidgetTheme.SYSTEM),

            accentColor = prefs.enumValue(Keys.ACCENT_COLOR, AccentColorOption.SAGE_GREEN),
            materialYouEnabled = prefs[Keys.MATERIAL_YOU] ?: false,
            themeMode = prefs.enumValue(Keys.THEME_MODE, ThemeMode.DARK),
            iconStyle = prefs.enumValue(Keys.ICON_STYLE, IconStyle.ROUNDED),
            categoryIconPack = prefs.enumValue(Keys.CATEGORY_ICON_PACK, CategoryIconPack.MATERIAL_EXPRESSIVE),
            txDensity = prefs.enumValue(Keys.TX_DENSITY, TransactionDensity.COMFORTABLE),
            showCategoryBadges = prefs[Keys.SHOW_CATEGORY_BADGES] ?: true,
            showAccountNameInTx = prefs[Keys.SHOW_ACCOUNT_NAME] ?: true,
            groupTxByDateHeader = prefs[Keys.GROUP_BY_DATE] ?: true,
            netTotalStyle = prefs.enumValue(Keys.NET_TOTAL_STYLE, NetTotalStyle.COLORFUL),
            progressBarStyle = prefs.enumValue(Keys.PROGRESS_BAR_STYLE, ProgressBarStyle.THICK_PILL),
            animationLevel = prefs.enumValue(Keys.ANIMATION_LEVEL, AnimationLevel.ALL),

            showAttachmentsButton = prefs[Keys.SHOW_ATTACHMENTS_BUTTON] ?: true,
            autoAddTitles = prefs[Keys.AUTO_ADD_TITLES] ?: true,
            initialInputPrompt = prefs.enumValue(Keys.INITIAL_INPUT_PROMPT, InitialInputPrompt.AMOUNT_KEYPAD),
            autoPayScheduled = prefs[Keys.AUTO_PAY_SCHEDULED] ?: false,
            scheduledPaidDateMode = prefs.enumValue(Keys.SCHEDULED_PAID_DATE, ScheduledPaidDateMode.CURRENT_DATE),
            confirmAmountMode = prefs.enumValue(Keys.CONFIRM_AMOUNT_MODE, ConfirmAmountMode.VARIABLE_ONLY),
            billRemindersEnabled = prefs[Keys.BILL_REMINDERS_ENABLED] ?: false,
            reminderDaysBefore = (prefs[Keys.REMINDER_DAYS_BEFORE] ?: 1).coerceIn(0, 14),
            reminderHour = (prefs[Keys.REMINDER_HOUR] ?: 9).coerceIn(0, 23),
            reminderMinute = (prefs[Keys.REMINDER_MINUTE] ?: 0).coerceIn(0, 59),

            appLanguage = prefs.enumValue(Keys.APP_LANGUAGE, AppLanguage.SYSTEM),
            primaryCurrencyCode = primaryCurrency,
            exchangeRates = ratesMap,
            ratesLastUpdatedAt = prefs[Keys.RATES_LAST_UPDATED_AT],
            dateTimePickerStyle = prefs.enumValue(Keys.DATETIME_PICKER_STYLE, DateTimePickerStyle.EXPRESSIVE_CALENDAR),
            clockFormat = prefs.enumValue(Keys.CLOCK_FORMAT, ClockFormat.SYSTEM),
            dateFormatStyle = prefs.enumValue(Keys.DATE_FORMAT_STYLE, DateFormatStyle.RELATIVE_LONG),
            firstWeekday = prefs.enumValue(Keys.FIRST_WEEKDAY, FirstWeekday.DEFAULT),
            keypadLayout = prefs.enumValue(Keys.KEYPAD_LAYOUT, KeypadLayout.PHONE_123),
            keypadMathOperatorsEnabled = prefs[Keys.KEYPAD_MATH_OPERATORS] ?: true,
            numberFormatStyle = prefs.enumValue(Keys.NUMBER_FORMAT_STYLE, NumberFormatStyle.INDIAN_GROUPED),

            summaryIsAllTime = prefs[Keys.SUMMARY_IS_ALL_TIME] ?: true,
            summaryCycleCount = (prefs[Keys.SUMMARY_CYCLE_COUNT] ?: 1).coerceIn(1, 12),
            summaryCycleUnit = prefs.enumValue(Keys.SUMMARY_CYCLE_UNIT, SummaryCycleUnit.MONTH),
            summaryCycleStartEpochDay = prefs[Keys.SUMMARY_CYCLE_START_EPOCH_DAY] ?: 20240L,
            summaryIncludeSavingsInOutgoing = prefs[Keys.SUMMARY_INCLUDE_SAVINGS] ?: false,
            summaryIncludeTransfersInOutgoing = prefs[Keys.SUMMARY_INCLUDE_TRANSFERS] ?: false,
            summaryHistoryChartMode = prefs.enumValue(
                Keys.SUMMARY_HISTORY_CHART_MODE,
                SummaryHistoryChartMode.INCOME_VS_EXPENSE
            )
        )
    }

    private inline fun <reified T : Enum<T>> Preferences.enumValue(
        key: Preferences.Key<String>,
        default: T
    ): T {
        val raw = this[key] ?: return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }

    suspend fun migrateLegacyThemeIfNeeded(legacyThemeStyle: ThemeStyle) {
        val current = context.ariSettingsDataStore.data.first()
        if (current[Keys.LEGACY_THEME_MIGRATED] == true) return
        context.ariSettingsDataStore.edit { prefs ->
            prefs[Keys.LEGACY_THEME_MIGRATED] = true
            when (legacyThemeStyle) {
                ThemeStyle.SAGE_GREEN -> {
                    prefs[Keys.ACCENT_COLOR] = AccentColorOption.SAGE_GREEN.name
                    prefs[Keys.MATERIAL_YOU] = false
                }
                ThemeStyle.WARM_AMBER -> {
                    prefs[Keys.ACCENT_COLOR] = AccentColorOption.WARM_AMBER.name
                    prefs[Keys.MATERIAL_YOU] = false
                }
                ThemeStyle.DYNAMIC_WALLPAPER -> {
                    prefs[Keys.MATERIAL_YOU] = true
                }
            }
        }
    }

    // Screen 1: General mutators
    suspend fun setBiometricLockMode(mode: BiometricLockMode) {
        context.ariSettingsDataStore.edit { it[Keys.BIOMETRIC_LOCK_MODE] = mode.name }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.ariSettingsDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setHomeCardsConfig(order: List<String>, hidden: Set<String>) {
        context.ariSettingsDataStore.edit {
            it[Keys.HOME_CARDS_ORDER] = json.encodeToString(order)
            it[Keys.HIDDEN_HOME_CARDS] = hidden
        }
    }

    suspend fun setNavTabsConfig(order: List<String>, hidden: Set<String>) {
        val safeHidden = hidden - setOf("HOME", "MORE")
        context.ariSettingsDataStore.edit {
            it[Keys.NAV_TABS_ORDER] = json.encodeToString(order)
            it[Keys.HIDDEN_NAV_TABS] = safeHidden
        }
    }

    suspend fun setNetWorthWidgetConfig(accountIds: Set<String>, period: WidgetNetWorthPeriod) {
        context.ariSettingsDataStore.edit {
            it[Keys.NW_WIDGET_ACCOUNTS] = accountIds
            it[Keys.NW_WIDGET_PERIOD] = period.name
        }
        onWidgetRelevantSettingChanged()
    }

    suspend fun setCashFlowWidgetConfig(accountIds: Set<String>, period: WidgetCashFlowPeriod) {
        context.ariSettingsDataStore.edit {
            it[Keys.CF_WIDGET_ACCOUNTS] = accountIds
            it[Keys.CF_WIDGET_PERIOD] = period.name
        }
        onWidgetRelevantSettingChanged()
    }

    suspend fun setBudgetWidgetTarget(targetId: String) {
        context.ariSettingsDataStore.edit { it[Keys.BUDGET_WIDGET_TARGET] = targetId }
        onWidgetRelevantSettingChanged()
    }

    suspend fun setWidgetTheme(theme: WidgetTheme) {
        context.ariSettingsDataStore.edit { it[Keys.WIDGET_THEME] = theme.name }
        onWidgetRelevantSettingChanged()
    }

    // Screen 2: Theme & Style mutators
    suspend fun setAccentColor(option: AccentColorOption) {
        context.ariSettingsDataStore.edit {
            it[Keys.ACCENT_COLOR] = option.name
            it[Keys.MATERIAL_YOU] = false
        }
        onWidgetRelevantSettingChanged()
    }

    suspend fun setMaterialYouEnabled(enabled: Boolean) {
        context.ariSettingsDataStore.edit { it[Keys.MATERIAL_YOU] = enabled }
        onWidgetRelevantSettingChanged()
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.ariSettingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
        onWidgetRelevantSettingChanged()
    }

    suspend fun setIconStyle(style: IconStyle) {
        context.ariSettingsDataStore.edit { it[Keys.ICON_STYLE] = style.name }
    }

    suspend fun setCategoryIconPack(pack: CategoryIconPack) {
        context.ariSettingsDataStore.edit { it[Keys.CATEGORY_ICON_PACK] = pack.name }
    }

    suspend fun setTransactionLayout(
        density: TransactionDensity,
        showCategoryBadges: Boolean,
        showAccountName: Boolean,
        groupByDate: Boolean
    ) {
        context.ariSettingsDataStore.edit {
            it[Keys.TX_DENSITY] = density.name
            it[Keys.SHOW_CATEGORY_BADGES] = showCategoryBadges
            it[Keys.SHOW_ACCOUNT_NAME] = showAccountName
            it[Keys.GROUP_BY_DATE] = groupByDate
        }
    }

    suspend fun setNetTotalStyle(style: NetTotalStyle) {
        context.ariSettingsDataStore.edit { it[Keys.NET_TOTAL_STYLE] = style.name }
    }

    suspend fun setProgressBarStyle(style: ProgressBarStyle) {
        context.ariSettingsDataStore.edit { it[Keys.PROGRESS_BAR_STYLE] = style.name }
    }

    suspend fun setAnimationLevel(level: AnimationLevel) {
        context.ariSettingsDataStore.edit { it[Keys.ANIMATION_LEVEL] = level.name }
    }

    // Screen 3: Transactions mutators
    suspend fun setShowAttachmentsButton(show: Boolean) {
        context.ariSettingsDataStore.edit { it[Keys.SHOW_ATTACHMENTS_BUTTON] = show }
    }

    suspend fun setAutoAddTitles(enabled: Boolean) {
        context.ariSettingsDataStore.edit { it[Keys.AUTO_ADD_TITLES] = enabled }
    }

    suspend fun setInitialInputPrompt(prompt: InitialInputPrompt) {
        context.ariSettingsDataStore.edit { it[Keys.INITIAL_INPUT_PROMPT] = prompt.name }
    }

    suspend fun setAutoPayScheduled(enabled: Boolean) {
        context.ariSettingsDataStore.edit { it[Keys.AUTO_PAY_SCHEDULED] = enabled }
    }

    suspend fun setScheduledPaidDateMode(mode: ScheduledPaidDateMode) {
        context.ariSettingsDataStore.edit { it[Keys.SCHEDULED_PAID_DATE] = mode.name }
    }

    suspend fun setConfirmAmountMode(mode: ConfirmAmountMode) {
        context.ariSettingsDataStore.edit { it[Keys.CONFIRM_AMOUNT_MODE] = mode.name }
    }

    suspend fun setBillRemindersConfig(
        enabled: Boolean,
        daysBefore: Int,
        hour: Int,
        minute: Int
    ) {
        context.ariSettingsDataStore.edit {
            it[Keys.BILL_REMINDERS_ENABLED] = enabled
            it[Keys.REMINDER_DAYS_BEFORE] = daysBefore.coerceIn(0, 14)
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    // Screen 4: Localization mutators
    suspend fun setAppLanguage(language: AppLanguage) {
        context.ariSettingsDataStore.edit { it[Keys.APP_LANGUAGE] = language.name }
    }

    suspend fun setPrimaryCurrency(currencyCode: String) {
        val code = currencyCode.uppercase()
        context.ariSettingsDataStore.edit { prefs ->
            val currentRates = prefs[Keys.EXCHANGE_RATES_JSON]?.let { raw ->
                runCatching { json.decodeFromString<Map<String, Double>>(raw) }.getOrNull()
            } ?: SupportedCurrencies.defaultRatesForBase(prefs[Keys.PRIMARY_CURRENCY] ?: "INR")
            val rebased = SupportedCurrencies.rebaseRates(currentRates, code)
            prefs[Keys.PRIMARY_CURRENCY] = code
            prefs[Keys.EXCHANGE_RATES_JSON] = json.encodeToString(rebased)
        }
        onWidgetRelevantSettingChanged()
    }

    suspend fun setExchangeRate(currencyCode: String, rate: Double) {
        if (rate <= 0.0) return
        val code = currencyCode.uppercase()
        context.ariSettingsDataStore.edit { prefs ->
            val base = prefs[Keys.PRIMARY_CURRENCY] ?: "INR"
            val currentRates = prefs[Keys.EXCHANGE_RATES_JSON]?.let { raw ->
                runCatching { json.decodeFromString<Map<String, Double>>(raw) }.getOrNull()
            }?.toMutableMap() ?: SupportedCurrencies.defaultRatesForBase(base).toMutableMap()
            currentRates[code] = if (code == base) 1.0 else rate
            prefs[Keys.EXCHANGE_RATES_JSON] = json.encodeToString(currentRates)
            prefs[Keys.RATES_LAST_UPDATED_AT] = System.currentTimeMillis()
        }
    }

    suspend fun setExchangeRates(rates: Map<String, Double>, updatedAt: Long = System.currentTimeMillis()) {
        if (rates.isEmpty()) return
        context.ariSettingsDataStore.edit { prefs ->
            val base = prefs[Keys.PRIMARY_CURRENCY] ?: "INR"
            val sanitized = rates.toMutableMap().apply { put(base, 1.0) }
            prefs[Keys.EXCHANGE_RATES_JSON] = json.encodeToString(sanitized)
            prefs[Keys.RATES_LAST_UPDATED_AT] = updatedAt
        }
    }

    suspend fun setDateTimePickerStyle(style: DateTimePickerStyle) {
        context.ariSettingsDataStore.edit { it[Keys.DATETIME_PICKER_STYLE] = style.name }
    }

    suspend fun setClockFormat(format: ClockFormat) {
        context.ariSettingsDataStore.edit { it[Keys.CLOCK_FORMAT] = format.name }
    }

    suspend fun setDateFormatStyle(style: DateFormatStyle) {
        context.ariSettingsDataStore.edit { it[Keys.DATE_FORMAT_STYLE] = style.name }
    }

    suspend fun setFirstWeekday(weekday: FirstWeekday) {
        context.ariSettingsDataStore.edit { it[Keys.FIRST_WEEKDAY] = weekday.name }
        onWidgetRelevantSettingChanged()
    }

    suspend fun setKeypadFormat(layout: KeypadLayout, mathOperatorsEnabled: Boolean) {
        context.ariSettingsDataStore.edit {
            it[Keys.KEYPAD_LAYOUT] = layout.name
            it[Keys.KEYPAD_MATH_OPERATORS] = mathOperatorsEnabled
        }
    }

    suspend fun setNumberFormatStyle(style: NumberFormatStyle) {
        context.ariSettingsDataStore.edit { it[Keys.NUMBER_FORMAT_STYLE] = style.name }
        onWidgetRelevantSettingChanged()
    }

    // All Spending Summary mutators
    suspend fun setSummaryPeriodConfig(
        isAllTime: Boolean,
        cycleCount: Int,
        cycleUnit: SummaryCycleUnit,
        cycleStartEpochDay: Long
    ) {
        context.ariSettingsDataStore.edit {
            it[Keys.SUMMARY_IS_ALL_TIME] = isAllTime
            it[Keys.SUMMARY_CYCLE_COUNT] = cycleCount.coerceIn(1, 12)
            it[Keys.SUMMARY_CYCLE_UNIT] = cycleUnit.name
            it[Keys.SUMMARY_CYCLE_START_EPOCH_DAY] = cycleStartEpochDay
        }
    }

    suspend fun setSummaryClassificationOptions(
        includeSavings: Boolean,
        includeTransfers: Boolean
    ) {
        context.ariSettingsDataStore.edit {
            it[Keys.SUMMARY_INCLUDE_SAVINGS] = includeSavings
            it[Keys.SUMMARY_INCLUDE_TRANSFERS] = includeTransfers
        }
    }

    suspend fun setSummaryHistoryChartMode(mode: SummaryHistoryChartMode) {
        context.ariSettingsDataStore.edit { it[Keys.SUMMARY_HISTORY_CHART_MODE] = mode.name }
    }

    suspend fun exportSettingsJson(): String {
        return json.encodeToString(getCurrentSettings())
    }

    suspend fun importSettingsJson(raw: String) {
        val parsed = runCatching { json.decodeFromString<AppSettings>(raw) }.getOrNull() ?: return
        context.ariSettingsDataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_LOCK_MODE] = parsed.biometricLockMode.name
            prefs[Keys.HAPTIC_FEEDBACK] = parsed.hapticFeedbackEnabled
            prefs[Keys.HOME_CARDS_ORDER] = json.encodeToString(parsed.homeCardsOrder)
            prefs[Keys.HIDDEN_HOME_CARDS] = parsed.hiddenHomeCards
            prefs[Keys.NAV_TABS_ORDER] = json.encodeToString(parsed.navTabsOrder)
            prefs[Keys.HIDDEN_NAV_TABS] = parsed.hiddenNavTabs - setOf("HOME", "MORE")

            prefs[Keys.NW_WIDGET_ACCOUNTS] = parsed.netWorthWidgetAccountIds
            prefs[Keys.NW_WIDGET_PERIOD] = parsed.netWorthWidgetPeriod.name
            prefs[Keys.CF_WIDGET_ACCOUNTS] = parsed.cashFlowWidgetAccountIds
            prefs[Keys.CF_WIDGET_PERIOD] = parsed.cashFlowWidgetPeriod.name
            prefs[Keys.BUDGET_WIDGET_TARGET] = parsed.budgetWidgetTargetId
            prefs[Keys.WIDGET_THEME] = parsed.widgetTheme.name

            prefs[Keys.ACCENT_COLOR] = parsed.accentColor.name
            prefs[Keys.MATERIAL_YOU] = parsed.materialYouEnabled
            prefs[Keys.THEME_MODE] = parsed.themeMode.name
            prefs[Keys.ICON_STYLE] = parsed.iconStyle.name
            prefs[Keys.CATEGORY_ICON_PACK] = parsed.categoryIconPack.name
            prefs[Keys.TX_DENSITY] = parsed.txDensity.name
            prefs[Keys.SHOW_CATEGORY_BADGES] = parsed.showCategoryBadges
            prefs[Keys.SHOW_ACCOUNT_NAME] = parsed.showAccountNameInTx
            prefs[Keys.GROUP_BY_DATE] = parsed.groupTxByDateHeader
            prefs[Keys.NET_TOTAL_STYLE] = parsed.netTotalStyle.name
            prefs[Keys.PROGRESS_BAR_STYLE] = parsed.progressBarStyle.name
            prefs[Keys.ANIMATION_LEVEL] = parsed.animationLevel.name

            prefs[Keys.SHOW_ATTACHMENTS_BUTTON] = parsed.showAttachmentsButton
            prefs[Keys.AUTO_ADD_TITLES] = parsed.autoAddTitles
            prefs[Keys.INITIAL_INPUT_PROMPT] = parsed.initialInputPrompt.name
            prefs[Keys.AUTO_PAY_SCHEDULED] = parsed.autoPayScheduled
            prefs[Keys.SCHEDULED_PAID_DATE] = parsed.scheduledPaidDateMode.name
            prefs[Keys.CONFIRM_AMOUNT_MODE] = parsed.confirmAmountMode.name
            prefs[Keys.BILL_REMINDERS_ENABLED] = parsed.billRemindersEnabled
            prefs[Keys.REMINDER_DAYS_BEFORE] = parsed.reminderDaysBefore
            prefs[Keys.REMINDER_HOUR] = parsed.reminderHour
            prefs[Keys.REMINDER_MINUTE] = parsed.reminderMinute

            prefs[Keys.APP_LANGUAGE] = parsed.appLanguage.name
            prefs[Keys.PRIMARY_CURRENCY] = parsed.primaryCurrencyCode
            prefs[Keys.EXCHANGE_RATES_JSON] = json.encodeToString(parsed.exchangeRates)
            parsed.ratesLastUpdatedAt?.let { prefs[Keys.RATES_LAST_UPDATED_AT] = it }
            prefs[Keys.DATETIME_PICKER_STYLE] = parsed.dateTimePickerStyle.name
            prefs[Keys.CLOCK_FORMAT] = parsed.clockFormat.name
            prefs[Keys.DATE_FORMAT_STYLE] = parsed.dateFormatStyle.name
            prefs[Keys.FIRST_WEEKDAY] = parsed.firstWeekday.name
            prefs[Keys.KEYPAD_LAYOUT] = parsed.keypadLayout.name
            prefs[Keys.KEYPAD_MATH_OPERATORS] = parsed.keypadMathOperatorsEnabled
            prefs[Keys.NUMBER_FORMAT_STYLE] = parsed.numberFormatStyle.name

            prefs[Keys.SUMMARY_IS_ALL_TIME] = parsed.summaryIsAllTime
            prefs[Keys.SUMMARY_CYCLE_COUNT] = parsed.summaryCycleCount.coerceIn(1, 12)
            prefs[Keys.SUMMARY_CYCLE_UNIT] = parsed.summaryCycleUnit.name
            prefs[Keys.SUMMARY_CYCLE_START_EPOCH_DAY] = parsed.summaryCycleStartEpochDay
            prefs[Keys.SUMMARY_INCLUDE_SAVINGS] = parsed.summaryIncludeSavingsInOutgoing
            prefs[Keys.SUMMARY_INCLUDE_TRANSFERS] = parsed.summaryIncludeTransfersInOutgoing
            prefs[Keys.SUMMARY_HISTORY_CHART_MODE] = parsed.summaryHistoryChartMode.name
        }
        onWidgetRelevantSettingChanged()
    }
}
