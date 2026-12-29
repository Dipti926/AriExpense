package com.ariexpense.app.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ImportExport
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ariexpense.app.BuildConfig
import com.ariexpense.app.R
import com.ariexpense.app.data.model.SyncState
import com.ariexpense.app.ui.components.SettingsDivider
import com.ariexpense.app.ui.components.SettingsNavRow
import com.ariexpense.app.ui.components.SettingsSectionCard
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.theme.AmberPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.ui.theme.PeriwinklePrimary
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.util.DateUtils

@Composable
fun SettingsHubScreen(
    state: MainUiState,
    onOpenGeneral: () -> Unit,
    onOpenThemeStyle: () -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenLocalization: () -> Unit,
    onOpenImportExport: () -> Unit,
    onOpenGoogleDrive: () -> Unit,
    onOpenSummary: () -> Unit = {},
    onSignInClick: () -> Unit,
    onSyncNowClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val signedInEmail = state.preferences.googleEmail
    val signedInName = state.preferences.googleName
        ?.takeIf { it.isNotBlank() }
        ?: state.preferences.displayName.ifBlank { "Google Account" }
    val isSyncing = state.syncState == SyncState.SYNCING

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Expressive Top Header
        item(key = "settings_header") {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.settings_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 2. Prominent Google Account & Cloud Sync Card
        item(key = "google_sync_card") {
            Surface(
                shape = RoundedCornerShape(ExpressiveRadii.Card),
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ExpressiveRadii.Card))
                    .clickable {
                        haptics.tap()
                        onOpenGoogleDrive()
                    }
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val initials = (signedInName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A")
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(
                                    if (signedInEmail != null) SageBright.copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.primaryContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else if (signedInEmail != null) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SageBright
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (signedInEmail != null) signedInName else "Google Account & Cloud Sync",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = signedInEmail ?: "Tap to connect Google Drive backups",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (signedInEmail != null) Icons.Rounded.CloudDone else Icons.Rounded.CloudSync,
                                contentDescription = null,
                                tint = if (signedInEmail != null) SageBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = DateUtils.formatSyncTimestamp(state.preferences.lastSyncAt),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        if (signedInEmail == null) {
                            Button(
                                onClick = {
                                    haptics.tap()
                                    onSignInClick()
                                },
                                enabled = !isSyncing,
                                shape = RoundedCornerShape(ExpressiveRadii.Pill),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(stringResource(R.string.action_sign_in), fontWeight = FontWeight.Bold)
                            }
                        } else {
                            FilledTonalButton(
                                onClick = {
                                    haptics.tap()
                                    onSyncNowClick()
                                },
                                enabled = !isSyncing,
                                shape = RoundedCornerShape(ExpressiveRadii.Pill),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_sync_now), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 2b. All Spending Summary Highlight Entry Card
        item(key = "all_spending_summary_card") {
            SettingsSectionCard {
                SettingsNavRow(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    title = stringResource(R.string.summary_entry_title),
                    subtitle = stringResource(R.string.summary_entry_subtitle),
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onOpenSummary
                )
            }
        }

        // 3. Five Grouped Expressive Navigation Cards
        item(key = "settings_nav_group_1") {
            SettingsSectionCard {
                SettingsNavRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.settings_general),
                    subtitle = "Lock (${settings.biometricLockMode.label}), haptics, home cards & widgets",
                    iconTint = PeriwinklePrimary,
                    onClick = onOpenGeneral
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.settings_theme_style),
                    subtitle = "${settings.themeMode.label} • ${if (settings.materialYouEnabled) "Material You" else settings.accentColor.label}",
                    iconTint = AmberPrimary,
                    onClick = onOpenThemeStyle
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    title = stringResource(R.string.settings_transactions),
                    subtitle = "Attachments, auto-titles, scheduled bills & pinned templates",
                    iconTint = SageBright,
                    onClick = onOpenTransactions
                )
            }
        }

        item(key = "settings_nav_group_2") {
            SettingsSectionCard {
                SettingsNavRow(
                    icon = Icons.Rounded.Language,
                    title = stringResource(R.string.settings_localization),
                    subtitle = "${settings.appLanguage.label} • ${settings.primaryCurrencyCode} (${settings.primaryCurrency.symbol}) • ${settings.numberFormatStyle.label}",
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onOpenLocalization
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.ImportExport,
                    title = stringResource(R.string.settings_import_export),
                    subtitle = "CSV, Google Sheets, Cashew backup, Drive & JSON export",
                    iconTint = AmberPrimary,
                    onClick = onOpenImportExport
                )
            }
        }

        // 4. Clean About AriExpense Footer
        item(key = "about_footer") {
            SettingsSectionCard {
                SettingsNavRow(
                    icon = Icons.Rounded.Code,
                    title = stringResource(R.string.settings_about),
                    subtitle = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Dipti926/AriExpense",
                    iconTint = PeriwinklePrimary,
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Dipti926/AriExpense"))
                        runCatching { context.startActivity(intent) }
                    },
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Open GitHub",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
        }
    }
}
