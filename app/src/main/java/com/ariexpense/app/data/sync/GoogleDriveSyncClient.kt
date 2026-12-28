package com.ariexpense.app.data.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class DriveSyncLocation(
    val folderId: String,
    val fileId: String
)

data class DriveDownloadResult(
    val location: DriveSyncLocation,
    val jsonContent: String?
)

/**
 * Lightweight Google Drive REST API v3 client using the non-restricted
 * https://www.googleapis.com/auth/drive.file scope.
 *
 * Stores user-owned JSON snapshots inside a visible Drive folder:
 *   My Drive / AriExpense Backups / ariexpense_cloud_sync.json
 */
class GoogleDriveSyncClient {
    companion object {
        const val FOLDER_NAME = "AriExpense Backups"
        const val FILE_NAME = "ariexpense_cloud_sync.json"
        private const val FOLDER_MIME = "application/vnd.google-apps.folder"
        private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
    }

    suspend fun downloadLatestSnapshot(
        accessToken: String,
        cachedFolderId: String?,
        cachedFileId: String?
    ): DriveDownloadResult = withContext(Dispatchers.IO) {
        val folderId = resolveOrCreateFolder(accessToken, cachedFolderId)
        val fileId = resolveFileId(accessToken, folderId, cachedFileId)
        if (fileId == null) {
            return@withContext DriveDownloadResult(
                location = DriveSyncLocation(folderId, ""),
                jsonContent = null
            )
        }
        val content = downloadFileContent(accessToken, fileId)
        DriveDownloadResult(
            location = DriveSyncLocation(folderId, fileId),
            jsonContent = content
        )
    }

    suspend fun uploadSnapshot(
        accessToken: String,
        folderId: String,
        existingFileId: String?,
        jsonContent: String
    ): DriveSyncLocation = withContext(Dispatchers.IO) {
        val resolvedFolderId = folderId.ifBlank { resolveOrCreateFolder(accessToken, null) }
        val resolvedFileId = existingFileId?.takeIf { it.isNotBlank() }
            ?: resolveFileId(accessToken, resolvedFolderId, null)

        val finalFileId = if (resolvedFileId != null) {
            updateMultipartFile(accessToken, resolvedFileId, jsonContent)
        } else {
            createMultipartFile(accessToken, resolvedFolderId, jsonContent)
        }
        DriveSyncLocation(resolvedFolderId, finalFileId)
    }

    private fun resolveOrCreateFolder(accessToken: String, cachedFolderId: String?): String {
        if (!cachedFolderId.isNullOrBlank() && fileExists(accessToken, cachedFolderId)) {
            return cachedFolderId
        }
        val query = "name = '$FOLDER_NAME' and mimeType = '$FOLDER_MIME' and trashed = false"
        val found = searchFirstFileId(accessToken, query)
        if (found != null) return found

        val metadata = JSONObject()
            .put("name", FOLDER_NAME)
            .put("mimeType", FOLDER_MIME)
            .toString()

        val conn = openConnection(DRIVE_FILES_URL, "POST", accessToken)
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        conn.doOutput = true
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(metadata) }
        val responseBody = readResponse(conn)
        return JSONObject(responseBody).getString("id")
    }

    private fun resolveFileId(accessToken: String, folderId: String, cachedFileId: String?): String? {
        if (!cachedFileId.isNullOrBlank() && fileExists(accessToken, cachedFileId)) {
            return cachedFileId
        }
        val query = "name = '$FILE_NAME' and '$folderId' in parents and trashed = false"
        return searchFirstFileId(accessToken, query)
    }

    private fun searchFirstFileId(accessToken: String, query: String): String? {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "$DRIVE_FILES_URL?q=$encoded&fields=files(id,name,modifiedTime)&pageSize=1&spaces=drive"
        val conn = openConnection(url, "GET", accessToken)
        val body = readResponse(conn)
        val files = JSONObject(body).optJSONArray("files") ?: return null
        if (files.length() == 0) return null
        return files.getJSONObject(0).getString("id")
    }

    private fun fileExists(accessToken: String, fileId: String): Boolean {
        return runCatching {
            val url = "$DRIVE_FILES_URL/$fileId?fields=id,trashed"
            val conn = openConnection(url, "GET", accessToken)
            if (conn.responseCode !in 200..299) return false
            val obj = JSONObject(readResponse(conn))
            !obj.optBoolean("trashed", false)
        }.getOrDefault(false)
    }

    private fun downloadFileContent(accessToken: String, fileId: String): String {
        val url = "$DRIVE_FILES_URL/$fileId?alt=media"
        val conn = openConnection(url, "GET", accessToken)
        return readResponse(conn)
    }

    private fun createMultipartFile(accessToken: String, folderId: String, jsonContent: String): String {
        val boundary = "ariexpense_boundary_${System.currentTimeMillis()}"
        val metadata = JSONObject()
            .put("name", FILE_NAME)
            .put("parents", org.json.JSONArray().put(folderId))
            .put("mimeType", "application/json")
            .toString()

        val payload = buildMultipartBody(boundary, metadata, jsonContent)
        val url = "$DRIVE_UPLOAD_URL?uploadType=multipart&fields=id"
        val conn = openConnection(url, "POST", accessToken)
        conn.setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
        conn.doOutput = true
        conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
        val responseBody = readResponse(conn)
        return JSONObject(responseBody).getString("id")
    }

    private fun updateMultipartFile(accessToken: String, fileId: String, jsonContent: String): String {
        val boundary = "ariexpense_boundary_${System.currentTimeMillis()}"
        val metadata = JSONObject()
            .put("name", FILE_NAME)
            .put("mimeType", "application/json")
            .toString()

        val payload = buildMultipartBody(boundary, metadata, jsonContent)
        val url = "$DRIVE_UPLOAD_URL/$fileId?uploadType=multipart&fields=id"
        val conn = openConnection(url, "PATCH", accessToken)
        conn.setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
        conn.doOutput = true
        conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
        val responseBody = readResponse(conn)
        return JSONObject(responseBody).getString("id")
    }

    private fun buildMultipartBody(boundary: String, metadataJson: String, contentJson: String): String {
        return buildString {
            append("--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadataJson)
            append("\r\n--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(contentJson)
            append("\r\n--$boundary--\r\n")
        }
    }

    private fun openConnection(urlString: String, method: String, accessToken: String): HttpURLConnection {
        val conn = URL(urlString).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 15_000
        conn.readTimeout = 20_000
        conn.setRequestProperty("Authorization", "Bearer $accessToken")
        conn.setRequestProperty("Accept", "application/json")
        return conn
    }

    private fun readResponse(conn: HttpURLConnection): String {
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader(Charsets.UTF_8)?.use(BufferedReader::readText).orEmpty()
        if (code !in 200..299) {
            throw IllegalStateException("Google Drive API error ($code): ${text.take(240)}")
        }
        return text
    }
}
