package com.mstudio.mawaqit.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mstudio.mawaqit.notify.PlaybackService

/**
 * One recitation engine for the whole app: verse-by-verse playback with a moving highlight,
 * repeat for memorising, sleep timer and automatic next surah.
 *
 * Playback holds audio focus and runs inside [PlaybackService] so it keeps going when the
 * screen is off or the app is in the background.
 */
object QuranPlayer {
    var reciterId by mutableStateOf("abdulbasit_murattal")
    var surah by mutableStateOf(0)
    var ayah by mutableStateOf(0)
    var playing by mutableStateOf(false)
    var buffering by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    /** Explains a fallback (whole-surah file instead of verse-by-verse) under the player. */
    var notice by mutableStateOf<String?>(null)
    /** 1 = once, 2..10 = that many times, 0 = endless. */
    var repeatTimes by mutableStateOf(1)
    var autoNext by mutableStateOf(true)
    var segmentStart by mutableStateOf(0)
    var segmentEnd by mutableStateOf(0)
    var sleepLeftSec by mutableStateOf(0)
    var offline by mutableStateOf(false)
    /** idle | ayah | surah | tawsheeh */
    var mode by mutableStateOf("idle")
    /** Title and subtitle shown in the notification while a tawsheeh plays. */
    var externalTitle by mutableStateOf("")
    var externalSubtitle by mutableStateOf("")

    private var player: MediaPlayer? = null
    private var ctx: Context? = null
    private val handler = Handler(Looper.getMainLooper())
    private var repeatsDone = 0
    private var sleepRunnable: Runnable? = null
    private var focusHeld = false
    private var resumeOnFocusGain = false
    private var focusRequest: android.media.AudioFocusRequest? = null

    private val audioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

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

    /** Repeat for this run only; the saved setting is left alone. */
    fun setRepeatEphemeral(times: Int) {
        repeatTimes = times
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
        notice = null
        if (segmentEnd < a) clearSegment()
        // Start the foreground service here, on the UI thread and with the app in the foreground.
        // Doing it later from onPrepared meant a slow stream (archive.org) or a screen that went off
        // first could hand Android a start it never got a notification for, which kills the app.
        PlaybackService.start(c)
        val downloaded = Audio.isDownloaded(c, reciterId, s)
        val online = Audio.hasNetwork(c)
        if (reciter.tracksAyah && (online || !downloaded)) {
            // Verse by verse is what makes the highlight, repeat and the segment work.
            offline = false
            playAyah(s, a)
        } else if (downloaded) {
            offline = true
            if (reciter.tracksAyah && a > 1) notice = "الملف المحفوظ سورة كاملة، فالتشغيل هيبدأ من أول السورة."
            playSurahFile(s)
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
        if (surahNumber > 0 && surahNumber != surah) {
            play(surahNumber, if (fromAyah > 0) fromAyah else 1)
            return
        }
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

    /** Used by the playback notification: the same one button plays and pauses. */
    fun resumeOrPlay() {
        if (mode == "tawsheeh") {
            if (player == null) return
            if (playing) pause() else resume()
            return
        }
        if (player != null && surah > 0) {
            if (playing) pause() else resume()
        } else if (surah > 0) {
            play(surah, if (ayah > 0) ayah else 1)
        }
    }

    fun pause() {
        val p = player ?: return
        runCatching { if (p.isPlaying) p.pause() }
        playing = false
        PlaybackService.update(ctx)
    }

    fun resume() {
        val p = player ?: return
        if (!requestFocus()) {
            error = "مش عارفين ناخد صوت الجهاز دلوقتي. جرّب تاني."
            return
        }
        val ok = runCatching { p.start() }.isSuccess
        if (!ok) {
            error = "مش عارفين نكمل التشغيل. جرّب تشغّل السورة من الأول."
            playing = false
            return
        }
        playing = true
        PlaybackService.ensureRunning(ctx)
    }

    fun stop() {
        stopInternal()
        surah = 0
        ayah = 0
        mode = "idle"
        externalTitle = ""
        externalSubtitle = ""
        abandonFocus()
        PlaybackService.stop(ctx)
    }

    /**
     * Plays one tawsheeh straight from its URL, through the same engine as the recitation:
     * same audio focus, same foreground service and notification, same stop button.
     * A URL that will not open leaves a clear message instead of silence.
     */
    fun playUrl(url: String, title: String, subtitle: String) {
        if (ctx == null) runCatching { init(Store.appContext) }
        if (ctx == null) {
            error = "مش عارفين نبدأ التشغيل. اقفل التطبيق وافتحه تاني."
            return
        }
        stopInternal()
        surah = 0
        ayah = 0
        repeatsDone = 0
        error = null
        notice = null
        offline = false
        mode = "tawsheeh"
        externalTitle = title
        externalSubtitle = subtitle
        PlaybackService.start(ctx)
        start(url, { onTawsheehDone() }, {
            error = "الرابط مش راضي يشتغل. اتأكد من الاتصال بالنت وجرّب تاني."
            endPlayback()
        })
    }

    private fun onTawsheehDone() {
        playing = false
        buffering = false
        mode = "idle"
        externalTitle = ""
        externalSubtitle = ""
        abandonFocus()
        PlaybackService.stop(ctx)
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
            runCatching { p.setOnCompletionListener(null) }
            runCatching { p.setOnErrorListener(null) }
            runCatching { p.stop() }
            runCatching { p.release() }
        }
    }

    private fun endPlayback() {
        playing = false
        buffering = false
        mode = "idle"
        ayah = 0
        abandonFocus()
        // Free the last MediaPlayer too: leaving it holds a decoder, and the next tap would replay
        // the last ayah instead of starting the surah again. Released on the next loop turn because
        // this can be called from that player's own completion callback.
        val last = player
        player = null
        if (last != null) {
            runCatching { last.setOnCompletionListener(null) }
            runCatching { last.setOnErrorListener(null) }
            handler.post {
                runCatching { last.stop() }
                runCatching { last.release() }
            }
        }
        PlaybackService.stop(ctx)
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
            val list = reciter.surahList
            error = if (list != null && list.isNotEmpty())
                "القارئ ده مش سجّل السورة دي (عنده ${list.size} سورة). اختار سورة تانية أو قارئ تاني."
            else
                "مفيش تلاوة متاحة للقارئ ده."
            endPlayback()
            return
        }
        Log.w("QuranPlayer", "surah $s -> $url")
        start(url, { onSurahDone(s) })
    }

    private fun start(source: String, onDone: () -> Unit, onFail: (() -> Unit)? = null) {
        // Every new ayah builds a new MediaPlayer, so the previous one has to be released here.
        val old = player
        player = null
        if (old != null) {
            runCatching { old.setOnCompletionListener(null) }
            runCatching { old.setOnErrorListener(null) }
            // Released on the next loop turn: start() can be called from that player's own callback.
            handler.post { runCatching { old.release() } }
        }
        val p = MediaPlayer()
        player = p
        buffering = true
        playing = false
        runCatching { p.setAudioAttributes(audioAttributes) }
        // Keeps the CPU awake while reciting with the screen off (WAKE_LOCK is in the manifest).
        ctx?.let { c -> runCatching { p.setWakeMode(c, android.os.PowerManager.PARTIAL_WAKE_LOCK) } }
        p.setOnPreparedListener {
            buffering = false
            requestFocus()
            runCatching { it.start() }
            playing = true
            PlaybackService.ensureRunning(ctx)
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
                    endPlayback()
                }
            }
            true
        }
        // setDataSource on a URL does DNS + connect, so it must never run on the main thread.
        Thread {
            val failed = try {
                p.setDataSource(source)
                false
            } catch (t: Throwable) {
                Log.w("QuranPlayer", "setDataSource failed: ${t.message}")
                true
            }
            handler.post {
                if (player !== p) return@post
                if (failed || runCatching { p.prepareAsync() }.isFailure) {
                    runCatching { p.release() }
                    player = null
                    buffering = false
                    playing = false
                    if (onFail != null) onFail() else {
                        error = "مش عارفين نشغّل التلاوة."
                        endPlayback()
                    }
                }
            }
        }.start()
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
            endPlayback()
        }
    }

    private fun onSurahDone(s: Int) {
        if (autoNext && s < 114) play(s + 1, 1)
        else endPlayback()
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

    // --- audio focus -------------------------------------------------------

    private fun requestFocus(): Boolean {
        val am = ctx?.getSystemService(AudioManager::class.java) ?: return true
        if (focusHeld) return true
        val listener = AudioManager.OnAudioFocusChangeListener { change -> handler.post { onFocusChange(change) } }
        val req = android.media.AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(audioAttributes)
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener(listener, handler)
            .build()
        focusRequest = req
        val granted = try {
            am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } catch (t: Throwable) {
            false
        }
        focusHeld = granted
        return granted
    }

    private fun onFocusChange(change: Int) {
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                // The system took the focus away, so it has to be requested again on the next play.
                resumeOnFocusGain = false
                focusHeld = false
                focusRequest = null
                if (playing) pause()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (playing) {
                    resumeOnFocusGain = true
                    pause()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> runCatching { player?.setVolume(0.2f, 0.2f) }
            AudioManager.AUDIOFOCUS_GAIN -> {
                runCatching { player?.setVolume(1f, 1f) }
                if (resumeOnFocusGain) {
                    resumeOnFocusGain = false
                    resume()
                }
            }
        }
    }

    private fun abandonFocus() {
        val req = focusRequest
        val held = focusHeld
        focusRequest = null
        focusHeld = false
        if (req == null || !held) return
        try {
            ctx?.getSystemService(AudioManager::class.java)?.abandonAudioFocusRequest(req)
        } catch (t: Throwable) {
        }
    }
}
