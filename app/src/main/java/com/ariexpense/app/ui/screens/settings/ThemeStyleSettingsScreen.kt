package com.ariexpense.app.ui.screens.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.FormatPaint
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ariexpense.app.R
import com.ariexpense.app.data.settings.AccentColorOption
import com.ariexpense.app.data.settings.AnimationLevel
import com.ariexpense.app.data.settings.CategoryIconPack
import com.ariexpense.app.data.settings.IconStyle
import com.ariexpense.app.data.settings.NetTotalStyle
import com.ariexpense.app.data.settings.ProgressBarStyle
import com.ariexpense.app.data.settings.ThemeMode
import com.ariexpense.app.data.settings.TransactionDensity
import com.ariexpense.app.ui.components.CategoryIconBadge
import com.ariexpense.app.ui.components.ExpressivePillSelectorRow
import com.ariexpense.app.ui.components.ExpressiveProgressBar
import com.ariexpense.app.ui.components.NetTotalDisplay
import com.ariexpense.app.ui.components.SettingsDivider
import com.ariexpense.app.ui.components.SettingsDropdownRow
import com.ariexpense.app.ui.components.SettingsNavRow
import com.ariexpense.app.ui.components.SettingsScreenHeader
import com.ariexpense.app.ui.components.SettingsSectionCard
import com.ariexpense.app.ui.components.SettingsSectionHeader
import com.ariexpense.app.ui.components.SettingsToggleRow
import com.ariexpense.app.ui.theme.AmberPrimary
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.ui.theme.PeriwinklePrimary
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter

@Composable
fun ThemeStyleSettingsScreen(
    onBack: () -> Unit,
    onAccentColorSelect: (AccentColorOption) -> Unit,
    onMaterialYouChange: (Boolean) -> Unit,
    onThemeModeSelect: (ThemeMode) -> Unit,
    onIconStyleSelect: (IconStyle) -> Unit,
    onCategoryIconPackSelect: (CategoryIconPack) -> Unit,
    onTransactionLayoutSave: (TransactionDensity, Boolean, Boolean, Boolean) -> Unit,
    onNetTotalStyleSelect: (NetTotalStyle) -> Unit,
    onProgressBarStyleSelect: (ProgressBarStyle) -> Unit,
    onAnimationLevelSelect: (AnimationLevel) -> Unit
) {
    val settings = LocalAppSettings.current
    var showAccentSheet by remember { mutableStateOf(false) }
    var showIconPackSheet by remember { mutableStateOf(false) }
    var showTxLayoutSheet by remember { mutableStateOf(false) }

    if (showAccentSheet) {
        AccentColorPaletteSheet(
            selected = settings.accentColor,
            onDismiss = { showAccentSheet = false },
            onSelect = {
                onAccentColorSelect(it)
                showAccentSheet = false
            }
        )
    }

    if (showIconPackSheet) {
        CategoryIconPackSheet(
            selected = settings.categoryIconPack,
            onDismiss = { showIconPackSheet = false },
            onSelect = {
                onCategoryIconPackSelect(it)
                showIconPackSheet = false
            }
        )
    }

    if (showTxLayoutSheet) {
        TransactionLayoutSheet(
            onDismiss = { showTxLayoutSheet = false },
            onSave = { density, badges, account, group ->
                onTransactionLayoutSave(density, badges, account, group)
                showTxLayoutSheet = false
            }
        )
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
                title = stringResource(R.string.settings_theme_style),
                subtitle = "Colors, icons, layout density & motion",
                onBack = onBack
            )
        }

        // Section: Theme
        item { SettingsSectionHeader("Theme") }
        item {
            SettingsSectionCard {
                SettingsNavRow(
                    icon = Icons.Rounded.ColorLens,
                    title = "Accent Color",
                    subtitle = "Select a color theme for the interface • ${settings.accentColor.label}",
                    iconTint = Color(settings.accentColor.primaryHex),
                    onClick = { showAccentSheet = true },
                    trailingContent = {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .border(3.dp, Color(settings.accentColor.primaryHex), CircleShape)
                                .padding(5.dp)
                                .clip(CircleShape)
                                .background(Color(settings.accentColor.brightHex))
                        )
                    }
                )
                SettingsDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Material You",
                    subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        "Use a colorful expressive interface from wallpaper"
                    } else {
                        "Requires Android 12+ (uses custom accent fallback)"
                    },
                    checked = settings.materialYouEnabled,
                    onCheckedChange = onMaterialYouChange,
                    iconTint = PeriwinklePrimary
                )
                SettingsDivider()
                SettingsDropdownRow(
                    icon = Icons.Rounded.Contrast,
                    title = "Theme Mode",
                    subtitle = "Dark obsidian, light, system, or pitch-black AMOLED",
                    selected = settings.themeMode,
                    options = ThemeMode.entries,
                    labelFor = { it.label },
                    iconTint = AmberPrimary,
                    onSelect = onThemeModeSelect
                )
            }
        }

        // Section: Style
        item { SettingsSectionHeader("Style") }
        item {
            SettingsSectionCard {
                SettingsDropdownRow(
                    icon = Icons.Rounded.Style,
                    title = "Icon Style",
                    subtitle = "Applies to categories & navigation",
                    selected = settings.iconStyle,
                    options = IconStyle.entries,
                    labelFor = { it.label },
                    iconTint = PeriwinklePrimary,
                    onSelect = onIconStyleSelect
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.Category,
                    title = "Category Icon Pack",
                    subtitle = settings.categoryIconPack.label,
                    iconTint = AmberPrimary,
                    onClick = { showIconPackSheet = true }
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                    title = "Transactions List & Layout",
                    subtitle = "${settings.txDensity.label} • ${if (settings.groupTxByDateHeader) "Grouped by date" else "Flat list"}",
                    iconTint = SageBright,
                    onClick = { showTxLayoutSheet = true }
                )
                SettingsDivider()
                ExpressivePillSelectorRow(
                    icon = Icons.Rounded.Paid,
                    title = "Net Total Style",
                    subtitle = "Colorful semantic, monochrome, or tinted badge pills",
                    selected = settings.netTotalStyle,
                    options = NetTotalStyle.entries,
                    labelFor = { it.label },
                    iconTint = SageBright,
                    onSelect = onNetTotalStyleSelect
                )
                SettingsDivider()
                ExpressivePillSelectorRow(
                    icon = Icons.Rounded.LinearScale,
                    title = "Progress Bar Style",
                    subtitle = "Applies across Home & Budgets",
                    selected = settings.progressBarStyle,
                    options = ProgressBarStyle.entries,
                    labelFor = { it.label },
                    iconTint = MaterialTheme.colorScheme.primary,
                    onSelect = onProgressBarStyleSelect
                )
                // Live preview strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Live Preview",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        NetTotalDisplay(
                            text = "+${CurrencyFormatter.formatAmount(2450.0, CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle))}",
                            isPositive = true,
                            positiveColor = SageBright,
                            negativeColor = CoralPrimary,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    ExpressiveProgressBar(
                        ratio = 0.68f,
                        barColor = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Section: Animations
        item { SettingsSectionHeader("Animations") }
        item {
            SettingsSectionCard {
                SettingsDropdownRow(
                    icon = Icons.Rounded.Animation,
                    title = "Animations & Motion",
                    subtitle = "Scales or disables spring & chart animations",
                    selected = settings.animationLevel,
                    options = AnimationLevel.entries,
                    labelFor = { it.label },
                    iconTint = PeriwinklePrimary,
                    onSelect = onAnimationLevelSelect
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccentColorPaletteSheet(
    selected: AccentColorOption,
    onDismiss: () -> Unit,
    onSelect: (AccentColorOption) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalAriHaptics.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
            Text("Accent Color", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "Pick an expressive accent palette (disables Material You wallpaper override when active).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AccentColorOption.entries.forEach { option ->
                val active = option == selected
                val primary = Color(option.primaryHex)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (active) primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (active) 1.5.dp else 0.dp,
                            color = if (active) primary else Color.Transparent,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            haptics.tick()
                            onSelect(option)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(primary),
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color(option.onPrimaryDarkHex),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(option.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(option.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.size(14.dp).clip(CircleShape).background(Color(option.brightHex)))
                            Box(Modifier.size(14.dp).clip(CircleShape).background(Color(option.containerDarkHex)))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryIconPackSheet(
    selected: CategoryIconPack,
    onDismiss: () -> Unit,
    onSelect: (CategoryIconPack) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalAriHaptics.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Category Icon Pack", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            CategoryIconPack.entries.forEach { pack ->
                val active = pack == selected
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            haptics.tick()
                            onSelect(pack)
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(pack.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(pack.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (active) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CategoryIconBadge("restaurant", Color(0xFFF6D096), size = 38.dp, iconSize = 19.dp, iconPackOverride = pack)
                            CategoryIconBadge("shopping_basket", Color(0xFF8EC18B), size = 38.dp, iconSize = 19.dp, iconPackOverride = pack)
                            CategoryIconBadge("directions_car", Color(0xFFC5A3FF), size = 38.dp, iconSize = 19.dp, iconPackOverride = pack)
                            CategoryIconBadge("home", Color(0xFF9AC5F4), size = 38.dp, iconSize = 19.dp, iconPackOverride = pack)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionLayoutSheet(
    onDismiss: () -> Unit,
    onSave: (TransactionDensity, Boolean, Boolean, Boolean) -> Unit
) {
    val settings = LocalAppSettings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var density by remember { mutableStateOf(settings.txDensity) }
    var showBadges by remember { mutableStateOf(settings.showCategoryBadges) }
    var showAccount by remember { mutableStateOf(settings.showAccountNameInTx) }
    var groupByDate by remember { mutableStateOf(settings.groupTxByDateHeader) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
            Text("Transactions List & Layout", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            ExpressivePillSelectorRow(
                icon = Icons.Rounded.FormatPaint,
                title = "Row Density",
                selected = density,
                options = TransactionDensity.entries,
                labelFor = { it.label },
                onSelect = { density = it }
            )
            SettingsToggleRow(
                icon = Icons.Rounded.Category,
                title = "Show Category Badges",
                checked = showBadges,
                onCheckedChange = { showBadges = it }
            )
            SettingsToggleRow(
                icon = Icons.Rounded.Paid,
                title = "Show Account Name",
                checked = showAccount,
                onCheckedChange = { showAccount = it }
            )
            SettingsToggleRow(
                icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                title = "Group by Date Header",
                checked = groupByDate,
                onCheckedChange = { groupByDate = it }
            )
            // Live sample preview row
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = if (density == TransactionDensity.COMPACT) 12.dp else 14.dp,
                        vertical = if (density == TransactionDensity.COMPACT) 8.dp else 12.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showBadges) {
                        CategoryIconBadge(
                            iconKey = "restaurant",
                            tint = Color(0xFFF6D096),
                            size = if (density == TransactionDensity.COMPACT) 34.dp else 42.dp,
                            iconSize = if (density == TransactionDensity.COMPACT) 17.dp else 21.dp
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Swiggy Lunch", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (showAccount) "HDFC Savings • 1:15 PM" else "1:15 PM",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "-${CurrencyFormatter.formatAmount(420.0, CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle))}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = { onSave(density, showBadges, showAccount, groupByDate) },
                shape = RoundedCornerShape(ExpressiveRadii.Button),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Apply Layout", fontWeight = FontWeight.Bold)
            }
        }
    }
}
