package com.mstudio.mawaqit.ui.screens

import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mstudio.mawaqit.data.QuranRepo
import com.mstudio.mawaqit.data.Surah
import com.mstudio.mawaqit.data.Store
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqCard
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.ProgressBar
import com.mstudio.mawaqit.ui.TopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import androidx.compose.ui.graphics.SolidColor

private fun arabicNumeral(n: Int): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return n.toString().map { digits[it - '0'] }.joinToString("")
}

@Composable
fun QuranScreen(onOpenSurah: (Int, Int) -> Unit) {
    val c = LocalMqColors.current
    val context = LocalContext.current
    var surahs by remember { mutableStateOf<List<Surah>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<Pair<Surah, Int>>>(emptyList()) }

    LaunchedEffect(Unit) {
        val list = withContext(Dispatchers.IO) { QuranRepo.all(context) }
        surahs = list
        loading = false
    }
    LaunchedEffect(query) {
        results = if (query.trim().length < 2) emptyList()
        else withContext(Dispatchers.IO) { QuranRepo.search(context, query, 30) }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = MqDims.margin)) {
        TopBar(title = "القرآن") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    MqIc(MqIcon.Bookmark, 18.dp, c.textSec)
                }
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface).border(1.dp, if (showSearch) c.gold.copy(alpha = 0.5f) else c.border, RoundedCornerShape(14.dp)).clickable { showSearch = !showSearch }, contentAlignment = Alignment.Center) {
                    MqIc(MqIcon.Search, 18.dp, if (showSearch) c.gold else c.textSec)
                }
            }
        }
        if (loading) {
            Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                Text("بيحمّل المصحف…", style = MqType.helper, color = c.textSec)
            }
            return@Column
        }
        if (surahs.isEmpty()) {
            ErrorInline()
            return@Column
        }
        if (showSearch) {
            Row(
                Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(14.dp))
                    .background(c.surface).border(1.dp, c.border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MqIc(MqIcon.Search, 16.dp, c.textTer)
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("ابحث باسم السورة أو بكلمة من الآية", style = MqType.helper, color = c.textTer)
                    BasicTextField(
                        value = query, onValueChange = { query = it }, singleLine = true,
                        textStyle = MqType.body.copy(color = c.textPri), cursorBrush = SolidColor(c.gold)
                    )
                }
                if (query.isNotEmpty()) Text("مسح", style = MqType.label, color = c.gold, modifier = Modifier.clickable { query = "" })
            }
            Spacer(Modifier.height(12.dp))
            when {
                query.length < 2 -> Text("اكتب حرفين على الأقل", style = MqType.helper, color = c.textSec)
                results.isEmpty() -> Text("مفيش نتائج لـ «$query»", style = MqType.helper, color = c.textSec)
                else -> LazyColumn(Modifier.fillMaxWidth()) {
                    item { Text("${results.size} نتيجة", style = MqType.label, color = c.textSec); Spacer(Modifier.height(8.dp)) }
                    items(results.size) { idx ->
                        val (s2, ayahNo) = results[idx]
                        MqCard(Modifier.fillMaxWidth().padding(bottom = 8.dp), onClick = { onOpenSurah(s2.number, if (ayahNo > 0) ayahNo else 1) }) {
                            Column(Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(s2.name, style = MqType.cardTitle, color = c.textPri, modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
                                    if (ayahNo > 0) Text("آية ${arabicNumeral(ayahNo)}", style = MqType.label, color = c.gold)
                                }
                                if (ayahNo > 0) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(s2.ayahs.getOrNull(ayahNo - 1) ?: "", style = MqType.verse.copy(fontSize = 17.sp, lineHeight = 32.sp), color = c.textSec, maxLines = 2, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxWidth(), state = rememberLazyListState()) {
                item {
                    Text("${surahs.size} سورة · اضغط على أي سورة للقراءة", style = MqType.helper, color = c.textSec)
                    Spacer(Modifier.height(12.dp))
                }
                items(surahs.size) { idx ->
                    val s = surahs[idx]
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(16.dp))
                            .background(c.surface).border(1.dp, c.border, RoundedCornerShape(16.dp))
                            .clickable { onOpenSurah(s.number, 1) }.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(c.gold.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                            Text(arabicNumeral(s.number), style = MqType.label, color = c.gold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text(s.name, style = MqType.body, color = c.textPri)
                            Text("${s.revelation} · ${s.ayahs.size} آية · صفحة ${s.firstPage}", style = MqType.label, color = c.textTer)
                        }
                        Spacer(Modifier.width(8.dp))
                        MqIc(MqIcon.Chevron, 16.dp, c.textTer)
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorInline() {
    val c = LocalMqColors.current
    Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        MqIc(MqIcon.Alert, 40.dp, c.red)
        Spacer(Modifier.height(10.dp))
        Text("نص القرآن مش موجود في التطبيق", style = MqType.cardTitle, color = c.textPri)
        Text("الملف جوه التطبيق ناقص. أعد تثبيت النسخة.", style = MqType.helper, color = c.textSec)
    }
}

/** Whole-surah recitation sources, tried in order until one plays. */
private fun recitationSources(surah: Int): List<String> {
    val three = surah.toString().padStart(3, '0')
    return listOf(
        "https://download.quranicaudio.com/quran/mishaari_raashid_al_3afaasee/$three.mp3",
        "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/$surah.mp3",
        "https://everyayah.com/data/Alafasy_128kbps/${three}001.mp3"
    )
}

@Composable
fun QuranReaderScreen(surahNumber: Int, startAyah: Int = 0, onBack: () -> Unit) {
    val c = LocalMqColors.current
    val context = LocalContext.current
    var surah by remember { mutableStateOf<Surah?>(null) }
    var loading by remember { mutableStateOf(true) }
    var playing by remember { mutableStateOf(false) }
    var buffering by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }
    var fontScale by remember { mutableStateOf(1.0f) }
    var tafsirAyah by remember { mutableStateOf(0) }
    var tafsirText by remember { mutableStateOf<String?>(null) }
    var tafsirLoading by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var downloaded by remember { mutableStateOf(false) }
    var downloadMsg by remember { mutableStateOf<String?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    LaunchedEffect(tafsirAyah) {
        val s = surah
        if (tafsirAyah > 0 && s != null) {
            tafsirLoading = true
            tafsirText = com.mstudio.mawaqit.data.Tafsir.get(context, s.number, tafsirAyah)
            tafsirLoading = false
        }
    }

    LaunchedEffect(surahNumber) {
        val s = withContext(Dispatchers.IO) { QuranRepo.surah(context, surahNumber) }
        surah = s
        loading = false
        downloaded = withContext(Dispatchers.IO) { com.mstudio.mawaqit.data.Audio.isDownloaded(context, surahNumber) }
    }

    DisposableEffect(Unit) {
        onDispose { runCatching { player?.release() }; player = null }
    }

    fun releasePlayer() {
        runCatching { player?.release() }
        player = null
        playing = false
        buffering = false
    }

    fun playFrom(sources: List<String>, index: Int = 0) {
        if (index >= sources.size) {
            buffering = false
            error = "مفيش نت أو المصدر مش متاح. جرّب تاني بعد شوية."
            return
        }
        val url = sources[index]
        val p = MediaPlayer()
        player = p
        buffering = true
        error = null
        p.setOnPreparedListener {
            buffering = false
            it.start()
            playing = true
        }
        p.setOnCompletionListener {
            playing = false
            buffering = false
        }
        p.setOnErrorListener { mp, _, _ ->
            runCatching { mp.reset() }
            if (player === mp) {
                player = null
                runCatching { mp.release() }
                playFrom(sources, index + 1)
            }
            true
        }
        try {
            p.setDataSource(url)
            p.prepareAsync()
        } catch (t: Throwable) {
            runCatching { p.release() }
            player = null
            playFrom(sources, index + 1)
        }
    }

    fun playLocal(path: String) {
        try {
            val p = MediaPlayer()
            player = p
            buffering = true
            error = null
            p.setOnPreparedListener { buffering = false; it.start(); playing = true }
            p.setOnCompletionListener { playing = false; buffering = false }
            p.setOnErrorListener { mp, _, _ ->
                runCatching { mp.release() }
                player = null
                buffering = false
                playing = false
                error = "مش عارفين نشغل الملف المحفوظ. جرّب تنزّله تاني."
                true
            }
            p.setDataSource(path)
            p.prepareAsync()
        } catch (t: Throwable) {
            error = "مش عارفين نشغل الملف المحفوظ."
            buffering = false
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(surah?.number, startAyah) {
        val s = surah ?: return@LaunchedEffect
        if (startAyah > 1) listState.scrollToItem((startAyah - 1).coerceIn(0, (s.ayahs.size - 1).coerceAtLeast(0)))
    }
    LaunchedEffect(surah?.number) {
        snapshotFlow { listState.firstVisibleItemIndex }.collect { idx ->
            val s = surah ?: return@collect
            val ayahIndex = idx.coerceIn(0, (s.ayahs.size - 1).coerceAtLeast(0))
            val page = s.pages.getOrNull(ayahIndex)
            withContext(Dispatchers.IO) {
                if (page != null) Store.db.markPages(LocalDate.now().toString(), listOf(page))
                Store.db.setReadingProgress(s.number, ayahIndex + 1)
            }
        }
    }

    fun toggle() {
        val s = surah ?: return
        val p = player
        if (p != null) {
            if (playing) { runCatching { p.pause() }; playing = false }
            else { runCatching { p.start() }; playing = true }
            return
        }
        val local = com.mstudio.mawaqit.data.Audio.file(context, s.number)
        if (local.exists() && local.length() > 50_000L) {
            playLocal(local.absolutePath)
        } else {
            playFrom(recitationSources(s.number))
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = MqDims.margin)) {
        TopBar(title = surah?.name ?: "القرآن") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface).border(1.dp, if (downloaded) c.gold.copy(alpha = 0.6f) else c.border, RoundedCornerShape(14.dp)).clickable {
                    if (downloading) return@clickable
                    val s = surah ?: return@clickable
                    if (downloaded) {
                        com.mstudio.mawaqit.data.Audio.delete(context, s.number)
                        downloaded = false
                        downloadMsg = "اتشال الملف من الجهاز."
                    } else {
                        downloading = true
                        downloadMsg = null
                        scope.launch {
                            val ok = com.mstudio.mawaqit.data.Audio.download(context, s.number, recitationSources(s.number))
                            downloading = false
                            downloaded = ok
                            downloadMsg = if (ok) "تم تحميل السورة — هتشتغل بدون نت." else "التحميل فشل. جرّب تاني."
                        }
                    }
                }, contentAlignment = Alignment.Center) {
                    MqIc(if (downloaded) MqIcon.Download else MqIcon.Download, 18.dp, if (downloaded) c.gold else c.textSec)
                }
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(14.dp)).clickable { fontScale = (fontScale - 0.1f).coerceAtLeast(0.8f) }, contentAlignment = Alignment.Center) {
                    MqIc(MqIcon.Minus, 18.dp, c.textSec)
                }
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(14.dp)).clickable { fontScale = (fontScale + 0.1f).coerceAtMost(1.5f) }, contentAlignment = Alignment.Center) {
                    MqIc(MqIcon.Plus, 18.dp, c.textSec)
                }
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(14.dp)).clickable { onBack() }, contentAlignment = Alignment.Center) {
                    MqIc(MqIcon.Back, 18.dp, c.textPri)
                }
            }
        }
        val s = surah
        if (loading) {
            Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                Text("بيحمّل السورة…", style = MqType.helper, color = c.textSec)
            }
            return@Column
        }
        if (s == null) { ErrorInline(); return@Column }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("${s.revelation} · ${s.ayahs.size} آية", style = MqType.helper, color = c.textSec)
            Spacer(Modifier.weight(1f))
            Text("الصفحة ${s.firstPage} · الجزء ${s.firstJuz}", style = MqType.label, color = c.gold)
        }
        Spacer(Modifier.height(10.dp))

        LazyColumn(Modifier.fillMaxWidth().weight(1f), state = listState) {
            items(s.ayahs.size) { i ->
                Text(
                    s.ayahs[i] + " ﴿" + arabicNumeral(i + 1) + "﴾",
                    style = MqType.verse.copy(fontSize = (23 * fontScale).sp, lineHeight = (47 * fontScale).sp),
                    color = c.textPri, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { tafsirAyah = i + 1 }
                )
            }
            item {
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReaderAction("حفظ", MqIcon.Bookmark, Modifier.weight(1f)) {
                        saved = Store.db.toggleBookmark(s.number, 1)
                    }
                    ReaderAction("مشاركة", MqIcon.Share, Modifier.weight(1f)) {
                        val text = s.ayahs.take(3).joinToString(" ") + " — " + s.name
                        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"; putExtra(android.content.Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(android.content.Intent.createChooser(intent, "مشاركة"))
                    }
                    ReaderAction("التلاوة", if (playing) MqIcon.Pause else MqIcon.Play, Modifier.weight(1f)) { toggle() }
                }
                Spacer(Modifier.height(12.dp))
                MqCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(46.dp).clip(CircleShape).background(if (c.isDark) c.gold else c.green).clickable { toggle() }, contentAlignment = Alignment.Center) {
                                MqIc(if (playing) MqIcon.Pause else MqIcon.Play, 20.dp, if (c.isDark) androidx.compose.ui.graphics.Color(0xFF1A1409) else androidx.compose.ui.graphics.Color.White)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                Text("مشاري راشد العفاسي", style = MqType.body, color = c.textPri)
                                Text(
                                    when {
                                        downloading -> "بنزّل السورة…"
                                        buffering -> "بيحمّل التلاوة…"
                                        playing -> "بيشتغل الآن"
                                        downloaded -> "محفوظة على الجهاز · بتشتغل بدون نت"
                                        else -> "تلاوة السورة كاملة · اضغط ⬇ لحفظها"
                                    },
                                    style = MqType.label, color = c.textSec
                                )
                                if (downloadMsg != null) {
                                    Text(downloadMsg!!, style = MqType.label, color = c.gold)
                                }
                            }
                        }
                        if (error != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(error!!, style = MqType.label, color = c.red)
                            Spacer(Modifier.height(6.dp))
                            Text("جرّب تاني", style = MqType.label, color = c.gold, modifier = Modifier.clickable {
                                releasePlayer()
                                playFrom(recitationSources(s.number))
                            })
                        }
                        Spacer(Modifier.height(10.dp))
                        ProgressBar(if (playing) 0.45f else 0f, height = 4.dp)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (tafsirAyah > 0) {
        TafsirDialog(
            surahName = surah?.name ?: "",
            ayah = tafsirAyah,
            text = tafsirText,
            loading = tafsirLoading,
            onClose = { tafsirAyah = 0; tafsirText = null }
        )
    }
}

@Composable
private fun TafsirDialog(surahName: String, ayah: Int, text: String?, loading: Boolean, onClose: () -> Unit) {
    val c = LocalMqColors.current
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onClose,
        confirmButton = {
            Text("تمام", style = MqType.button, color = c.gold, modifier = Modifier.clickable { onClose() })
        },
        title = { Text("تفسير الآية $ayah — $surahName", style = MqType.cardTitle, color = c.textPri) },
        text = {
            if (loading) {
                Text("بنجيب التفسير…", style = MqType.helper, color = c.textSec)
            } else {
                androidx.compose.foundation.layout.Box(Modifier.height(320.dp)) {
                    androidx.compose.foundation.rememberScrollState().let { scroll ->
                        Text(
                            text ?: "",
                            style = MqType.body.copy(fontSize = 15.sp, lineHeight = 26.sp),
                            color = c.textPri,
                            modifier = Modifier.verticalScroll(scroll)
                        )
                    }
                }
            }
        },
        containerColor = c.surface
    )
}

@Composable
private fun ReaderAction(label: String, icon: MqIcon, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalMqColors.current
    Row(
        modifier.height(44.dp).clip(RoundedCornerShape(14.dp)).background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(14.dp)).clickable { onClick() },
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
    ) {
        MqIc(icon, 16.dp, c.textSec)
        Spacer(Modifier.width(6.dp))
        Text(label, style = MqType.label.copy(fontSize = 12.sp), color = c.textSec)
    }
}
