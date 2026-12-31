package com.mstudio.mawaqit.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Downloads whole surahs for one reciter so they play without a connection. */
object Downloader {
    var busy by mutableStateOf(false)
        private set
    var reciterId by mutableStateOf("")
        private set
    var done by mutableStateOf(0)
        private set
    var total by mutableStateOf(0)
        private set
    var failed by mutableStateOf(0)
        private set
    var currentSurah by mutableStateOf(0)
        private set
    private var cancelFlag = false
    /** The download belongs to the app, not to the screen that started it. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun cancel() { cancelFlag = true }

    fun startAll(context: Context, reciter: Reciter, from: Int = 1, to: Int = 114) {
        scope.launch { all(context, reciter, from, to) }
    }

    fun startOne(context: Context, reciter: Reciter, surah: Int, onDone: (Boolean) -> Unit = {}) {
        scope.launch {
            val ok = one(context, reciter, surah)
            withContext(Dispatchers.Main) { onDone(ok) }
        }
    }

    suspend fun one(context: Context, reciter: Reciter, surah: Int): Boolean {
        val url = Reciters.surahUrl(reciter, surah) ?: return false
        return Audio.download(context, reciter.id, surah, url)
    }

    /** Downloads every surah of a reciter that is not on the device yet. */
    suspend fun all(context: Context, reciter: Reciter, from: Int = 1, to: Int = 114) {
        if (busy) return
        busy = true
        cancelFlag = false
        reciterId = reciter.id
        failed = 0
        done = 0
        total = (from..to).count { !Audio.isDownloaded(context, reciter.id, it) }
        for (s in from..to) {
            if (cancelFlag) break
            if (Audio.isDownloaded(context, reciter.id, s)) continue
            withContext(Dispatchers.Main) { currentSurah = s }
            val ok = one(context, reciter, s)
            withContext(Dispatchers.Main) {
                if (ok) done += 1 else failed += 1
            }
        }
        withContext(Dispatchers.Main) {
            busy = false
            currentSurah = 0
        }
    }
}
