package com.mstudio.mawaqit.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/** Ayah tafsir (تفسير الميسر) fetched once and cached on the device. */
object Tafsir {
    suspend fun get(context: Context, surah: Int, ayah: Int): String = withContext(Dispatchers.IO) {
        Store.db.tafsir(surah, ayah)?.let { if (it.isNotBlank()) return@withContext it }
        try {
            val conn = URL("https://api.alquran.cloud/v1/ayah/$surah:$ayah/ar.muyassar").openConnection() as HttpURLConnection
            conn.connectTimeout = 12000
            conn.readTimeout = 15000
            val body = try {
                if (conn.responseCode in 200..299) {
                    BufferedReader(InputStreamReader(conn.inputStream, "UTF-8")).use { it.readText() }
                } else {
                    ""
                }
            } finally {
                conn.disconnect()
            }
            val text = JSONObject(body).optJSONObject("data")?.optString("text").orEmpty()
            if (text.isBlank()) return@withContext "مش عارفين نجيب التفسير دلوقتي. اتأكد من النت وجرّب تاني."
            Store.db.saveTafsir(surah, ayah, text)
            text
        } catch (t: Throwable) {
            "مش عارفين نجيب التفسير دلوقتي. اتأكد من النت وجرّب تاني."
        }
    }
}
