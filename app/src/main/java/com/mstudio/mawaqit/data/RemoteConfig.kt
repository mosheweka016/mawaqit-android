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
    /** Newest published release of the public repo: the second place the newest build is read from. */
    const val URL_LATEST = "https://api.github.com/repos/mosheweka016/mawaqit-android/releases/latest"
    private const val MIN_REFRESH_MS = 15 * 60 * 1000L
    /** A cached maintenance flag older than this is ignored, so a failed check cannot brick the app. */
    private const val MAX_CACHE_MS = 24 * 60 * 60 * 1000L
    /** A stored "newest build" answer is trusted for this long; after that a failed check is ignored. */
    private const val LATEST_TRUST_MS = 24 * 60 * 60 * 1000L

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
    /** Newest published build, and the direct APK link for it. */
    var latestVersionCode by mutableStateOf(0)
    var latestVersionName by mutableStateOf("")
    var latestApkUrl by mutableStateOf("")
    /** When the newest-build information was last confirmed. */
    var latestCheckedAt by mutableStateOf(0L)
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
        latestVersionCode = prefs.getInt("cfg_latest_code", 0)
        latestVersionName = prefs.getString("cfg_latest_name", "") ?: ""
        latestApkUrl = prefs.getString("cfg_latest_apk", "") ?: ""
        latestCheckedAt = prefs.getLong("cfg_latest_at", 0L)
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
            // The newest-build check gets its own chance, and only a success updates the stored answer.
            refreshLatest(context)
            return@withContext false
        }
        return@withContext try {
            val json = JSONObject(body)
            maintenance = json.optBoolean("maintenance", false)
            maintenanceMessage = json.optString("maintenance_message", maintenanceMessage).ifBlank { maintenanceMessage }
            minVersion = json.optInt("min_supported_version", 0)
            updateMessage = json.optString("update_message", updateMessage).ifBlank { updateMessage }
            updateUrl = json.optString("update_url", updateUrl).ifBlank { updateUrl }
            val remoteCode = json.optInt("latest_version_code", 0)
            val remoteApk = json.optString("latest_apk_url", "").ifBlank { "" }
            if (remoteCode > 0) {
                latestVersionCode = remoteCode
                latestVersionName = json.optString("latest_version_name", "").ifBlank { "" }
                if (remoteApk.isNotBlank()) latestApkUrl = remoteApk
                latestCheckedAt = System.currentTimeMillis()
            }
            checkedAt = System.currentTimeMillis()
            if (latestVersionCode == 0 && latestVersionName.isBlank()) {
                // The config file can lag behind a release; the public releases API is the backup.
                refreshLatest(context)
            }
            lastResult = if (maintenance) "تم — وضع الصيانة مفعّل" else "تم — التطبيق شغال عادي"
            val prefs = context.getSharedPreferences("mawaqit", Context.MODE_PRIVATE)
            prefs.edit()
                .putLong("cfg_at", checkedAt)
                .putBoolean("cfg_maint", maintenance)
                .putString("cfg_maint_msg", maintenanceMessage)
                .putInt("cfg_min_ver", minVersion)
                .putString("cfg_upd_msg", updateMessage)
                .putString("cfg_upd_url", updateUrl)
                .putInt("cfg_latest_code", latestVersionCode)
                .putString("cfg_latest_name", latestVersionName)
                .putString("cfg_latest_apk", latestApkUrl)
                .putLong("cfg_latest_at", latestCheckedAt)
                .apply()
            true
        } catch (t: Throwable) {
            lastResult = "الملف وصل بس مش مقروء"
            false
        }
    }

    /**
     * Reads the newest published release from the public repo. A failure here never changes the
     * stored answer: the last good result stays valid for [LATEST_TRUST_MS] and then is ignored.
     */
    private fun refreshLatest(context: Context) {
        val body = fetchJson(URL_LATEST, useApi = false) ?: return
        try {
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "").trim().removePrefix("v").removePrefix("V")
            val assets = json.optJSONArray("assets")
            var apk = ""
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.optJSONObject(i) ?: continue
                    val name = a.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apk = a.optString("browser_download_url", "")
                        if (apk.isNotBlank()) break
                    }
                }
            }
            if (tag.isBlank()) return
            latestVersionName = tag
            if (apk.isNotBlank()) latestApkUrl = apk
            latestCheckedAt = System.currentTimeMillis()
            val prefs = context.getSharedPreferences("mawaqit", Context.MODE_PRIVATE)
            prefs.edit()
                .putString("cfg_latest_name", latestVersionName)
                .putString("cfg_latest_apk", latestApkUrl)
                .putLong("cfg_latest_at", latestCheckedAt)
                .apply()
        } catch (t: Throwable) {
            Log.w("RemoteConfig", "latest release unreadable: ${t.message}")
        }
    }

    /** Compares two dotted version names; returns true when [local] is older than [remote]. */
    private fun olderThan(local: String, remote: String): Boolean {
        fun parts(v: String): List<Int> =
            v.split('.', '-', '+').mapNotNull { it.takeWhile { c -> c.isDigit() }.toIntOrNull() }
        val a = parts(local)
        val b = parts(remote)
        if (a.isEmpty() || b.isEmpty()) return false
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x < y
        }
        return false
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

    /**
     * True when this build is older than the newest published one, or older than the minimum the
     * remote config still supports. The answer only uses a check that succeeded within
     * [LATEST_TRUST_MS]; a failed or stale check never locks anyone out.
     */
    fun needsUpdate(versionCode: Int, versionName: String = ""): Boolean {
        if (minVersion > 0 && versionCode < minVersion) return true
        val fresh = latestCheckedAt > 0 && System.currentTimeMillis() - latestCheckedAt < LATEST_TRUST_MS
        if (!fresh) return false
        if (latestVersionCode > 0 && versionCode < latestVersionCode) return true
        if (versionName.isNotBlank() && latestVersionName.isNotBlank()) {
            return olderThan(versionName, latestVersionName)
        }
        return false
    }

    /** A short label for the update screen: the version the user has to install. */
    fun latestLabel(): String =
        if (latestVersionName.isNotBlank()) latestVersionName else if (latestVersionCode > 0) latestVersionCode.toString() else ""
}
