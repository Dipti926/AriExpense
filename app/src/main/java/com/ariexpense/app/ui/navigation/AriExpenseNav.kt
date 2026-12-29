package com.ariexpense.app.ui.navigation

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import com.ariexpense.app.R
import com.ariexpense.app.data.settings.IconStyle
import com.ariexpense.app.ui.components.IconProvider
import com.ariexpense.app.ui.theme.AmberPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.ui.theme.NavIndicatorAmber

enum class AriDestination(
    val route: String,
    val labelRes: Int,
    val iconKey: String
) {
    HOME("home", R.string.nav_home, "home"),
    TRANSACTIONS("transactions", R.string.nav_transactions, "receipt_long"),
    BUDGETS("budgets", R.string.nav_budgets, "donut_large"),
    WEALTH("wealth", R.string.nav_wealth, "wallet"),
    MORE("more", R.string.nav_more, "more_horiz")
}

object SettingsRoutes {
    const val GENERAL = "settings/general"
    const val THEME = "settings/theme"
    const val TRANSACTIONS = "settings/transactions"
    const val LOCALIZATION = "settings/localization"
    const val IMPORT_EXPORT = "settings/import_export"
    const val GOOGLE_DRIVE = "settings/google_drive"
    const val PINNED_TRANSACTIONS = "settings/pinned"
    const val SCHEDULED_TRANSACTIONS = "settings/scheduled"
    const val EXCHANGE_RATES = "settings/exchange_rates"
    const val SUMMARY = "settings/summary"
}

@Composable
fun AriBottomNavBar(
    currentRoute: String,
    onNavigate: (AriDestination) -> Unit
) {
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val isWealth = currentRoute == AriDestination.WEALTH.route
    val indicatorColor = if (isWealth) NavIndicatorAmber else MaterialTheme.colorScheme.primaryContainer
    val activeTint = if (isWealth) AmberPrimary else MaterialTheme.colorScheme.primary

    val visibleDestinations = settings.orderedVisibleNavTabs.mapNotNull { name ->
        runCatching { AriDestination.valueOf(name) }.getOrNull()
    }.ifEmpty { AriDestination.entries }

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 0.dp
    ) {
        visibleDestinations.forEach { dest ->
            val selected = currentRoute == dest.route
            val labelText = stringResource(dest.labelRes)
            val iconStyle = if (selected) {
                if (settings.iconStyle == IconStyle.OUTLINED) IconStyle.FILLED else settings.iconStyle
            } else {
                IconStyle.OUTLINED
            }
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (!selected) {
                        haptics.tick()
                        onNavigate(dest)
                    }
                },
                icon = {
                    Icon(
                        imageVector = IconProvider.iconFor(dest.iconKey, iconStyle),
                        contentDescription = labelText
                    )
                },
                label = {
                    Text(
                        text = labelText,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = TextUnit(9.5f, TextUnitType.Sp),
                        letterSpacing = TextUnit(-0.2f, TextUnitType.Sp),
                        maxLines = 1,
                        softWrap = false
                    )
                },
                alwaysShowLabel = true,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = activeTint,
                    selectedTextColor = activeTint,
                    indicatorColor = indicatorColor,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
fun AriExpressiveFab(
    onClick: () -> Unit
) {
    val haptics = LocalAriHaptics.current
    FloatingActionButton(
        onClick = {
            haptics.confirm()
            onClick()
        },
        shape = RoundedCornerShape(ExpressiveRadii.Fab),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = "Quick add transaction"
        )
    }
}
