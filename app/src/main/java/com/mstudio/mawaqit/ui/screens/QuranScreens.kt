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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import java.time.LocalDate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor

private fun arabicNumeral(n: Int): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return n.toString().map { digits[it - '0'] }.joinToString("")
}

@Composable
fun QuranScreen(onOpenSurah: (Int) -> Unit) {
    val c = LocalMqColors.current
    val context = LocalContext.current
    val surahs = remember { QuranRepo.all(context) }
    var query by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    val results = remember(query) { QuranRepo.search(context, query, 30) }
    val filtered = if (query.isBlank()) surahs else surahs.filter { it.name.contains(query) || it.number.toString() == query }

    Column(Modifier.fillMaxWidth().padding(horizontal = MqDims.margin)) {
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
        if (surahs.isEmpty()) {
            ErrorInline()
        } else if (showSearch) {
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
            if (query.length < 2) {
                Text("اكتب حرفين على الأقل", style = MqType.helper, color = c.textSec)
            } else if (results.isEmpty()) {
                Text("مفيش نتائج لـ «$query»", style = MqType.helper, color = c.textSec)
            } else {
                Text("${results.size} نتيجة", style = MqType.label, color = c.textSec)
                Spacer(Modifier.height(8.dp))
                results.forEach { pair ->
                    val s2 = pair.first
                    val ayahNo = pair.second
                    MqCard(Modifier.fillMaxWidth().padding(bottom = 8.dp), onClick = { onOpenSurah(s2.number) }) {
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
        } else {
            Text("${surahs.size} سورة · اضغط على أي سورة للقراءة", style = MqType.helper, color = c.textSec)
            Spacer(Modifier.height(12.dp))
            surahs.forEach { s ->
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(16.dp))
                        .background(c.surface).border(1.dp, c.border, RoundedCornerShape(16.dp))
                        .clickable { onOpenSurah(s.number) }.padding(horizontal = 14.dp, vertical = 12.dp),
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
            Spacer(Modifier.height(10.dp))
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

@Composable
fun QuranReaderScreen(surahNumber: Int, onBack: () -> Unit) {
    val c = LocalMqColors.current
    val context = LocalContext.current
    val surah: Surah? = remember { QuranRepo.surah(context, surahNumber) }
    var playing by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }
    var fontScale by remember { mutableStateOf(1.0f) }
    var pagesMarked by remember { mutableStateOf(0) }

    LaunchedEffect(surahNumber) {
        val s = surah ?: return@LaunchedEffect
        pagesMarked = Store.db.markPages(LocalDate.now().toString(), s.pages)
        Store.db.setReadingProgress(s.number, 1)
    }

    DisposableEffect(Unit) {
        onDispose { player?.release(); player = null }
    }

    fun toggle() {
        if (surah == null) return
        if (playing) { player?.pause(); playing = false; return }
        try {
            val p = player ?: MediaPlayer().apply {
                setDataSource("https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/${surah.number}.mp3")
                setOnPreparedListener { it.start(); playing = true }
                setOnErrorListener { _, _, _ -> error = "التلاوة محتاجة إنترنت"; playing = false; true }
                prepareAsync()
            }
            player = p
            if (player?.isPlaying == false && p.currentPosition > 0) { p.start(); playing = true }
        } catch (t: Throwable) {
            error = "التلاوة محتاجة إنترنت"
        }
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = MqDims.margin)) {
        TopBar(title = surah?.name ?: "القرآن") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
        if (surah == null) { ErrorInline(); return@Column }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("${surah.revelation} · ${surah.ayahs.size} آية", style = MqType.helper, color = c.textSec)
            Spacer(Modifier.weight(1f))
            Text("الصفحة ${surah.firstPage} · الجزء ${surah.firstJuz}", style = MqType.label, color = c.gold)
        }
        Spacer(Modifier.height(12.dp))
        MqCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    buildString {
                        surah.ayahs.forEachIndexed { i, a ->
                            append(a)
                            append(" ﴿")
                            append(arabicNumeral(i + 1))
                            append("﴾ ")
                        }
                    },
                    style = MqType.verse.copy(fontSize = (23 * fontScale).sp, lineHeight = (47 * fontScale).sp),
                    color = c.textPri, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReaderAction("حفظ", MqIcon.Bookmark, Modifier.weight(1f)) {
                saved = Store.db.toggleBookmark(surah.number, 1)
            }
            ReaderAction("مشاركة", MqIcon.Share, Modifier.weight(1f)) {
                val text = surah.ayahs.take(3).joinToString(" ") + " — " + surah.name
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
                        Text(if (playing) "بيشتغل الآن" else "تلاوة السورة كاملة · محتاجة إنترنت", style = MqType.label, color = c.textSec)
                    }
                }
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error!!, style = MqType.label, color = c.red)
                }
                Spacer(Modifier.height(10.dp))
                ProgressBar(if (playing) 0.45f else 0f, height = 4.dp)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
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
