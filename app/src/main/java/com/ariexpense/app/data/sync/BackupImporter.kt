package com.ariexpense.app.data.sync

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.OpenableColumns
import com.ariexpense.app.data.model.CloudSyncSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Android-side smart importer supporting:
 *  - AriExpense `.json` backups
 *  - WorthFlow net-worth `.json` backups
 *  - Cashew / AriExpense / generic `.csv` exports (with duplicate detection)
 *  - Google Sheets public CSV URL import
 *  - Cashew SQLite binary `.sql`/`.db`/`.sqlite` backups (via SQLiteDatabase read-only)
 *  - Plain-text `.sql` dump scripts (`INSERT INTO ... VALUES (...)`)
 */
class BackupImporter(
    private val context: Context,
    private val cloudSyncManager: CloudSyncManager
) {
    private val sqliteMagicHeader = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

    suspend fun importFromUri(uri: Uri): Result<ImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = resolveDisplayName(uri).lowercase()
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Could not read selected file.")
            require(bytes.isNotEmpty()) { "Selected file is empty." }

            // 1. Check if it's a binary SQLite database (Cashew exports .sql as SQLite binary!)
            if (isSqliteBinary(bytes)) {
                val (snapshot, summary) = parseSqliteBytes(bytes)
                val dedupStats = cloudSyncManager.mergeSnapshotWithDuplicateCheck(snapshot)
                return@runCatching summary.copy(
                    transactionsImported = dedupStats.importedCount,
                    duplicatesSkipped = dedupStats.duplicatesSkipped
                )
            }

            val text = bytes.toString(Charsets.UTF_8)
            val trimmed = text.trimStart()

            when {
                // 2. JSON snapshot (WorthFlow net-worth backup OR AriExpense backup)
                fileName.endsWith(".json") || trimmed.startsWith("{") -> {
                    if (ExternalDataParsers.isWorthFlowJson(text)) {
                        val (snapshot, summary) = ExternalDataParsers.parseWorthFlowJsonToSnapshot(text)
                        cloudSyncManager.mergeSnapshot(snapshot)
                        summary
                    } else {
                        val count = cloudSyncManager.importSnapshotJson(text).getOrThrow()
                        ImportSummary(
                            sourceFormat = "AriExpense JSON",
                            transactionsImported = count
                        )
                    }
                }

                // 3. Plain-text SQL dump
                fileName.endsWith(".sql") || trimmed.contains("INSERT INTO", ignoreCase = true) -> {
                    val (snapshot, summary) = ExternalDataParsers.parseSqlDumpToSnapshot(text)
                    val dedupStats = cloudSyncManager.mergeSnapshotWithDuplicateCheck(snapshot)
                    summary.copy(
                        transactionsImported = dedupStats.importedCount,
                        duplicatesSkipped = dedupStats.duplicatesSkipped
                    )
                }

                // 4. CSV (Cashew, AriExpense, or generic)
                else -> {
                    val (snapshot, summary) = ExternalDataParsers.parseCsvToSnapshot(text)
                    val dedupStats = cloudSyncManager.mergeSnapshotWithDuplicateCheck(snapshot)
                    summary.copy(
                        transactionsImported = dedupStats.importedCount,
                        duplicatesSkipped = dedupStats.duplicatesSkipped
                    )
                }
            }
        }
    }

    suspend fun importFromGoogleSheetUrl(rawUrl: String): Result<ImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val exportUrl = ExternalDataExporters.convertGoogleSheetUrlToCsvExportUrl(rawUrl)
                ?: error("Please paste a valid Google Sheets link (docs.google.com/spreadsheets/d/...).")
            val conn = (URL(exportUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 20_000
            }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use(BufferedReader::readText)
                .orEmpty()
            conn.disconnect()
            if (code !in 200..299 || body.trimStart().startsWith("<!DOCTYPE html", ignoreCase = true)) {
                error("Could not fetch sheet CSV. Ensure sharing is set to 'Anyone with the link (Viewer)' or export as CSV.")
            }
            val (snapshot, summary) = ExternalDataParsers.parseCsvToSnapshot(body)
            val dedupStats = cloudSyncManager.mergeSnapshotWithDuplicateCheck(snapshot)
            summary.copy(
                sourceFormat = "Google Sheet",
                transactionsImported = dedupStats.importedCount,
                duplicatesSkipped = dedupStats.duplicatesSkipped
            )
        }
    }

    private fun isSqliteBinary(bytes: ByteArray): Boolean {
        if (bytes.size < sqliteMagicHeader.size) return false
        for (i in sqliteMagicHeader.indices) {
            if (bytes[i] != sqliteMagicHeader[i]) return false
        }
        return true
    }

    private fun parseSqliteBytes(bytes: ByteArray): Pair<CloudSyncSnapshot, ImportSummary> {
        val tempFile = File.createTempFile("ariexpense_import_", ".db", context.cacheDir)
        try {
            tempFile.writeBytes(bytes)
            val db = SQLiteDatabase.openDatabase(tempFile.path, null, SQLiteDatabase.OPEN_READONLY)
            db.use { sqlite ->
                val tables = mutableSetOf<String>()
                sqlite.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
                    while (c.moveToNext()) {
                        tables.add(c.getString(0).lowercase())
                    }
                }

                fun readTable(vararg candidateNames: String): List<Map<String, String?>> {
                    val matched = candidateNames.firstOrNull { it in tables } ?: return emptyList()
                    val rows = mutableListOf<Map<String, String?>>()
                    sqlite.rawQuery("SELECT * FROM \"$matched\"", null).use { cursor ->
                        val colNames = cursor.columnNames.map { it.lowercase() }
                        while (cursor.moveToNext()) {
                            val map = linkedMapOf<String, String?>()
                            for (i in colNames.indices) {
                                map[colNames[i]] = when (cursor.getType(i)) {
                                    android.database.Cursor.FIELD_TYPE_NULL -> null
                                    android.database.Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(i).toString()
                                    android.database.Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(i).toString()
                                    android.database.Cursor.FIELD_TYPE_STRING -> cursor.getString(i)
                                    else -> null
                                }
                            }
                            rows.add(map)
                        }
                    }
                    return rows
                }

                val walletRows = readTable("wallets", "accounts", "wallet", "account")
                val categoryRows = readTable("categories", "category")
                val txRows = readTable("transactions", "transaction", "expenses", "records")
                val budgetRows = readTable("budgets", "budget")

                val sourceLabel = if ("wallets" in tables || "transactions" in tables) "Cashew SQLite (.sql)" else "SQLite Backup"
                return ExternalDataParsers.mapRawTablesToSnapshot(
                    walletRows = walletRows,
                    categoryRows = categoryRows,
                    txRows = txRows,
                    budgetRows = budgetRows,
                    sourceFormat = sourceLabel
                )
            }
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun resolveDisplayName(uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return c.getString(idx).orEmpty()
            }
        }
        return uri.lastPathSegment.orEmpty()
    }
}
