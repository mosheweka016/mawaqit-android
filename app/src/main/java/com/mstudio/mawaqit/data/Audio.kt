package com.mstudio.mawaqit.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Recitation files kept on the device so a surah plays without a connection. */
object Audio {
    fun folder(context: Context): File = File(context.filesDir, "quran").apply { if (!exists()) mkdirs() }

    fun file(context: Context, surah: Int): File = File(folder(context), "$surah.mp3")

    fun isDownloaded(context: Context, surah: Int): Boolean {
        val f = file(context, surah)
        return f.exists() && f.length() > 50_000L
    }

    fun downloadedCount(context: Context): Int = folder(context).listFiles()?.count { it.length() > 50_000L } ?: 0

    fun delete(context: Context, surah: Int) {
        try { file(context, surah).delete() } catch (t: Throwable) {}
    }

    /** Downloads one surah; returns true when the file is ready to play offline. */
    suspend fun download(context: Context, surah: Int, sources: List<String>): Boolean = withContext(Dispatchers.IO) {
        for (url in sources) {
            val target = file(context, surah)
            val temp = File(folder(context), "$surah.part")
            try {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 15000
                conn.readTimeout = 30000
                conn.instanceFollowRedirects = true
                if (conn.responseCode !in 200..299) {
                    conn.disconnect()
                    continue
                }
                conn.inputStream.use { input ->
                    temp.outputStream().use { output -> input.copyTo(output) }
                }
                conn.disconnect()
                if (temp.length() > 50_000L) {
                    if (target.exists()) target.delete()
                    if (temp.renameTo(target)) return@withContext true
                }
                temp.delete()
            } catch (t: Throwable) {
                try { temp.delete() } catch (t2: Throwable) {}
            }
        }
        false
    }
}
