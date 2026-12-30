package com.ariexpense.app.ui.screens.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ariexpense.app.R
import com.ariexpense.app.ui.components.GoogleAccountSyncCard
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.theme.AmberPrimary
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.ui.theme.PeriwinklePrimary
import com.ariexpense.app.ui.theme.SageBright

@Composable
fun MoreHubScreen(
    state: MainUiState,
    onOpenSettings: () -> Unit,
    onOpenSummary: () -> Unit,
    onOpenGoogleDrive: () -> Unit,
    onSignInClick: () -> Unit,
    onSyncNowClick: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenActivityLog: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    onOpenScheduled: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenLoans: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenDataManager: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val signedInEmail = state.preferences.googleEmail
    val signedInName = state.preferences.googleName
        ?.takeIf { it.isNotBlank() }
        ?: state.preferences.displayName.ifBlank { "Google Account" }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 16.dp,
            bottom = 120.dp + navBottom
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Bold expressive More header
        item(key = "more_header") {
            Text(
                text = stringResource(R.string.nav_more),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onBackground
            )
        }

        // Existing Google Account & Cloud Sync card
        item(key = "more_google_sync") {
            GoogleAccountSyncCard(
                signedInEmail = signedInEmail,
                signedInName = signedInName,
                lastSyncAt = state.preferences.lastSyncAt,
                syncState = state.syncState,
                onCardClick = onOpenGoogleDrive,
                onSignInClick = onSignInClick,
                onSyncNowClick = onSyncNowClick
            )
        }

        // Full-Width Card 1 — Settings & Customization
        item(key = "more_settings_card") {
            MoreWideCard(
                icon = Icons.Rounded.Tune,
                iconTint = PeriwinklePrimary,
                title = stringResource(R.string.more_settings_title),
                subtitle = stringResource(R.string.more_settings_subtitle),
                onClick = onOpenSettings
            )
        }

        // Full-Width Card 2 — All Spending Summary
        item(key = "more_summary_card") {
            MoreWideCard(
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                iconTint = cs.primary,
                title = stringResource(R.string.summary_entry_title),
                subtitle = stringResource(R.string.summary_entry_subtitle),
                onClick = onOpenSummary
            )
        }

        // 2x4 Feature Grid
        item(key = "more_grid_row_1") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MoreGridCard(
                    icon = Icons.Rounded.CalendarMonth,
                    iconTint = PeriwinklePrimary,
                    title = stringResource(R.string.more_calendar),
                    onClick = onOpenCalendar,
                    modifier = Modifier.weight(1f)
                )
                MoreGridCard(
                    icon = Icons.Rounded.History,
                    iconTint = SageBright,
                    title = stringResource(R.string.more_activity_log),
                    onClick = onOpenActivityLog,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "more_grid_row_2") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MoreGridCard(
                    icon = Icons.Rounded.Repeat,
                    iconTint = CoralPrimary,
                    title = stringResource(R.string.more_subscriptions),
                    onClick = onOpenSubscriptions,
                    modifier = Modifier.weight(1f)
                )
                MoreGridCard(
                    icon = Icons.Rounded.EventRepeat,
                    iconTint = AmberPrimary,
                    title = stringResource(R.string.more_scheduled),
                    onClick = onOpenScheduled,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "more_grid_row_3") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MoreGridCard(
                    icon = Icons.Rounded.Flag,
                    iconTint = SageBright,
                    title = stringResource(R.string.more_goals),
                    onClick = onOpenGoals,
                    modifier = Modifier.weight(1f)
                )
                MoreGridCard(
                    icon = Icons.Rounded.Handshake,
                    iconTint = AmberPrimary,
                    title = stringResource(R.string.more_loans),
                    onClick = onOpenLoans,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "more_grid_row_4") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MoreGridCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    iconTint = PeriwinklePrimary,
                    title = stringResource(R.string.more_accounts),
                    onClick = onOpenAccounts,
                    modifier = Modifier.weight(1f)
                )
                MoreGridCard(
                    icon = Icons.Rounded.DonutLarge,
                    iconTint = cs.primary,
                    title = stringResource(R.string.more_budgets),
                    onClick = onOpenBudgets,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Full-Width Bottom Card — Edit, Delete, and Reorder Data
        item(key = "more_data_manager_card") {
            MoreWideCard(
                icon = Icons.Rounded.EditNote,
                iconTint = cs.tertiary,
                title = stringResource(R.string.more_data_manager_title),
                subtitle = stringResource(R.string.more_data_manager_subtitle),
                onClick = onOpenDataManager
            )
        }
    }
}

@Composable
private fun MoreWideCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalAriHaptics.current
    val shape = RoundedCornerShape(ExpressiveRadii.Card)
    Surface(
        shape = shape,
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.25f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable {
                haptics.tap()
                onClick()
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = cs.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MoreGridCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalAriHaptics.current
    val shape = RoundedCornerShape(22.dp)
    Surface(
        shape = shape,
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.25f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .clip(shape)
            .clickable {
                haptics.tap()
                onClick()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
