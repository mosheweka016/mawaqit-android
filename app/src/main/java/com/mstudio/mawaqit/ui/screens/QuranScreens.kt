package com.mstudio.mawaqit.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mstudio.mawaqit.data.Audio
import com.mstudio.mawaqit.data.Downloader
import com.mstudio.mawaqit.data.MushafPages
import com.mstudio.mawaqit.data.QuranPlayer
import com.mstudio.mawaqit.data.QuranRepo
import com.mstudio.mawaqit.data.Reciters
import com.mstudio.mawaqit.data.Store
import com.mstudio.mawaqit.data.Translation
import com.mstudio.mawaqit.data.Surah
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqCard
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.SheetScrim
import com.mstudio.mawaqit.ui.TopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun arabicNumeral(n: Int): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return n.toString().map { digits[it - '0'] }.joinToString("")
}

@Composable
fun QuranScreen(
    onOpenSurah: (Int, Int) -> Unit,
    onOpenReciters: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenMushaf: () -> Unit = {},
    onOpenHifz: () -> Unit = {},
    onOpenWird: () -> Unit = {}
) {
    val c = LocalMqColors.current
    val context = LocalContext.current
    var surahs by remember { mutableStateOf<List<Surah>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<Pair<Surah, Int>>>(emptyList()) }
    val reciter = Reciters.byId(Store.reciterId)

    LaunchedEffect(Unit) {
        val list = withContext(Dispatchers.IO) { QuranRepo.all(context) }
        surahs = list
        loading = false
    }
    LaunchedEffect(query) {
        results = if (query.trim().length < 2) emptyList()
        else withContext(Dispatchers.IO) { QuranRepo.search(context, query, 60) }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = MqDims.margin)) {
        TopBar(title = "القرآن") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(14.dp)).clickable { onOpenFavorites() }, contentAlignment = Alignment.Center) {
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

        if (!showSearch) {
            MqCard(Modifier.fillMaxWidth().padding(bottom = 10.dp), onClick = { onOpenReciters() }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(c.gold.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                        MqIc(MqIcon.Play, 18.dp, c.gold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("القارئ", style = MqType.label, color = c.textTer)
                        Text(reciter.label, style = MqType.cardTitle, color = c.textPri, maxLines = 1)
                    }
                    Text("تغيير", style = MqType.label, color = c.gold)
                }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LibraryChip("التحميلات", MqIcon.Download, Modifier.weight(1f)) { onOpenDownloads() }
                LibraryChip("المفضلة والقوائم", MqIcon.Bookmark, Modifier.weight(1f)) { onOpenFavorites() }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LibraryChip("وضع المصحف — صفحة صفحة", MqIcon.Book, Modifier.weight(1f)) { onOpenMushaf() }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LibraryChip("وضع الحفظ", MqIcon.Sparkle, Modifier.weight(1f)) { onOpenHifz() }
                LibraryChip("الورد والختمة", MqIcon.Check, Modifier.weight(1f)) { onOpenWird() }
            }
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
private fun LibraryChip(label: String, icon: MqIcon, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalMqColors.current
    Row(
        modifier.height(46.dp).clip(RoundedCornerShape(14.dp)).background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(14.dp)).clickable { onClick() },
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
    ) {
        MqIc(icon, 16.dp, c.textSec)
        Spacer(Modifier.width(6.dp))
        Text(label, style = MqType.label.copy(fontSize = 12.sp), color = c.textSec)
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuranReaderScreen(
    surahNumber: Int,
    startAyah: Int = 0,
    onBack: () -> Unit,
    onOpenReciters: () -> Unit = {},
    onOpenMushafPage: (Int) -> Unit = {}
) {
    val c = LocalMqColors.current
    val context = LocalContext.current
    var surah by remember { mutableStateOf<Surah?>(null) }
    var loading by remember { mutableStateOf(true) }
    var fontScale by remember { mutableStateOf(1.0f) }
    var tafsirAyah by remember { mutableStateOf(0) }
    var tafsirText by remember { mutableStateOf<String?>(null) }
    var tafsirLoading by remember { mutableStateOf(false) }
    var sheetAyah by remember { mutableStateOf(0) }
    var showRepeat by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    var showPlaylists by remember { mutableStateOf(false) }
    var newListName by remember { mutableStateOf("") }
    var downloaded by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }
    var favVersion by remember { mutableStateOf(0) }
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) { QuranPlayer.init(context) }

    LaunchedEffect(surahNumber) {
        val s = withContext(Dispatchers.IO) { QuranRepo.surah(context, surahNumber) }
        surah = s
        loading = false
        downloaded = withContext(Dispatchers.IO) { Audio.isDownloaded(context, Store.reciterId, surahNumber) }
        if (s != null && s.pages.isNotEmpty()) {
            // Only the page you actually landed on: counting every page of the surah made
            // "صفحة قراءة" jump by 49 the moment البقرة was opened.
            val today = java.time.LocalDate.now().toString()
            val first = (if (startAyah > 0) startAyah else 1).coerceIn(1, s.ayahs.size.coerceAtLeast(1))
            val page = s.pages.getOrNull(first - 1)
            if (page != null) withContext(Dispatchers.IO) { runCatching { Store.db.markPages(today, listOf(page)) } }
        }
    }

    // Coming back to a surah lands where the reader stopped last time.
    LaunchedEffect(loading, surah?.number) {
        val s = surah
        if (!loading && s != null && startAyah <= 1) {
            val saved = withContext(Dispatchers.IO) { runCatching { Store.db.readingProgress(s.number) }.getOrNull() }
            if (saved != null && saved > 1 && saved <= s.ayahs.size) {
                runCatching { listState.scrollToItem(saved - 1) }
            }
        }
    }

    // The stopping place is saved from the scroll position too, so reading without pressing play
    // still remembers where you were and still counts the page you reached.
    LaunchedEffect(loading, surah?.number) {
        val s = surah
        if (loading || s == null) return@LaunchedEffect
        var first = true
        snapshotFlow { listState.firstVisibleItemIndex }.collectLatest { idx ->
            if (first) {
                first = false
                return@collectLatest
            }
            kotlinx.coroutines.delay(700)
            val at = (idx + 1).coerceIn(1, s.ayahs.size.coerceAtLeast(1))
            withContext(Dispatchers.IO) {
                runCatching { Store.db.setReadingProgress(s.number, at) }
                s.pages.getOrNull(at - 1)?.let { page ->
                    runCatching { Store.db.markPages(java.time.LocalDate.now().toString(), listOf(page)) }
                }
            }
        }
    }

    LaunchedEffect(tafsirAyah) {
        val s = surah
        if (tafsirAyah > 0 && s != null) {
            tafsirLoading = true
            tafsirText = com.mstudio.mawaqit.data.Tafsir.get(context, s.number, tafsirAyah)
            tafsirLoading = false
        }
    }

    LaunchedEffect(QuranPlayer.surah, QuranPlayer.ayah) {
        if (QuranPlayer.surah == surahNumber && QuranPlayer.ayah > 1) {
            runCatching { listState.animateScrollToItem(QuranPlayer.ayah - 1) }
            val at = QuranPlayer.ayah
            withContext(Dispatchers.IO) { runCatching { Store.db.setReadingProgress(surahNumber, at) } }
        }
    }

    LaunchedEffect(startAyah) {
        if (startAyah > 1) runCatching { listState.scrollToItem((startAyah - 1).coerceAtLeast(0)) }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = MqDims.margin)) {
        // A long surah name next to five toolbar buttons: a compact title keeps it readable.
        TopBar(title = surah?.name ?: "القرآن", onBack = onBack, titleStyle = MqType.hero.copy(fontSize = 20.sp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(13.dp)).clickable {
                    onOpenMushafPage(MushafPages.pageOf(context, surahNumber, if (QuranPlayer.ayah > 0) QuranPlayer.ayah else (if (startAyah > 0) startAyah else 1)))
                }, contentAlignment = Alignment.Center) {
                    MqIc(MqIcon.Book, 17.dp, c.textSec)
                }
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(if (QuranPlayer.playing) c.gold.copy(alpha = 0.18f) else c.surface).border(1.dp, if (QuranPlayer.playing) c.gold.copy(alpha = 0.6f) else c.border, RoundedCornerShape(13.dp)).clickable {
                    QuranPlayer.init(context)
                    QuranPlayer.toggle(surahNumber, 1)
                }, contentAlignment = Alignment.Center) {
                    MqIc(if (QuranPlayer.playing) MqIcon.Pause else MqIcon.Play, 17.dp, if (QuranPlayer.playing) c.gold else c.textSec)
                }
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(c.surface).border(1.dp, if (downloaded) c.gold.copy(alpha = 0.6f) else c.border, RoundedCornerShape(13.dp)).clickable {
                    if (downloading) return@clickable
                    if (downloaded) {
                        Audio.delete(context, Store.reciterId, surahNumber)
                        downloaded = false
                        toast = "اتشال من الجهاز."
                    } else {
                        downloading = true
                        val r = Reciters.byId(Store.reciterId)
                        Downloader.startOne(context, r, surahNumber) { ok ->
                            downloading = false
                            downloaded = ok
                            toast = if (ok) "تم تحميل السورة — بتشتغل بدون نت." else "التحميل فشل. جرّب تاني."
                        }
                    }
                }, contentAlignment = Alignment.Center) {
                    MqIc(MqIcon.Download, 17.dp, if (downloaded) c.gold else c.textSec)
                }
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(13.dp))
                        .background(if (Store.showTranslation) c.gold.copy(alpha = 0.16f) else c.surface)
                        .border(1.dp, if (Store.showTranslation) c.gold.copy(alpha = 0.6f) else c.border, RoundedCornerShape(13.dp))
                        .clickable { Store.updateShowTranslation(!Store.showTranslation) },
                    contentAlignment = Alignment.Center
                ) { Text("EN", style = MqType.label, color = if (Store.showTranslation) c.gold else c.textSec) }
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(13.dp)).clickable { fontScale = (fontScale - 0.1f).coerceAtLeast(0.8f) }, contentAlignment = Alignment.Center) {
                    MqIc(MqIcon.Minus, 17.dp, c.textSec)
                }
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(13.dp)).clickable { fontScale = (fontScale + 0.1f).coerceAtMost(1.5f) }, contentAlignment = Alignment.Center) {
                    MqIc(MqIcon.Plus, 17.dp, c.textSec)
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
            Text(Reciters.byId(Store.reciterId).name, style = MqType.label, color = c.gold, modifier = Modifier.clickable { onOpenReciters() })
        }
        Spacer(Modifier.height(8.dp))

        LazyColumn(Modifier.fillMaxWidth().weight(1f), state = listState) {
            items(s.ayahs.size) { i ->
                val ayahNo = i + 1
                val isPlaying = QuranPlayer.surah == s.number && QuranPlayer.ayah == ayahNo
                val isFav = remember(favVersion, s.number, ayahNo) { Store.db.isQuranFav(s.number, ayahNo) }
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        s.ayahs[i] + " ﴿" + arabicNumeral(ayahNo) + "﴾",
                        style = MqType.verse.copy(fontSize = (23 * fontScale).sp, lineHeight = (47 * fontScale).sp),
                        color = if (isPlaying) c.gold else c.textPri, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isPlaying) c.gold.copy(alpha = 0.10f) else Color.Transparent)
                            .combinedClickable(
                                onClick = {
                                    QuranPlayer.init(context)
                                    if (QuranPlayer.surah != s.number || QuranPlayer.ayah != ayahNo) QuranPlayer.play(s.number, ayahNo)
                                    else QuranPlayer.toggle(s.number, ayahNo)
                                    if (Store.inlineTafsir) tafsirAyah = if (tafsirAyah == ayahNo) 0 else ayahNo
                                },
                                onLongClick = { sheetAyah = ayahNo }
                            )
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                    )
                    if (Store.showTranslation) {
                        val en = remember(s.number, ayahNo) { Translation.ayah(context, s.number, ayahNo) }
                        if (en.isNotBlank()) {
                            Text(
                                en,
                                style = MqType.body.copy(
                                    fontSize = 13.sp, lineHeight = 21.sp,
                                    textDirection = androidx.compose.ui.text.style.TextDirection.Ltr
                                ),
                                color = c.textSec,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                                textAlign = TextAlign.Start
                            )
                        }
                    }
                    if (tafsirAyah == ayahNo && Store.inlineTafsir) {
                        MqCard(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                            Column(Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text("تفسير الآية ${arabicNumeral(ayahNo)}", style = MqType.label, color = c.gold, modifier = Modifier.weight(1f))
                                    Text("إغلاق", style = MqType.label, color = c.textSec, modifier = Modifier.clickable { tafsirAyah = 0 })
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    if (tafsirLoading) "بنجيب التفسير…"
                                    else (tafsirText?.takeIf { it.isNotBlank() } ?: "مفيش تفسير محفوظ للآية دي."),
                                    style = MqType.body.copy(fontSize = 14.sp, lineHeight = 24.sp),
                                    color = c.textSec
                                )
                            }
                        }
                    }
                    if (isFav) {
                        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.End) {
                            Text("★ في المفضلة", style = MqType.label, color = c.gold)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }

        PlayerPanel(
            surahNumber = s.number,
            onOpenReciters = onOpenReciters,
            onShowRepeat = { showRepeat = true },
            onShowSleep = { showSleep = true },
            toast = { toast = it },
            onFav = { a ->
                Store.db.toggleQuranFav(s.number, a)
                favVersion += 1
                toast = "اتحدّثت المفضلة."
            },
            currentAyah = { if (QuranPlayer.surah == s.number) QuranPlayer.ayah else 0 }
        )
        Spacer(Modifier.height(8.dp))
    }

    if (sheetAyah > 0 && surah != null) {
        AyahSheet(
            surah = surah!!,
            ayah = sheetAyah,
            onDismiss = { sheetAyah = 0 },
            onPlay = { QuranPlayer.play(surah!!.number, sheetAyah); sheetAyah = 0 },
            onRepeatOne = {
                QuranPlayer.setRepeatEphemeral(3)
                QuranPlayer.play(surah!!.number, sheetAyah)
                toast = "هيكرر الآية ٣ مرات (من غير ما يتغير إعداد التكرار المحفوظ)."
                sheetAyah = 0
            },
            onSegmentStart = { QuranPlayer.setSegment(sheetAyah, sheetAyah); toast = "المقطع هيبدأ من الآية ${arabicNumeral(sheetAyah)}"; sheetAyah = 0 },
            onSegmentEnd = {
                val start = if (QuranPlayer.segmentStart > 0) QuranPlayer.segmentStart else sheetAyah
                QuranPlayer.setSegment(start, sheetAyah)
                QuranPlayer.play(surah!!.number, start)
                toast = "هيكرر من ${arabicNumeral(start)} لـ ${arabicNumeral(sheetAyah)}"
                sheetAyah = 0
            },
            onTafsir = { tafsirAyah = sheetAyah; sheetAyah = 0 },
            onFav = { Store.db.toggleQuranFav(surah!!.number, sheetAyah); favVersion += 1; toast = "اتحدّثت المفضلة."; sheetAyah = 0 },
            onBookmark = {
                val added = Store.db.toggleBookmark(surah!!.number, sheetAyah)
                toast = if (added) "اتحفظت في المحفوظات." else "اتشالت من المحفوظات."
                sheetAyah = 0
            },
            onPlaylist = { showPlaylists = true }
        )
    }

    if (showPlaylists && surah != null) {
        PlaylistPicker(
            surah = surah!!.number,
            ayah = if (sheetAyah > 0) sheetAyah else (if (QuranPlayer.ayah > 0) QuranPlayer.ayah else 1),
            newName = newListName,
            onName = { newListName = it },
            onDismiss = { showPlaylists = false },
            onToast = { toast = it }
        )
    }

    if (showRepeat) {
        val options = listOf("مرة واحدة", "٢ مرات", "٣ مرات", "٥ مرات", "١٠ مرات", "بلا نهاية")
        val values = listOf(1, 2, 3, 5, 10, 0)
        val sel = values.indexOf(QuranPlayer.repeatTimes).coerceAtLeast(0)
        com.mstudio.mawaqit.ui.ChoiceSheet("تكرار الآية", options, sel, { showRepeat = false }) { i ->
            QuranPlayer.setRepeat(values[i])
            showRepeat = false
        }
    }

    if (showSleep) {
        val options = listOf("مقفول", "٥ دقايق", "١٠ دقايق", "١٥ دقيقة", "٣٠ دقيقة", "٦٠ دقيقة")
        val values = listOf(0, 5, 10, 15, 30, 60)
        val running = QuranPlayer.sleepLeftSec
        val sleepSel = if (running <= 0) 0 else values.indexOfFirst { it > 0 && running <= it * 60 }.coerceAtLeast(0)
        com.mstudio.mawaqit.ui.ChoiceSheet("مؤقت النوم", options, sleepSel, { showSleep = false }) { i ->
            QuranPlayer.setSleep(values[i])
            showSleep = false
            toast = if (values[i] == 0) "المؤقت اتقفل." else "هيقفل التشغيل بعد ${values[i]} دقيقة."
        }
    }

    if (toast != null) {
        com.mstudio.mawaqit.ui.MqToast(toast!!, true)
        LaunchedEffect(toast) {
            kotlinx.coroutines.delay(2200)
            toast = null
        }
    }
}

@Composable
private fun PlayerPanel(
    surahNumber: Int,
    onOpenReciters: () -> Unit,
    onShowRepeat: () -> Unit,
    onShowSleep: () -> Unit,
    toast: (String) -> Unit,
    onFav: (Int) -> Unit,
    currentAyah: () -> Int
) {
    val c = LocalMqColors.current
    val reciter = Reciters.byId(Store.reciterId)
    val playing = QuranPlayer.playing
    val buffering = QuranPlayer.buffering
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(20.dp)).padding(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(c.surface2).clickable { QuranPlayer.prevAyah() }, contentAlignment = Alignment.Center) {
                MqIc(MqIcon.Prev, 17.dp, c.textSec)
            }
            Spacer(Modifier.width(10.dp))
            Box(Modifier.size(50.dp).clip(CircleShape).background(if (c.isDark) c.gold else c.green).clickable { QuranPlayer.toggle(surahNumber, 1) }, contentAlignment = Alignment.Center) {
                MqIc(if (playing) MqIcon.Pause else MqIcon.Play, 22.dp, if (c.isDark) Color(0xFF1A1409) else Color.White)
            }
            Spacer(Modifier.width(10.dp))
            Box(Modifier.size(42.dp).clip(CircleShape).background(c.surface2).clickable { QuranPlayer.nextAyah() }, contentAlignment = Alignment.Center) {
                MqIc(MqIcon.Next, 17.dp, c.textSec)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        buffering -> "بيحمّل…"
                        playing -> if (QuranPlayer.ayah > 0) "آية ${arabicNumeral(QuranPlayer.ayah)}" else "بيشتغل"
                        QuranPlayer.surah > 0 -> "متوقف"
                        else -> "اضغط لتشغيل السورة"
                    },
                    style = MqType.body, color = c.textPri, maxLines = 1
                )
                Text(reciter.label, style = MqType.label, color = c.textTer, maxLines = 1)
            }
            val a = currentAyah()
            if (a > 0) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(c.surface2).clickable { onFav(a) }, contentAlignment = Alignment.Center) {
                    MqIc(MqIcon.Bookmark, 16.dp, c.gold)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SmallChip(
                text = when (QuranPlayer.repeatTimes) {
                    1 -> "تكرار: مرة"
                    0 -> "تكرار: ∞"
                    else -> "تكرار: ${arabicNumeral(QuranPlayer.repeatTimes)}×"
                },
                active = QuranPlayer.repeatTimes != 1 && QuranPlayer.mode != "surah",
                modifier = Modifier.weight(1f)
            ) {
                if (QuranPlayer.mode == "surah") toast("التكرار شغال مع التتبع آية بآية. ده ملف سورة كاملة.")
                else onShowRepeat()
            }
            SmallChip(
                text = if (QuranPlayer.sleepLeftSec > 0) "النوم: ${QuranPlayer.sleepLabel()}" else "مؤقت النوم",
                active = QuranPlayer.sleepLeftSec > 0,
                modifier = Modifier.weight(1f)
            ) { onShowSleep() }
            SmallChip(
                text = if (QuranPlayer.autoNext) "السورة اللي بعدها" else "بدون تلقائي",
                active = QuranPlayer.autoNext,
                modifier = Modifier.weight(1f)
            ) { QuranPlayer.updateAutoNext(!QuranPlayer.autoNext) }
        }
        if (QuranPlayer.mode == "surah" && QuranPlayer.segmentStart > 0) {
            Spacer(Modifier.height(6.dp))
            Text("المقطع شغال مع التتبع آية بآية بس.", style = MqType.label, color = c.textTer)
        }
        if (QuranPlayer.segmentStart > 0) {
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "المقطع: ${arabicNumeral(QuranPlayer.segmentStart)} ← ${arabicNumeral(QuranPlayer.segmentEnd)}",
                    style = MqType.label, color = c.gold, modifier = Modifier.weight(1f)
                )
                Text("إلغاء", style = MqType.label, color = c.textSec, modifier = Modifier.clickable { QuranPlayer.clearSegment(); toast("اتلغى تكرار المقطع.") })
            }
        }
        if (QuranPlayer.error != null) {
            Spacer(Modifier.height(6.dp))
            Text(QuranPlayer.error!!, style = MqType.label, color = c.red)
        }
        if (QuranPlayer.notice != null) {
            Spacer(Modifier.height(6.dp))
            Text(QuranPlayer.notice!!, style = MqType.label, color = c.textTer)
        }
        if (QuranPlayer.offline) {
            Spacer(Modifier.height(6.dp))
            Text("بيشتغل من الملف المحفوظ — تتبّع الآية محتاج نت.", style = MqType.label, color = c.textTer)
        }
    }
}

@Composable
private fun SmallChip(text: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalMqColors.current
    Box(
        modifier.height(34.dp).clip(RoundedCornerShape(11.dp))
            .background(if (active) c.gold.copy(alpha = 0.14f) else c.surface2)
            .border(1.dp, if (active) c.gold.copy(alpha = 0.5f) else c.border, RoundedCornerShape(11.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MqType.label.copy(fontSize = 11.sp), color = if (active) c.gold else c.textSec, maxLines = 1)
    }
}

@Composable
private fun AyahSheet(
    surah: Surah,
    ayah: Int,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onRepeatOne: () -> Unit,
    onSegmentStart: () -> Unit,
    onSegmentEnd: () -> Unit,
    onTafsir: () -> Unit,
    onFav: () -> Unit,
    onPlaylist: () -> Unit,
    onBookmark: () -> Unit
) {
    val c = LocalMqColors.current
    SheetScrim(onDismiss = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(c.surface).border(1.dp, c.border, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Text("${surah.name} — آية ${arabicNumeral(ayah)}", style = MqType.cardTitle, color = c.textPri)
            Spacer(Modifier.height(8.dp))
            Text(surah.ayahs.getOrNull(ayah - 1) ?: "", style = MqType.verse.copy(fontSize = 18.sp, lineHeight = 34.sp), color = c.textSec, maxLines = 3)
            Spacer(Modifier.height(10.dp))
            SheetAction("تشغيل من الآية دي", MqIcon.Play, onPlay)
            SheetAction("كرّر الآية ٣ مرات", MqIcon.Refresh, onRepeatOne)
            SheetAction("ابدأ المقطع من هنا", MqIcon.Plus, onSegmentStart)
            SheetAction("اقفل المقطع عند الآية دي", MqIcon.Check, onSegmentEnd)
            SheetAction("التفسير الميسر", MqIcon.Book, onTafsir)
            SheetAction("المفضلة", MqIcon.Bookmark, onFav)
            SheetAction("حفظ في المحفوظات", MqIcon.Bookmark, onBookmark)
            SheetAction("أضف لقائمة تشغيل", MqIcon.Sparkle, onPlaylist)
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun SheetAction(label: String, icon: MqIcon, onClick: () -> Unit) {
    val c = LocalMqColors.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onClick() }.padding(horizontal = 6.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MqIc(icon, 17.dp, c.textSec)
        Spacer(Modifier.width(10.dp))
        Text(label, style = MqType.body, color = c.textPri)
    }
}

@Composable
private fun PlaylistPicker(
    surah: Int,
    ayah: Int,
    newName: String,
    onName: (String) -> Unit,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    val c = LocalMqColors.current
    var version by remember { mutableStateOf(0) }
    val lists = remember(version) { Store.db.playlists() }
    SheetScrim(onDismiss = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(c.surface).border(1.dp, c.border, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Text("أضف لقائمة تشغيل", style = MqType.cardTitle, color = c.textPri)
            Spacer(Modifier.height(8.dp))
            Column(Modifier.height(220.dp).verticalScroll(rememberScrollState())) {
                lists.forEach { (id, name) ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                            Store.db.addToPlaylist(id, surah, ayah)
                            onToast("اتضافت للقائمة «$name».")
                            onDismiss()
                        }.padding(vertical = 12.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MqIc(MqIcon.Sparkle, 16.dp, c.textSec)
                        Spacer(Modifier.width(10.dp))
                        Text(name, style = MqType.body, color = c.textPri)
                    }
                }
                if (lists.isEmpty()) Text("مفيش قوائم لسه. اعمل واحدة من تحت.", style = MqType.helper, color = c.textSec)
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(12.dp)).background(c.surface2).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    if (newName.isEmpty()) Text("اسم قائمة جديدة", style = MqType.helper, color = c.textTer)
                    BasicTextField(
                        value = newName, onValueChange = onName, singleLine = true,
                        textStyle = MqType.body.copy(color = c.textPri), cursorBrush = SolidColor(c.gold)
                    )
                }
                Text("إنشاء", style = MqType.label, color = c.gold, modifier = Modifier.clickable {
                    if (newName.isNotBlank()) {
                        val id = Store.db.createPlaylist(newName.trim())
                        Store.db.addToPlaylist(id, surah, ayah)
                        onName("")
                        version += 1
                        onToast("اتعملت القائمة واتضافت.")
                        onDismiss()
                    }
                })
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
