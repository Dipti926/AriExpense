package com.ariexpense.app.ui.screens.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.ariexpense.app.R
import com.ariexpense.app.data.settings.AppLanguage
import com.ariexpense.app.data.settings.ClockFormat
import com.ariexpense.app.data.settings.DateFormatStyle
import com.ariexpense.app.data.settings.DateTimePickerStyle
import com.ariexpense.app.data.settings.FirstWeekday
import com.ariexpense.app.data.settings.KeypadLayout
import com.ariexpense.app.data.settings.NumberFormatStyle
import com.ariexpense.app.data.settings.SupportedCurrencies
import com.ariexpense.app.ui.components.ExpressiveAmountKeypad
import com.ariexpense.app.ui.components.ExpressivePillSelectorRow
import com.ariexpense.app.ui.components.ExpressiveSettingsSwitch
import com.ariexpense.app.ui.components.SettingsDivider
import com.ariexpense.app.ui.components.SettingsDropdownRow
import com.ariexpense.app.ui.components.SettingsNavRow
import com.ariexpense.app.ui.components.SettingsScreenHeader
import com.ariexpense.app.ui.components.SettingsSectionCard
import com.ariexpense.app.ui.components.SettingsSectionHeader
import com.ariexpense.app.ui.theme.AmberPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.PeriwinklePrimary
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.util.CurrencyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalizationSettingsScreen(
    onBack: () -> Unit,
    onLanguageSelect: (AppLanguage) -> Unit,
    onOpenExchangeRates: () -> Unit,
    onPrimaryCurrencySelect: (String) -> Unit,
    onDateTimePickerStyleSelect: (DateTimePickerStyle) -> Unit,
    onClockFormatSelect: (ClockFormat) -> Unit,
    onDateFormatSelect: (DateFormatStyle) -> Unit,
    onFirstWeekdaySelect: (FirstWeekday) -> Unit,
    onKeypadFormatSave: (KeypadLayout, Boolean) -> Unit,
    onNumberFormatSelect: (NumberFormatStyle) -> Unit
) {
    val settings = LocalAppSettings.current
    var showCurrencyPicker by remember { mutableStateOf(false) }
    var showDatePickerStyleSheet by remember { mutableStateOf(false) }
    var showKeypadSheet by remember { mutableStateOf(false) }

    if (showCurrencyPicker) {
        var search by remember { mutableStateOf("") }
        val filtered = remember(search) {
            SupportedCurrencies.all.filter {
                search.isBlank() ||
                    it.code.contains(search, ignoreCase = true) ||
                    it.name.contains(search, ignoreCase = true) ||
                    it.symbol.contains(search, ignoreCase = true)
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showCurrencyPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Primary Currency", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search INR, USD, EUR…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(ExpressiveRadii.Pill),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.code }) { curr ->
                        val active = curr.code == settings.primaryCurrencyCode
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onPrimaryCurrencySelect(curr.code)
                                    showCurrencyPicker = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(curr.symbol, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.padding(horizontal = 6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(curr.code, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(curr.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (active) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePickerStyleSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDatePickerStyleSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Date & Time Picker Style", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                DateTimePickerStyle.entries.forEach { style ->
                    val active = settings.dateTimePickerStyle == style
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onDateTimePickerStyleSelect(style)
                                showDatePickerStyleSheet = false
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(style.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(style.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (active) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (showKeypadSheet) {
        var layout by remember { mutableStateOf(settings.keypadLayout) }
        var mathOps by remember { mutableStateOf(settings.keypadMathOperatorsEnabled) }

        ModalBottomSheet(
            onDismissRequest = { showKeypadSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Number Pad Format", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                KeypadLayout.entries.forEach { option ->
                    val active = layout == option
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { layout = option }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(option.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(option.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (active) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Inline math operators", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("Enable +, -, ×, ÷ inside amount keypad", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    ExpressiveSettingsSwitch(checked = mathOps, onCheckedChange = { mathOps = it })
                }
                ExpressiveAmountKeypad(
                    layout = layout,
                    mathOperatorsEnabled = mathOps,
                    onKey = {},
                    onBackspace = {},
                    onClear = {},
                    onEvaluate = {}
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = {
                        onKeypadFormatSave(layout, mathOps)
                        showKeypadSheet = false
                    },
                    shape = RoundedCornerShape(ExpressiveRadii.Button),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Save Keypad Format", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SettingsScreenHeader(
                title = stringResource(R.string.settings_localization),
                subtitle = "Language, currency, calendar & number formats",
                onBack = onBack
            )
        }

        // Section: Language
        item { SettingsSectionHeader("Language") }
        item {
            SettingsSectionCard {
                ExpressivePillSelectorRow(
                    icon = Icons.Rounded.Language,
                    title = "Language",
                    subtitle = "Per-app language via Android AppCompat",
                    selected = settings.appLanguage,
                    options = AppLanguage.entries,
                    labelFor = { it.label },
                    iconTint = PeriwinklePrimary,
                    onSelect = { lang ->
                        onLanguageSelect(lang)
                        val locales = if (lang == AppLanguage.SYSTEM) {
                            LocaleListCompat.getEmptyLocaleList()
                        } else {
                            LocaleListCompat.forLanguageTags(lang.tag)
                        }
                        AppCompatDelegate.setApplicationLocales(locales)
                    }
                )
            }
        }

        // Section: Currency
        item { SettingsSectionHeader("Currency") }
        item {
            SettingsSectionCard {
                SettingsNavRow(
                    icon = Icons.Rounded.CurrencyExchange,
                    title = "Exchange Rates",
                    subtitle = "Base: ${settings.primaryCurrencyCode} (${settings.primaryCurrency.symbol}) • Manage multi-currency rates",
                    iconTint = AmberPrimary,
                    onClick = onOpenExchangeRates
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.AttachMoney,
                    title = "Primary Currency",
                    subtitle = "${settings.primaryCurrency.name} (${settings.primaryCurrency.symbol})",
                    iconTint = SageBright,
                    trailingBadge = settings.primaryCurrencyCode,
                    onClick = { showCurrencyPicker = true }
                )
            }
        }

        // Section: Calendar Format
        item { SettingsSectionHeader("Calendar Format") }
        item {
            SettingsSectionCard {
                SettingsNavRow(
                    icon = Icons.Rounded.DateRange,
                    title = "Date & Time Picker Style",
                    subtitle = settings.dateTimePickerStyle.label,
                    iconTint = PeriwinklePrimary,
                    onClick = { showDatePickerStyleSheet = true }
                )
                SettingsDivider()
                SettingsDropdownRow(
                    icon = Icons.Rounded.Schedule,
                    title = "Clock Format",
                    selected = settings.clockFormat,
                    options = ClockFormat.entries,
                    labelFor = { it.label },
                    iconTint = AmberPrimary,
                    onSelect = onClockFormatSelect
                )
                SettingsDivider()
                ExpressivePillSelectorRow(
                    icon = Icons.Rounded.CalendarToday,
                    title = "Date Format",
                    selected = settings.dateFormatStyle,
                    options = DateFormatStyle.entries,
                    labelFor = { it.label },
                    iconTint = SageBright,
                    onSelect = onDateFormatSelect
                )
                SettingsDivider()
                SettingsDropdownRow(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "First Weekday",
                    subtitle = "Used for pickers & weekly rollups",
                    selected = settings.firstWeekday,
                    options = FirstWeekday.entries,
                    labelFor = { it.label },
                    iconTint = MaterialTheme.colorScheme.primary,
                    onSelect = onFirstWeekdaySelect
                )
            }
        }

        // Section: Number Format
        item { SettingsSectionHeader("Number Format") }
        item {
            SettingsSectionCard {
                SettingsNavRow(
                    icon = Icons.Rounded.Dialpad,
                    title = "Number Pad Format",
                    subtitle = "${settings.keypadLayout.label} • Math ops ${if (settings.keypadMathOperatorsEnabled) "On" else "Off"}",
                    iconTint = PeriwinklePrimary,
                    onClick = { showKeypadSheet = true }
                )
                SettingsDivider()
                ExpressivePillSelectorRow(
                    icon = Icons.Rounded.FormatListNumbered,
                    title = "Number Format",
                    subtitle = if (settings.numberFormatStyle == NumberFormatStyle.INDIAN_GROUPED && settings.primaryCurrencyCode == "INR") {
                        "Indian lakh/crore grouping (e.g., ₹1,23,456.78)"
                    } else "Applies globally across screens, charts & widgets",
                    selected = settings.numberFormatStyle,
                    options = NumberFormatStyle.entries,
                    labelFor = { CurrencyFormatter.samplePreview(settings.primaryCurrencyCode, it) },
                    iconTint = SageBright,
                    onSelect = onNumberFormatSelect
                )
            }
        }
    }
}
