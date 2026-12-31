package com.mstudio.mawaqit.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.util.Log
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Small public JSON file the developer can edit to put the app into maintenance
 * or force an update. The last good copy is cached, and any failure is ignored:
 * the app never blocks because the file is missing or the network is down.
 */
object RemoteConfig {
    const val URL_RAW = "https://raw.githubusercontent.com/mosheweka016/mawaqit-config/main/config.json"
    /** The API endpoint is not served from the raw CDN cache, so it reflects a new commit immediately. */
    const val URL_API = "https://api.github.com/repos/mosheweka016/mawaqit-config/contents/config.json"
    const val URL_MAIN = URL_RAW
    private const val MIN_REFRESH_MS = 15 * 60 * 1000L
    /** A cached maintenance flag older than this is ignored, so a failed check cannot brick the app. */
    private const val MAX_CACHE_MS = 24 * 60 * 60 * 1000L

    var maintenance by mutableStateOf(false)
        private set
    var maintenanceMessage by mutableStateOf("التطبيق تحت صيانة سريعة. جرّب تاني بعد شوية.")
        private set
    var minVersion by mutableStateOf(0)
        private set
    var updateMessage by mutableStateOf("في نسخة أحدث من مواقيت. حدّث التطبيق عشان يشتغل.")
        private set
    var updateUrl by mutableStateOf("https://github.com/mosheweka016/mawaqit-android/releases")
        private set
    var checkedAt by mutableStateOf(0L)
        private set
    /** Diagnostics shown in Settings so a real device can tell us what happened. */
    var lastResult by mutableStateOf("لسه محصلش فحص")
        private set
    var lastSource by mutableStateOf("")
        private set

    fun loadCached(context: Context) {
        val prefs = context.getSharedPreferences("mawaqit", Context.MODE_PRIVATE)
        checkedAt = prefs.getLong("cfg_at", 0L)
        val fresh = System.currentTimeMillis() - checkedAt < MAX_CACHE_MS
        maintenance = fresh && prefs.getBoolean("cfg_maint", false)
        maintenanceMessage = prefs.getString("cfg_maint_msg", maintenanceMessage) ?: maintenanceMessage
        minVersion = prefs.getInt("cfg_min_ver", 0)
        updateMessage = prefs.getString("cfg_upd_msg", updateMessage) ?: updateMessage
        updateUrl = prefs.getString("cfg_upd_url", updateUrl) ?: updateUrl
    }

    /** Fetches the config; returns true when it got a usable answer. Never throws. */
    suspend fun refresh(context: Context, force: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        if (!force && System.currentTimeMillis() - checkedAt < MIN_REFRESH_MS) {
            lastResult = "آخر فحص قريب — مفيش محاولة جديدة"
            return@withContext false
        }
        val viaApi = fetchJson(URL_API, useApi = true)
        val body = if (viaApi != null) {
            lastSource = "api"
            viaApi
        } else {
            val viaRaw = fetchJson(URL_RAW + "?t=" + (System.currentTimeMillis() / 60000), useApi = false)
            if (viaRaw != null) lastSource = "raw"
            viaRaw
        }
        if (body == null) {
            lastResult = "فشل الاتصال بالملف"
            Log.w("RemoteConfig", "config fetch failed")
            return@withContext false
        }
        return@withContext try {
            val json = JSONObject(body)
            maintenance = json.optBoolean("maintenance", false)
            maintenanceMessage = json.optString("maintenance_message", maintenanceMessage).ifBlank { maintenanceMessage }
            minVersion = json.optInt("min_supported_version", 0)
            updateMessage = json.optString("update_message", updateMessage).ifBlank { updateMessage }
            updateUrl = json.optString("update_url", updateUrl).ifBlank { updateUrl }
            checkedAt = System.currentTimeMillis()
            lastResult = if (maintenance) "تم — وضع الصيانة مفعّل" else "تم — التطبيق شغال عادي"
            val prefs = context.getSharedPreferences("mawaqit", Context.MODE_PRIVATE)
            prefs.edit()
                .putLong("cfg_at", checkedAt)
                .putBoolean("cfg_maint", maintenance)
                .putString("cfg_maint_msg", maintenanceMessage)
                .putInt("cfg_min_ver", minVersion)
                .putString("cfg_upd_msg", updateMessage)
                .putString("cfg_upd_url", updateUrl)
                .apply()
            true
        } catch (t: Throwable) {
            lastResult = "الملف وصل بس مش مقروء"
            false
        }
    }

    private fun fetchJson(url: String, useApi: Boolean): String? {
        return try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.setRequestProperty("Cache-Control", "no-cache")
            conn.setRequestProperty("Accept", if (useApi) "application/vnd.github+json" else "application/json")
            val text = try {
                if (conn.responseCode in 200..299) {
                    BufferedReader(InputStreamReader(conn.inputStream, "UTF-8")).use { it.readText() }
                } else {
                    null
                }
            } finally {
                conn.disconnect()
            }
            if (text.isNullOrBlank()) return null
            if (!useApi) return text
            // The contents API wraps the file as base64 with newlines.
            val content = JSONObject(text).optString("content", "")
            if (content.isBlank()) return null
            val clean = content.replace("\n", "").replace("\r", "")
            String(android.util.Base64.decode(clean, android.util.Base64.DEFAULT), Charsets.UTF_8)
        } catch (t: Throwable) {
            null
        }
    }

    fun needsUpdate(versionCode: Int): Boolean = minVersion > 0 && versionCode < minVersion
}
