package com.ariexpense.app.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ariexpense.app.R
import com.ariexpense.app.data.sync.ExternalDataExporters
import com.ariexpense.app.ui.components.SettingsDivider
import com.ariexpense.app.ui.components.SettingsIconBox
import com.ariexpense.app.ui.components.SettingsNavRow
import com.ariexpense.app.ui.components.SettingsScreenHeader
import com.ariexpense.app.ui.components.SettingsSectionCard
import com.ariexpense.app.ui.components.SettingsSectionHeader
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.theme.AmberPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.ui.theme.PeriwinklePrimary
import com.ariexpense.app.ui.theme.SageBright
import com.ariexpense.app.util.DateUtils

enum class CsvExportRange(val label: String) {
    ALL("All Time"),
    THIS_MONTH("This Month"),
    LAST_30_DAYS("Last 30 Days")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImportExportSettingsScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onExportCsv: (startMillis: Long?, endMillis: Long?) -> Unit,
    onDownloadCsvTemplate: () -> Unit,
    onImportCsvFile: () -> Unit,
    onImportGoogleSheetUrl: (String) -> Unit,
    onExportCashewSql: () -> Unit,
    onImportCashewFile: () -> Unit,
    onOpenGoogleDrive: () -> Unit,
    onExportExternalJson: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalAriHaptics.current

    var showCsvExportDialog by remember { mutableStateOf(false) }
    var showSheetImportDialog by remember { mutableStateOf(false) }
    var showSheetTemplateDialog by remember { mutableStateOf(false) }

    if (showCsvExportDialog) {
        var range by remember { mutableStateOf(CsvExportRange.ALL) }
        AlertDialog(
            onDismissRequest = { showCsvExportDialog = false },
            title = { Text("Export CSV File") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Columns: Date, Title, Amount, Type, Category, Account, Notes (UTF-8)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CsvExportRange.entries.forEach { option ->
                            FilterChip(
                                selected = range == option,
                                onClick = { range = option },
                                label = { Text(option.label) },
                                shape = RoundedCornerShape(ExpressiveRadii.Pill)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val (start, end) = when (range) {
                        CsvExportRange.ALL -> null to null
                        CsvExportRange.THIS_MONTH -> {
                            val mk = DateUtils.currentMonthKey()
                            DateUtils.startOfMonthMillis(mk) to DateUtils.endOfMonthMillis(mk)
                        }
                        CsvExportRange.LAST_30_DAYS -> DateUtils.daysAgoMillis(29, 0, 0) to System.currentTimeMillis()
                    }
                    showCsvExportDialog = false
                    onExportCsv(start, end)
                }) { Text("Choose Location") }
            },
            dismissButton = {
                TextButton(onClick = { showCsvExportDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSheetTemplateDialog) {
        AlertDialog(
            onDismissRequest = { showSheetTemplateDialog = false },
            title = { Text("Google Sheets Template") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        ExternalDataExporters.googleSheetGuideText(),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(
                                ClipData.newPlainText("AriExpense Headers", ExternalDataExporters.googleSheetHeaderTsv())
                            )
                            onMessage("Header row copied — paste into cell A1")
                        },
                        shape = RoundedCornerShape(ExpressiveRadii.Pill),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Copy Header Row (TSV)")
                    }
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://sheets.new"))
                            runCatching { context.startActivity(intent) }
                            showSheetTemplateDialog = false
                        },
                        shape = RoundedCornerShape(ExpressiveRadii.Pill),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Blank Google Sheet")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSheetTemplateDialog = false }) { Text("Close") }
            }
        )
    }

    if (showSheetImportDialog) {
        var urlInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSheetImportDialog = false },
            title = { Text("Import Google Sheet") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Paste a Google Sheets URL shared as 'Anyone with the link (Viewer)'. Or pick a downloaded CSV file below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        placeholder = { Text("https://docs.google.com/spreadsheets/d/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            showSheetImportDialog = false
                            onImportCsvFile()
                        },
                        shape = RoundedCornerShape(ExpressiveRadii.Pill),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Pick Downloaded CSV Instead")
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = urlInput.isNotBlank(),
                    onClick = {
                        showSheetImportDialog = false
                        onImportGoogleSheetUrl(urlInput.trim())
                    }
                ) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showSheetImportDialog = false }) { Text("Cancel") }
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
                title = stringResource(R.string.settings_import_export),
                subtitle = "Spreadsheets, portable backups & cloud sync",
                onBack = onBack
            )
        }

        // Section: Spreadsheets
        item { SettingsSectionHeader("Spreadsheets") }
        item {
            SettingsSectionCard {
                SettingsNavRow(
                    icon = Icons.Rounded.FileDownload,
                    title = "Export CSV File",
                    subtitle = "Save UTF-8 ledger spreadsheet via Storage Access Framework",
                    iconTint = SageBright,
                    onClick = { showCsvExportDialog = true }
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.FileUpload,
                    title = "Import CSV File",
                    subtitle = "Parse & merge CSV with duplicate detection",
                    iconTint = PeriwinklePrimary,
                    onClick = onImportCsvFile,
                    trailingContent = {
                        Surface(
                            shape = RoundedCornerShape(ExpressiveRadii.Pill),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                                .clickable {
                                    haptics.tap()
                                    onDownloadCsvTemplate()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Template",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    Icons.Rounded.Download,
                                    contentDescription = "Download template",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.TableChart,
                    title = "Import Google Sheet",
                    subtitle = "Paste public sheet link or import CSV",
                    iconTint = AmberPrimary,
                    onClick = { showSheetImportDialog = true },
                    trailingContent = {
                        Surface(
                            shape = RoundedCornerShape(ExpressiveRadii.Pill),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(RoundedCornerShape(ExpressiveRadii.Pill))
                                .clickable {
                                    haptics.tap()
                                    showSheetTemplateDialog = true
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Template",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "Template guide",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                )
            }
        }

        // Section: Backups
        item { SettingsSectionHeader("Backups") }
        item {
            SettingsSectionCard {
                SettingsNavRow(
                    icon = Icons.Rounded.Description,
                    title = "Export Cashew Data File",
                    subtitle = "Save portable Cashew-compatible .sql dump",
                    iconTint = AmberPrimary,
                    onClick = onExportCashewSql
                )
                SettingsDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.FileUpload,
                    title = "Import Cashew Data File",
                    subtitle = "Cashew .sql / SQLite, .csv, WorthFlow & AriExpense .json",
                    iconTint = PeriwinklePrimary,
                    onClick = onImportCashewFile
                )
            }
        }

        // Highlighted full-width Google Drive row
        item {
            Surface(
                shape = RoundedCornerShape(ExpressiveRadii.Card),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ExpressiveRadii.Card))
                    .clickable {
                        haptics.tap()
                        onOpenGoogleDrive()
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBox(
                        icon = Icons.Rounded.CloudDone,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Google Drive",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (state.preferences.googleEmail != null) {
                                "${state.preferences.googleEmail} • ${DateUtils.formatSyncTimestamp(state.preferences.lastSyncAt)}"
                            } else {
                                "Connect Drive API v3 ('AriExpense Backups')"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Section: External Integrations
        item { SettingsSectionHeader("External Integrations") }
        item {
            SettingsSectionCard {
                SettingsNavRow(
                    icon = Icons.Rounded.DataObject,
                    title = "Export Data for External Tools",
                    subtitle = "Full ariexpense_full_export.json with accounts, budgets, net worth & settings",
                    iconTint = SageBright,
                    onClick = onExportExternalJson
                )
            }
        }
    }
}
