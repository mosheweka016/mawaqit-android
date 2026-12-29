package com.mstudio.mawaqit.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    const val URL_MAIN = "https://raw.githubusercontent.com/mosheweka016/mawaqit-config/main/config.json"
    private const val MIN_REFRESH_MS = 6 * 60 * 60 * 1000L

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

    fun loadCached(context: Context) {
        val prefs = context.getSharedPreferences("mawaqit", Context.MODE_PRIVATE)
        checkedAt = prefs.getLong("cfg_at", 0L)
        maintenance = prefs.getBoolean("cfg_maint", false)
        maintenanceMessage = prefs.getString("cfg_maint_msg", maintenanceMessage) ?: maintenanceMessage
        minVersion = prefs.getInt("cfg_min_ver", 0)
        updateMessage = prefs.getString("cfg_upd_msg", updateMessage) ?: updateMessage
        updateUrl = prefs.getString("cfg_upd_url", updateUrl) ?: updateUrl
    }

    /** Fetches the file; returns true when it got a usable answer. Never throws. */
    suspend fun refresh(context: Context, force: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        if (!force && System.currentTimeMillis() - checkedAt < MIN_REFRESH_MS) return@withContext false
        try {
            val conn = URL(URL_MAIN).openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.setRequestProperty("Cache-Control", "no-cache")
            val body = try {
                if (conn.responseCode in 200..299) {
                    BufferedReader(InputStreamReader(conn.inputStream, "UTF-8")).use { it.readText() }
                } else {
                    ""
                }
            } finally {
                conn.disconnect()
            }
            if (body.isBlank()) return@withContext false
            val json = JSONObject(body)
            maintenance = json.optBoolean("maintenance", false)
            maintenanceMessage = json.optString("maintenance_message", maintenanceMessage).ifBlank { maintenanceMessage }
            minVersion = json.optInt("min_supported_version", 0)
            updateMessage = json.optString("update_message", updateMessage).ifBlank { updateMessage }
            updateUrl = json.optString("update_url", updateUrl).ifBlank { updateUrl }
            checkedAt = System.currentTimeMillis()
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
            false
        }
    }

    fun needsUpdate(versionCode: Int): Boolean = minVersion > 0 && versionCode < minVersion
}
