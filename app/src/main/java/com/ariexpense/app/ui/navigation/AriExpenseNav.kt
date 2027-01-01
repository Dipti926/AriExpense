package com.ariexpense.app.ui.navigation

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import com.ariexpense.app.R
import com.ariexpense.app.data.settings.AnimationLevel
import com.ariexpense.app.data.settings.IconStyle
import com.ariexpense.app.ui.components.IconProvider
import com.ariexpense.app.ui.components.glassBorder
import com.ariexpense.app.ui.theme.AmberPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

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
    const val SETTINGS_HOME = "settings/home"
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

object MoreRoutes {
    const val CALENDAR = "more/calendar"
    const val ACTIVITY_LOG = "more/activity_log"
    const val SUBSCRIPTIONS = "more/subscriptions"
    const val SCHEDULED = "more/scheduled"
    const val GOALS = "more/goals"
    const val LOANS = "more/loans"
    const val ACCOUNTS = "more/accounts"
    const val BUDGETS = "more/budgets"
    const val DATA_MANAGER = "more/data_manager"
}

object BudgetRoutes {
    const val BUDGET_DETAIL = "budget/detail"
    const val BUDGET_DETAIL_WITH_MONTH = "budget/detail/{monthKey}"
    const val SPENDING_LIMITS = "budget/limits"
    const val BUDGET_HISTORY = "budget/history"
    const val ADD_TRANSACTION = "transaction/add"
    const val EDIT_TRANSACTION = "transaction/edit/{txId}"

    fun budgetDetailForMonth(monthKey: String) = "budget/detail/$monthKey"
    fun editTransaction(txId: String) = "transaction/edit/$txId"
}

@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun AriBottomNavBar(
    currentRoute: String,
    hazeState: HazeState,
    onNavigate: (AriDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val cs = MaterialTheme.colorScheme
    val isWealth = currentRoute == AriDestination.WEALTH.route
    val isReducedOrNoAnim = settings.animationLevel != AnimationLevel.ALL

    val pillShape = RoundedCornerShape(32.dp)
    val baseStyle = HazeMaterials.thin(containerColor = cs.surfaceContainerHigh)
    val glassStyle = remember(baseStyle, cs.surfaceContainerHigh, cs.primaryContainer, cs.surfaceContainerLowest) {
        baseStyle.copy(
            backgroundColor = cs.surfaceContainerHigh.copy(alpha = 0.72f),
            tints = listOf(
                HazeTint(cs.surfaceContainerHigh.copy(alpha = 0.66f)),
                HazeTint(cs.primaryContainer.copy(alpha = 0.16f))
            ),
            blurRadius = 22.dp,
            noiseFactor = 0.08f,
            fallbackTint = HazeTint(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        cs.surfaceContainerHigh.copy(alpha = 0.88f),
                        cs.primaryContainer.copy(alpha = 0.24f),
                        cs.surfaceContainerLowest.copy(alpha = 0.94f)
                    )
                )
            )
        )
    }
    val useRealBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val specularBorder = Brush.verticalGradient(
        colors = listOf(
            cs.onSurface.copy(alpha = 0.22f),
            cs.onSurface.copy(alpha = 0.06f)
        )
    )
    val fallbackBackground = Brush.verticalGradient(
        colors = listOf(
            cs.surfaceContainerHigh.copy(alpha = 0.88f),
            cs.primaryContainer.copy(alpha = 0.22f),
            cs.surfaceContainerLowest.copy(alpha = 0.94f)
        )
    )

    val visibleDestinations = settings.orderedVisibleNavTabs.mapNotNull { name ->
        runCatching { AriDestination.valueOf(name) }.getOrNull()
    }.ifEmpty { AriDestination.entries }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val barBaseModifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 18.dp,
                shape = pillShape,
                ambientColor = cs.primary.copy(alpha = 0.18f),
                spotColor = Color.Black.copy(alpha = 0.36f)
            )
            .clip(pillShape)
            .then(
                if (useRealBlur) {
                    Modifier.hazeEffect(state = hazeState, style = glassStyle)
                } else {
                    Modifier.background(fallbackBackground)
                }
            )
            .border(width = 1.dp, brush = specularBorder, shape = pillShape)
            .padding(horizontal = 6.dp, vertical = 6.dp)

        Row(
            modifier = barBaseModifier,
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            visibleDestinations.forEach { dest ->
                val selected = currentRoute == dest.route
                val labelText = stringResource(dest.labelRes)
                val iconStyle = if (selected) {
                    if (settings.iconStyle == IconStyle.OUTLINED) IconStyle.FILLED else settings.iconStyle
                } else {
                    IconStyle.OUTLINED
                }
                val targetPillColor = when {
                    selected && isWealth -> AmberPrimary.copy(alpha = 0.22f)
                    selected -> cs.primaryContainer.copy(alpha = 0.90f)
                    else -> Color.Transparent
                }
                val targetContentColor = when {
                    selected && isWealth -> AmberPrimary
                    selected -> cs.onPrimaryContainer
                    else -> cs.onSurfaceVariant
                }
                val animatedPillColor by animateColorAsState(
                    targetValue = targetPillColor,
                    animationSpec = if (isReducedOrNoAnim) {
                        spring(stiffness = Spring.StiffnessHigh)
                    } else {
                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                    },
                    label = "nav_pill_bg_${dest.name}"
                )
                val animatedContentColor by animateColorAsState(
                    targetValue = targetContentColor,
                    animationSpec = if (isReducedOrNoAnim) {
                        spring(stiffness = Spring.StiffnessHigh)
                    } else {
                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                    },
                    label = "nav_pill_fg_${dest.name}"
                )
                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(animatedPillColor)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            if (!selected) {
                                haptics.tick()
                                onNavigate(dest)
                            }
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = IconProvider.iconFor(dest.iconKey, iconStyle),
                            contentDescription = labelText,
                            tint = animatedContentColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = labelText,
                            color = animatedContentColor,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = TextUnit(10f, TextUnitType.Sp),
                            letterSpacing = TextUnit(-0.15f, TextUnitType.Sp),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AriExpressiveFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalAriHaptics.current
    FloatingActionButton(
        onClick = {
            haptics.confirm()
            onClick()
        },
        shape = RoundedCornerShape(ExpressiveRadii.Fab),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = modifier.border(glassBorder(), RoundedCornerShape(ExpressiveRadii.Fab))
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = "Quick add transaction"
        )
    }
}
