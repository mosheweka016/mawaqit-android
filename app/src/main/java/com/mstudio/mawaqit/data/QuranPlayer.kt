package com.mstudio.mawaqit.data

import android.content.Context
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * One recitation engine for the whole app: verse-by-verse playback with a moving highlight,
 * repeat for memorising, sleep timer and automatic next surah.
 */
object QuranPlayer {
    var reciterId by mutableStateOf("abdulbasit_murattal")
    var surah by mutableStateOf(0)
    var ayah by mutableStateOf(0)
    var playing by mutableStateOf(false)
    var buffering by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    /** 1 = once, 2..10 = that many times, 0 = endless. */
    var repeatTimes by mutableStateOf(1)
    var autoNext by mutableStateOf(true)
    var segmentStart by mutableStateOf(0)
    var segmentEnd by mutableStateOf(0)
    var sleepLeftSec by mutableStateOf(0)
    var offline by mutableStateOf(false)
    /** idle | ayah | surah */
    var mode by mutableStateOf("idle")

    private var player: MediaPlayer? = null
    private var ctx: Context? = null
    private val handler = Handler(Looper.getMainLooper())
    private var repeatsDone = 0
    private var sleepRunnable: Runnable? = null

    fun init(context: Context) {
        if (ctx == null) ctx = context.applicationContext
        reciterId = Store.reciterId
        repeatTimes = Store.repeatTimes
        autoNext = Store.autoNext
    }

    val reciter: Reciter get() = Reciters.byId(reciterId)

    fun setReciter(id: String) {
        reciterId = id
        Store.setReciter(id)
        val s = surah
        if (s > 0 && playing) play(s, if (ayah > 0) ayah else 1)
    }

    fun setRepeat(times: Int) {
        repeatTimes = times
        Store.setRepeat(times)
        repeatsDone = 0
    }

    fun updateAutoNext(on: Boolean) {
        autoNext = on
        Store.updateAutoNext(on)
    }

    fun clearSegment() {
        segmentStart = 0
        segmentEnd = 0
    }

    fun setSegment(start: Int, end: Int) {
        segmentStart = start
        segmentEnd = end
    }

    private fun surahAyahs(s: Int): Int {
        val c = ctx ?: return 0
        return QuranRepo.surah(c, s)?.ayahs?.size ?: 0
    }

    fun play(s: Int, a: Int = 1) {
        if (ctx == null) runCatching { init(Store.appContext) }
        val c = ctx
        if (c == null) {
            error = "مش عارفين نبدأ التشغيل. اقفل التطبيق وافتحه تاني."
            return
        }
        stopInternal()
        surah = s
        ayah = a
        repeatsDone = 0
        error = null
        if (segmentEnd < a) clearSegment()
        if (Audio.isDownloaded(c, reciterId, s)) {
            offline = true
            playSurahFile(s)
        } else if (reciter.tracksAyah) {
            offline = false
            playAyah(s, a)
        } else {
            offline = false
            playSurahFile(s)
        }
    }

    /**
     * One entry point for every play button. When nothing is loaded yet it starts
     * [surahNumber] (or the surah already loaded), so the first tap always does something.
     */
    fun toggle(surahNumber: Int = 0, fromAyah: Int = 1) {
        val p = player
        if (p == null || surah <= 0) {
            val target = if (surahNumber > 0) surahNumber else surah
            if (target > 0) {
                play(target, if (fromAyah > 0) fromAyah else 1)
            } else {
                error = "اختار سورة الأول."
            }
            return
        }
        if (playing) pause() else resume()
    }

    fun pause() {
        val p = player ?: return
        runCatching { if (p.isPlaying) p.pause() }
        playing = false
    }

    fun resume() {
        val p = player ?: return
        runCatching { p.start() }
        playing = true
    }

    fun stop() {
        stopInternal()
        surah = 0
        ayah = 0
        mode = "idle"
    }

    fun nextAyah() {
        val s = surah
        if (s <= 0) return
        val total = surahAyahs(s)
        if (ayah > 0 && ayah < total) play(s, ayah + 1)
        else if (s < 114) play(s + 1, 1)
    }

    fun prevAyah() {
        val s = surah
        if (s <= 0) return
        if (ayah > 1) play(s, ayah - 1)
        else if (s > 1) play(s - 1, 1)
    }

    fun jumpTo(s: Int, a: Int) = play(s, a)

    private fun stopInternal() {
        val p = player
        player = null
        playing = false
        buffering = false
        if (p != null) {
            runCatching { p.stop() }
            runCatching { p.release() }
        }
    }

    private fun playAyah(s: Int, a: Int) {
        val url = Reciters.ayahUrl(reciter, s, a)
        if (url == null) {
            playSurahFile(s)
            return
        }
        mode = "ayah"
        ayah = a
        Log.w("QuranPlayer", "ayah $s:$a -> $url")
        start(url, { onAyahDone(s, a) }) { playSurahFile(s) }
    }

    private fun playSurahFile(s: Int) {
        val c = ctx ?: return
        mode = "surah"
        ayah = 0
        val local = Audio.file(c, reciterId, s)
        if (local.exists() && local.length() > 50_000L) {
            start(local.absolutePath, { onSurahDone(s) })
            return
        }
        val url = Reciters.surahUrl(reciter, s)
        if (url == null) {
            error = "مفيش تلاوة متاحة للقارئ ده."
            return
        }
        Log.w("QuranPlayer", "surah $s -> $url")
        start(url, { onSurahDone(s) })
    }

    private fun start(source: String, onDone: () -> Unit, onFail: (() -> Unit)? = null) {
        val p = MediaPlayer()
        player = p
        buffering = true
        playing = false
        p.setOnPreparedListener {
            buffering = false
            runCatching { it.start() }
            playing = true
        }
        p.setOnCompletionListener {
            playing = false
            buffering = false
            if (player === p) onDone()
        }
        p.setOnErrorListener { mp, what, extra ->
            Log.w("QuranPlayer", "media error what=$what extra=$extra source=$source")
            runCatching { mp.release() }
            if (player === mp) {
                player = null
                playing = false
                buffering = false
                if (onFail != null) {
                    onFail()
                } else {
                    error = if (offline) "الملف المحفوظ فيه مشكلة. نزّله تاني." else "مش عارفين نشغّل التلاوة. اتأكد من النت وجرّب تاني."
                }
            }
            true
        }
        try {
            p.setDataSource(source)
            p.prepareAsync()
        } catch (t: Throwable) {
            Log.w("QuranPlayer", "setDataSource failed: ${t.message}")
            runCatching { p.release() }
            player = null
            buffering = false
            playing = false
            if (onFail != null) onFail() else error = "مش عارفين نشغّل التلاوة."
        }
    }

    private fun onAyahDone(s: Int, a: Int) {
        val total = surahAyahs(s)
        if (repeatTimes != 1) {
            repeatsDone += 1
            if (repeatTimes == 0 || repeatsDone < repeatTimes) {
                playAyah(s, a)
                return
            }
        }
        repeatsDone = 0
        if (segmentStart > 0 && segmentEnd >= segmentStart && a >= segmentEnd) {
            playAyah(s, segmentStart)
            return
        }
        if (a < total) {
            playAyah(s, a + 1)
            return
        }
        if (autoNext && s < 114) {
            play(s + 1, 1)
        } else {
            playing = false
            mode = "idle"
        }
    }

    private fun onSurahDone(s: Int) {
        if (autoNext && s < 114) play(s + 1, 1)
        else {
            playing = false
            mode = "idle"
        }
    }

    fun setSleep(minutes: Int) {
        cancelSleep()
        if (minutes <= 0) return
        sleepLeftSec = minutes * 60
        val r = object : Runnable {
            override fun run() {
                if (sleepLeftSec <= 1) {
                    sleepLeftSec = 0
                    pause()
                    sleepRunnable = null
                    return
                }
                sleepLeftSec -= 1
                handler.postDelayed(this, 1000)
            }
        }
        sleepRunnable = r
        handler.postDelayed(r, 1000)
    }

    fun cancelSleep() {
        sleepRunnable?.let { handler.removeCallbacks(it) }
        sleepRunnable = null
        sleepLeftSec = 0
    }

    fun sleepLabel(): String {
        val sec = sleepLeftSec
        if (sec <= 0) return "مقفول"
        val m = sec / 60
        val s = sec % 60
        return if (m > 0) "$m د $s ث" else "$s ث"
    }
}
