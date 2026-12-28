package com.ariexpense.app.ui.screens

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
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.model.SyncState
import com.ariexpense.app.ui.components.CashFlowAreaChart
import com.ariexpense.app.ui.components.SavingsRateGauge
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.theme.AmberPrimary
import com.ariexpense.app.ui.theme.CoralPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.ui.theme.ThemeStyle
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateUtils

@Composable
fun MoreScreen(
    state: MainUiState,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onSyncNowClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onAutoSyncChange: (Boolean) -> Unit,
    onDisplayNameSave: (String) -> Unit,
    onThemeStyleSelect: (ThemeStyle) -> Unit,
    onExportJsonClick: () -> Unit,
    onExportCsvClick: () -> Unit,
    onImportJsonClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nameInput by remember(state.preferences.displayName) {
        mutableStateOf(state.preferences.displayName)
    }
    val signedInEmail = state.preferences.googleEmail
    val isSyncing = state.syncState == SyncState.SYNCING

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "More & Insights",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Cloud sync, financial insights, backup & personalization",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 1. Google Account Drive Cloud Sync Card
        item {
            Surface(
                shape = RoundedCornerShape(ExpressiveRadii.HeroCard),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(
                                    if (signedInEmail != null) SageBright.copy(alpha = 0.18f)
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = if (signedInEmail != null) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = if (signedInEmail != null) SageBright else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Google Drive Cloud Sync",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = signedInEmail ?: "Not connected • Offline-first local DB",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "Last synced: ${DateUtils.formatSyncTimestamp(state.preferences.lastSyncAt)} • Folder: AriExpense Backups",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!state.syncStatusMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (state.syncState == SyncState.ERROR) {
                                CoralPrimary.copy(alpha = 0.15f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        ) {
                            Text(
                                text = state.syncStatusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (state.syncState == SyncState.ERROR) CoralPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (signedInEmail == null) {
                        Button(
                            onClick = onSignInClick,
                            enabled = !isSyncing,
                            shape = RoundedCornerShape(ExpressiveRadii.Button),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Sign in with Google", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Auto-sync in background", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Syncs via WorkManager when online",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.preferences.autoSyncEnabled,
                                onCheckedChange = onAutoSyncChange
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onSyncNowClick,
                                enabled = !isSyncing,
                                shape = RoundedCornerShape(ExpressiveRadii.Button),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sync Now")
                            }
                            OutlinedButton(
                                onClick = onRestoreClick,
                                enabled = !isSyncing,
                                shape = RoundedCornerShape(ExpressiveRadii.Button),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Restore")
                            }
                        }

                        OutlinedButton(
                            onClick = onSignOutClick,
                            shape = RoundedCornerShape(ExpressiveRadii.Button),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralPrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sign Out")
                        }
                    }
                }
            }
        }

        // 2. Insights Card (Savings Rate Gauge + Net Worth Growth Chart)
        item {
            Surface(
                shape = RoundedCornerShape(ExpressiveRadii.Card),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Financial Insights",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    SavingsRateGauge(
                        savingsRatePercent = state.savingsRatePercent,
                        accentColor = SageBright,
                        negativeColor = CoralPrimary
                    )
                    val diffVsLast = state.currentMonthExpense - state.lastMonthExpense
                    Text(
                        text = "Monthly Expense: ${CurrencyFormatter.formatInr(state.currentMonthExpense)} vs " +
                            "${CurrencyFormatter.formatInr(state.lastMonthExpense)} last month" +
                            if (state.lastMonthExpense > 0) {
                                " (${if (diffVsLast >= 0) "+" else "-"}${CurrencyFormatter.formatCompact(kotlin.math.abs(diffVsLast))})"
                            } else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "6-Month Net Worth Growth",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = AmberPrimary
                    )
                    CashFlowAreaChart(
                        points = state.netWorthHistory,
                        lineColor = AmberPrimary
                    )
                }
            }
        }

        // 3. Local Backup & Export Card
        item {
            Surface(
                shape = RoundedCornerShape(ExpressiveRadii.Card),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Local Backup & Import",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Export AriExpense backups (.json / .csv) or import & restore from AriExpense (.json), WorthFlow (.json), Cashew (.csv / .sql), and SQLite backups.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportJsonClick,
                            shape = RoundedCornerShape(ExpressiveRadii.Button),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = onExportCsvClick,
                            shape = RoundedCornerShape(ExpressiveRadii.Button),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export CSV")
                        }
                    }
                    Button(
                        onClick = onImportJsonClick,
                        shape = RoundedCornerShape(ExpressiveRadii.Button),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import Backup (.json / .csv / .sql)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 4. Personalization Card
        item {
            Surface(
                shape = RoundedCornerShape(ExpressiveRadii.Card),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Personalization",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onDisplayNameSave(nameInput) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.height(54.dp)
                        ) {
                            Text("Save")
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Expressive Theme Accent", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeStyle.entries.forEach { style ->
                            val selected = state.preferences.themeStyle == style
                            val dotColor = when (style) {
                                ThemeStyle.SAGE_GREEN -> Color(0xFF8EC18B)
                                ThemeStyle.WARM_AMBER -> Color(0xFFF6D096)
                                ThemeStyle.DYNAMIC_WALLPAPER -> Color(0xFF9AC5F4)
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) dotColor.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = if (selected) 1.5.dp else 0.dp,
                                        color = if (selected) dotColor else Color.Transparent,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onThemeStyleSelect(style) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(style.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            style.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Text("Active", style = MaterialTheme.typography.labelMedium, color = dotColor, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
