package com.example.data.remote

import android.net.Uri
import com.example.data.MediaAttachment
import com.example.data.SavedNotification
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class ApiResult<T>(
    val ok: Boolean,
    val data: T? = null,
    val error: String = "",
)

/**
 * Communicates with the user-deployed Google Apps Script Web App backend over HTTPS.
 * Strictly validates that the endpoint is a Google Apps Script HTTPS URL and never logs payloads.
 */
class GoogleSheetsApiClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Suppress("unused")
    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun isValidAppsScriptUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return false
        return try {
            val uri = Uri.parse(trimmed)
            val host = uri.host?.lowercase().orEmpty()
            uri.scheme.equals("https", ignoreCase = true) &&
                (host == "script.google.com" || host == "script.googleusercontent.com") &&
                uri.path?.contains("/macros/") == true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun healthCheck(webAppUrl: String): ApiResult<String> {
        val body = JSONObject().apply {
            put("action", "healthCheck")
        }
        return postJson(webAppUrl, body) { json ->
            json.optString("status", "OK")
        }
    }

    suspend fun initializeSheets(webAppUrl: String): ApiResult<String> {
        val body = JSONObject().apply {
            put("action", "initializeSheets")
        }
        return postJson(webAppUrl, body) { json ->
            json.optString("message", "Sheets initialized")
        }
    }

    suspend fun saveNotification(
        webAppUrl: String,
        item: SavedNotification,
    ): ApiResult<String> {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)
        val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        val receivedDate = Date(item.timestamp)

        val payload = JSONObject().apply {
            put("notification_id", item.notificationId)
            put("package_name", item.packageName)
            put("app_name", item.appName)
            put("notification_title", item.title)
            put("notification_text", item.text)
            put("big_text", item.bigText)
            put("sub_text", item.subText)
            put("summary_text", item.summaryText)
            put("conversation_data", item.conversationData)
            put("notification_category", item.category)
            put("received_at", isoFmt.format(receivedDate))
            put("received_date", dateFmt.format(receivedDate))
            put("received_time", timeFmt.format(receivedDate))
            put("media_available", item.mediaAvailable)
            put("media_count", item.mediaCount)
            put("sync_status", "SYNCED")
            put("delete_at", if (item.deleteAt > 0L) isoFmt.format(Date(item.deleteAt)) else "")
            put("device_id", item.deviceId)
            put("created_at", isoFmt.format(Date(item.createdAt)))
        }
        val body = JSONObject().apply {
            put("action", "saveNotification")
            put("data", payload)
        }
        return postJson(webAppUrl, body) { json ->
            json.optString("notification_id", item.notificationId)
        }
    }

    suspend fun saveMediaMetadata(
        webAppUrl: String,
        media: MediaAttachment,
    ): ApiResult<String> {
        val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        val payload = JSONObject().apply {
            put("media_id", media.mediaId)
            put("notification_id", media.notificationId)
            put("app_name", media.appName)
            put("original_filename", media.originalFileName)
            put("mime_type", media.mimeType)
            put("file_size", media.fileSize)
            put("upload_timestamp", if (media.uploadedAt > 0L) isoFmt.format(Date(media.uploadedAt)) else isoFmt.format(Date()))
            put("delete_timestamp", if (media.deleteAt > 0L) isoFmt.format(Date(media.deleteAt)) else "")
            put("upload_status", media.uploadStatus)
        }
        val body = JSONObject().apply {
            put("action", "saveMediaMetadata")
            put("data", payload)
        }
        return postJson(webAppUrl, body) { json ->
            json.optString("media_id", media.mediaId)
        }
    }

    suspend fun syncRetentionSetting(
        webAppUrl: String,
        retentionKey: String,
    ): ApiResult<String> {
        val body = JSONObject().apply {
            put("action", "saveSetting")
            put("setting_key", "retention_policy")
            put("setting_value", retentionKey)
        }
        return postJson(webAppUrl, body) { it.optString("status", "OK") }
    }

    suspend fun triggerCloudCleanup(webAppUrl: String): ApiResult<Pair<Int, Int>> {
        val body = JSONObject().apply {
            put("action", "deleteExpiredRecords")
        }
        return postJson(webAppUrl, body) { json ->
            val data = json.optJSONObject("data") ?: json
            data.optInt("deleted_notifications", 0) to data.optInt("deleted_media", 0)
        }
    }

    private suspend fun <T> postJson(
        webAppUrl: String,
        body: JSONObject,
        parser: (JSONObject) -> T,
    ): ApiResult<T> = withContext(Dispatchers.IO) {
        if (!isValidAppsScriptUrl(webAppUrl)) {
            return@withContext ApiResult(ok = false, error = "Invalid Google Apps Script HTTPS URL")
        }
        try {
            val request = Request.Builder()
                .url(webAppUrl.trim())
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext ApiResult(
                        ok = false,
                        error = "HTTP ${response.code}: ${response.message}",
                    )
                }
                val json = JSONObject(raw)
                val success = json.optBoolean("ok", json.optBoolean("success", false))
                if (!success) {
                    val err = json.optString("error", "Remote API rejected request")
                    return@withContext ApiResult(ok = false, error = err)
                }
                ApiResult(ok = true, data = parser(json))
            }
        } catch (e: Exception) {
            ApiResult(ok = false, error = e.localizedMessage ?: "Network error")
        }
    }
}
