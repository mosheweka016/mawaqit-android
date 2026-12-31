package com.mstudio.mawaqit.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Recitation files kept on the device so a surah plays without a connection. */
object Audio {
    fun root(context: Context): File = File(context.filesDir, "quran").apply { if (!exists()) mkdirs() }

    fun folder(context: Context, reciterId: String): File =
        File(root(context), reciterId).apply { if (!exists()) mkdirs() }

    fun file(context: Context, reciterId: String, surah: Int): File =
        File(folder(context, reciterId), "$surah.mp3")

    fun isDownloaded(context: Context, reciterId: String, surah: Int): Boolean {
        val f = file(context, reciterId, surah)
        return f.exists() && f.length() > 50_000L
    }

    /** True when the device currently has a network that can reach the internet. */
    fun hasNetwork(context: Context): Boolean = try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val active = cm.activeNetwork
        val caps = if (active != null) cm.getNetworkCapabilities(active) else null
        caps != null && caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (t: Throwable) {
        true
    }

    fun count(context: Context, reciterId: String): Int =
        folder(context, reciterId).listFiles()?.count { it.name.endsWith(".mp3") && it.length() > 50_000L } ?: 0

    fun sizeBytes(context: Context, reciterId: String): Long =
        folder(context, reciterId).listFiles()?.filter { it.name.endsWith(".mp3") }?.sumOf { it.length() } ?: 0L

    fun delete(context: Context, reciterId: String, surah: Int) {
        try { file(context, reciterId, surah).delete() } catch (t: Throwable) {}
    }

    fun deleteAll(context: Context, reciterId: String) {
        try { folder(context, reciterId).listFiles()?.forEach { it.delete() } } catch (t: Throwable) {}
    }

    /** Downloads one surah; returns true when the file is ready to play offline. */
    suspend fun download(context: Context, reciterId: String, surah: Int, url: String): Boolean =
        withContext(Dispatchers.IO) {
            val target = file(context, reciterId, surah)
            if (target.exists() && target.length() > 50_000L) return@withContext true
            val temp = File(folder(context, reciterId), "$surah.part")
            try {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 15000
                conn.readTimeout = 40000
                conn.instanceFollowRedirects = true
                conn.setRequestProperty("User-Agent", "Mawaqit/1.8")
                if (conn.responseCode !in 200..299) {
                    conn.disconnect()
                    return@withContext false
                }
                conn.inputStream.use { input ->
                    temp.outputStream().use { output -> input.copyTo(output) }
                }
                conn.disconnect()
                if (temp.length() > 50_000L) {
                    if (target.exists()) target.delete()
                    return@withContext temp.renameTo(target)
                }
                temp.delete()
                false
            } catch (t: Throwable) {
                try { temp.delete() } catch (t2: Throwable) {}
                false
            }
        }
}
