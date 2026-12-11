package com.ledgerline.journal.data.repo

import android.content.Context
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.ledgerline.journal.data.model.Trade
import com.ledgerline.journal.data.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class DriveBackupData(
    val profile: UserProfile,
    val trades: List<Trade>,
    val exportedAtMillis: Long,
)

/**
 * Backs up and restores the user's Ledgerline journal (profile + trades) to their personal
 * Google Drive `appDataFolder` using the Google Drive REST API v3.
 */
class GoogleDriveSyncRepository(
    private val context: Context,
) {
    companion object {
        private const val BACKUP_FILE_NAME = "ledgerline_journal_backup.json"
        private const val DRIVE_SCOPE = "oauth2:https://www.googleapis.com/auth/drive.appdata"
        private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
    }

    fun isDriveAccountAvailable(): Boolean {
        val account = GoogleSignIn.getLastSignedInAccount(context) ?: return false
        return account.account != null
    }

    suspend fun backupToDrive(profile: UserProfile, trades: List<Trade>): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val token = getAccessToken()
                val payload = serializeBackup(profile, trades)
                val existingFileId = findBackupFileId(token)

                if (existingFileId != null) {
                    updateFile(token, existingFileId, payload)
                } else {
                    createFile(token, payload)
                }
                "Backed up ${trades.size} trades to Google Drive"
            }
        }

    suspend fun restoreFromDrive(): Result<DriveBackupData> =
        withContext(Dispatchers.IO) {
            runCatching {
                val token = getAccessToken()
                val fileId = findBackupFileId(token)
                    ?: throw IllegalStateException("No Ledgerline backup found on Google Drive")
                val jsonText = downloadFile(token, fileId)
                deserializeBackup(jsonText)
            }
        }

    private fun getAccessToken(): String {
        val lastAccount = GoogleSignIn.getLastSignedInAccount(context)
            ?: throw IllegalStateException("Sign in with Google to use Google Drive backup")
        val account = lastAccount.account
            ?: throw IllegalStateException("Google account details unavailable")
        return GoogleAuthUtil.getToken(context, account, DRIVE_SCOPE)
    }

    private fun findBackupFileId(token: String): String? {
        val query = URLEncoder.encode("name = '$BACKUP_FILE_NAME' and trashed = false", "UTF-8")
        val url = URL("$DRIVE_FILES_URL?spaces=appDataFolder&q=$query&fields=files(id,name,modifiedTime)")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Authorization", "Bearer $token")
            connectTimeout = 15_000
            readTimeout = 15_000
        }
        return try {
            val code = conn.responseCode
            val body = readStream(if (code in 200..299) conn.inputStream else conn.errorStream)
            if (code !in 200..299) {
                throw IllegalStateException("Google Drive query failed ($code): $body")
            }
            val files = JSONObject(body).optJSONArray("files") ?: return null
            if (files.length() == 0) null else files.getJSONObject(0).getString("id")
        } finally {
            conn.disconnect()
        }
    }

    private fun createFile(token: String, jsonPayload: String) {
        val boundary = "ledgerline_boundary_${System.currentTimeMillis()}"
        val metadata = JSONObject()
            .put("name", BACKUP_FILE_NAME)
            .put("parents", JSONArray().put("appDataFolder"))
            .toString()

        val multipartBody = buildString {
            append("--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadata)
            append("\r\n--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(jsonPayload)
            append("\r\n--$boundary--\r\n")
        }

        val url = URL("$DRIVE_UPLOAD_URL?uploadType=multipart")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            connectTimeout = 20_000
            readTimeout = 20_000
        }
        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(multipartBody) }
            val code = conn.responseCode
            if (code !in 200..299) {
                val err = readStream(conn.errorStream)
                throw IllegalStateException("Google Drive upload failed ($code): $err")
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun updateFile(token: String, fileId: String, jsonPayload: String) {
        val url = URL("$DRIVE_UPLOAD_URL/$fileId?uploadType=media")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "PATCH"
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            connectTimeout = 20_000
            readTimeout = 20_000
        }
        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(jsonPayload) }
            val code = conn.responseCode
            if (code !in 200..299) {
                val err = readStream(conn.errorStream)
                throw IllegalStateException("Google Drive update failed ($code): $err")
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun downloadFile(token: String, fileId: String): String {
        val url = URL("$DRIVE_FILES_URL/$fileId?alt=media")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Authorization", "Bearer $token")
            connectTimeout = 20_000
            readTimeout = 20_000
        }
        return try {
            val code = conn.responseCode
            val body = readStream(if (code in 200..299) conn.inputStream else conn.errorStream)
            if (code !in 200..299) {
                throw IllegalStateException("Google Drive download failed ($code): $body")
            }
            body
        } finally {
            conn.disconnect()
        }
    }

    private fun readStream(stream: java.io.InputStream?): String {
        if (stream == null) return ""
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
    }

    private fun serializeBackup(profile: UserProfile, trades: List<Trade>): String = JournalBackupCodec.encode(profile, trades)

    private fun deserializeBackup(jsonText: String): DriveBackupData = JournalBackupCodec.decode(jsonText)
}
