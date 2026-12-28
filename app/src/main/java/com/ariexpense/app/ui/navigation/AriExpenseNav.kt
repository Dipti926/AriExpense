package com.ariexpense.app.ui.navigation

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ariexpense.app.ui.theme.AmberPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.NavBarBg
import com.ariexpense.app.ui.theme.NavIndicatorAmber
import com.ariexpense.app.ui.theme.NavIndicatorSage

enum class AriDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    TRANSACTIONS("transactions", "Transactions", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    BUDGETS("budgets", "Budgets", Icons.Rounded.DonutLarge, Icons.Outlined.DonutLarge),
    WEALTH("wealth", "Wealth", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    MORE("more", "More", Icons.Rounded.MoreHoriz, Icons.Outlined.MoreHoriz)
}

@Composable
fun AriBottomNavBar(
    currentRoute: String,
    onNavigate: (AriDestination) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val isWealth = currentRoute == AriDestination.WEALTH.route
    val indicatorColor = if (isWealth) NavIndicatorAmber else NavIndicatorSage
    val activeTint = if (isWealth) AmberPrimary else MaterialTheme.colorScheme.primary

    NavigationBar(
        containerColor = NavBarBg,
        tonalElevation = 0.dp
    ) {
        AriDestination.entries.forEach { dest ->
            val selected = currentRoute == dest.route
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (!selected) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNavigate(dest)
                    }
                },
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.label
                    )
                },
                label = {
                    Text(
                        text = dest.label,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = androidx.compose.ui.unit.TextUnit(9.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                        letterSpacing = androidx.compose.ui.unit.TextUnit(-0.2f, androidx.compose.ui.unit.TextUnitType.Sp),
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
    val haptics = LocalHapticFeedback.current
    FloatingActionButton(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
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
