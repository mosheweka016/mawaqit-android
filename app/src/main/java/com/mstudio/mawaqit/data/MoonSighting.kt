package com.mstudio.mawaqit.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Moon-visibility maps published by the Islamic Crescents' Observation Project
 * (ICOP) on astronomycenter.net. The site has one page per Hijri month: it holds
 * the central conjunction, the visibility map for the two evenings, and the
 * announced start of the month.
 *
 * The map is downloaded once per month and kept on the device, so the screen keeps
 * showing the last saved copy (with its date) when there is no network. If the
 * page or the image cannot be fetched, the screen falls back to the source link.
 */
object MoonSighting {
    const val SOURCE = "مركز الفلك الدولي — المشروع الإسلامي لرصد الأهلة"
    const val BASE = "https://www.astronomycenter.net/icop/"
    private const val UA = "Mozilla/5.0 (Linux; Android 13; Mawaqit) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36"

    /** Page file names the site uses, one per Hijri month. */
    private val slugs = listOf("muh", "saf", "rab1", "rab2", "jum1", "jum2", "raj", "sha", "ram", "shaw", "dhulq", "dhulh")

    data class Shot(val caption: String, val bitmap: Bitmap?)

    data class Map(
        val year: Int,
        val month: Int,
        val pageUrl: String,
        val shots: List<Shot>,
        val conjunction: String?,
        val monthStart: String?,
        val savedAt: Long,
        val fromCache: Boolean,
        val error: String? = null
    )

    fun pageUrl(year: Int, month: Int): String {
        val slug = slugs[(month - 1).coerceIn(0, 11)]
        return BASE + slug + (year % 100).toString().padStart(2, '0') + ".html"
    }

    private fun dir(ctx: Context): File = File(ctx.filesDir, "moonmap").apply { mkdirs() }
    private fun metaFile(ctx: Context, year: Int, month: Int) = File(dir(ctx), "y${year}m${month}.json")
    private fun imgFile(ctx: Context, year: Int, month: Int, index: Int) = File(dir(ctx), "y${year}m${month}_$index.img")

    /** Cached copy for the month, or null when nothing usable is stored. */
    fun cached(ctx: Context, year: Int, month: Int): Map? {
        val meta = metaFile(ctx, year, month)
        if (!meta.exists()) return null
        return try {
            val json = JSONObject(meta.readText())
            val caps = json.optJSONArray("caps") ?: JSONArray()
            val shots = (0 until caps.length()).mapNotNull { i ->
                val bmp = decode(imgFile(ctx, year, month, i))
                if (bmp == null) null else Shot(caps.optString(i), bmp)
            }
            Map(
                year = year,
                month = month,
                pageUrl = json.optString("page", pageUrl(year, month)),
                shots = shots,
                conjunction = json.optString("conj").ifBlank { null },
                monthStart = json.optString("start").ifBlank { null },
                savedAt = json.optLong("at", 0L),
                fromCache = true
            )
        } catch (t: Throwable) {
            Log.w("MoonSighting", "cache unreadable: ${t.message}")
            null
        }
    }

    /**
     * Loads the month: the saved copy when it exists, otherwise a fresh download.
     * A failed download still returns the saved copy when there is one.
     */
    suspend fun load(ctx: Context, year: Int, month: Int, force: Boolean = false): Map =
        withContext(Dispatchers.IO) {
            if (!force) cached(ctx, year, month)?.let { return@withContext it }
            val url = pageUrl(year, month)
            try {
                val html = httpText(url) ?: throw IllegalStateException("page")
                // The site keeps a placeholder page ("هلال هذا الشهر") for months it has not
                // published yet; never show a map for a month the page does not name.
                val monthName = Hijri.monthName(month)
                if (!html.contains(monthName)) {
                    throw IllegalStateException("page does not cover $monthName")
                }
                val parsed = parse(html)
                val shots = ArrayList<Shot>()
                parsed.shots.take(2).forEachIndexed { i, shot ->
                    val bytes = httpBytes(shot.url)
                    val file = imgFile(ctx, year, month, i)
                    if (bytes != null) {
                        file.writeBytes(bytes)
                        decode(file)?.let { shots.add(Shot(shot.caption, it)) }
                    }
                }
                val savedAt = System.currentTimeMillis()
                val json = JSONObject()
                    .put("at", savedAt)
                    .put("page", url)
                    .put("conj", parsed.conjunction ?: "")
                    .put("start", parsed.monthStart ?: "")
                    .put("caps", JSONArray(shots.map { it.caption }))
                // Only remember a month that actually had a map, so a later visit retries.
                if (shots.isNotEmpty()) metaFile(ctx, year, month).writeText(json.toString())
                Map(year, month, url, shots, parsed.conjunction, parsed.monthStart, savedAt, false)
            } catch (t: Throwable) {
                Log.w("MoonSighting", "load failed: ${t.message}")
                val msg = "مش عارفين نحمّل خريطة الشهر ده دلوقتي"
                cached(ctx, year, month)?.copy(error = msg) ?: Map(
                    year = year, month = month, pageUrl = url, shots = emptyList(),
                    conjunction = null, monthStart = null, savedAt = 0L, fromCache = false, error = msg
                )
            }
        }

    // ---- parsing -------------------------------------------------------------

    /** A map image as it appears on the page, before it is downloaded. */
    private class Raw(val url: String, val caption: String)

    private class Parsed(val shots: List<Raw>, val conjunction: String?, val monthStart: String?)

    private fun parse(html: String): Parsed {
        val imgRe = Regex("""<img[^>]+src\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        val shots = imgRe.findAll(html).mapNotNull { m ->
            val src = m.groupValues[1]
            if (!Regex("""_\d\.(gif|png|jpe?g)$""", RegexOption.IGNORE_CASE).containsMatchIn(src)) return@mapNotNull null
            val before = text(html.substring(maxOf(0, m.range.first - 200), m.range.first))
            val caption = before.takeLast(60).trim()
            Raw(abs(src), if (caption.any { it.isDigit() }) caption else "")
        }.distinctBy { it.url }.toList()

        val conjunction = after(html, "سيحدث الاقتران المركزي", 300)
            ?.let { cut(it, listOf("بمشيئة", "بإذن الله", "والله أعلم")) }
        val monthStart = after(html, "بداية الشهر في النطاق الشرقي", 320)
            ?.let { cut(it, listOf("الرجاء", "وقد تتبنى", "علماً", "علما")) }
        return Parsed(shots, conjunction, monthStart)
    }

    private fun after(html: String, needle: String, len: Int): String? {
        val i = html.indexOf(needle)
        if (i < 0) return null
        val raw = html.substring(i, minOf(html.length, i + len))
        val t = text(raw)
        return t.ifBlank { null }
    }

    private fun cut(s: String, stops: List<String>): String {
        var out = s
        stops.forEach { st -> val i = out.indexOf(st); if (i > 20) out = out.substring(0, i) }
        return out.trim().trimEnd('،', ',', ':', '؛').trim()
    }

    /** Drops tags, scripts, entities and repeated spaces from a fragment of HTML. */
    private fun text(fragment: String): String {
        var s = fragment
        s = Regex("""<script[\s\S]*?</script>""", RegexOption.IGNORE_CASE).replace(s, " ")
        s = Regex("""<style[\s\S]*?</style>""", RegexOption.IGNORE_CASE).replace(s, " ")
        s = s.replace("<br>", " ").replace("<br/>", " ").replace("<br />", " ")
        s = Regex("""<[^>]+>""").replace(s, " ")
        s = s.replace("&nbsp;", " ").replace("&amp;", "&").replace("&quot;", "\"")
            .replace("&#39;", "'").replace("&lt;", "<").replace("&gt;", ">")
        return s.replace(Regex("""\s+"""), " ").trim()
    }

    private fun abs(src: String): String = when {
        src.startsWith("http://") || src.startsWith("https://") -> src
        src.startsWith("//") -> "https:$src"
        src.startsWith("/") -> "https://www.astronomycenter.net$src"
        else -> BASE + src
    }

    // ---- network -------------------------------------------------------------

    private fun open(url: String): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 20000
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("User-Agent", UA)
        return conn
    }

    private fun httpText(url: String): String? {
        val conn = open(url)
        return try {
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun httpBytes(url: String): ByteArray? {
        val conn = open(url)
        return try {
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }

    private fun decode(file: File): Bitmap? {
        if (!file.exists() || file.length() == 0L) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 1400) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (t: Throwable) {
            Log.w("MoonSighting", "decode failed: ${t.message}")
            null
        }
    }
}
