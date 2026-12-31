package com.mstudio.mawaqit.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mstudio.mawaqit.data.Audio
import com.mstudio.mawaqit.data.Downloader
import com.mstudio.mawaqit.data.QuranPlayer
import com.mstudio.mawaqit.data.QuranRepo
import com.mstudio.mawaqit.data.Reciter
import com.mstudio.mawaqit.data.Reciters
import com.mstudio.mawaqit.data.Store
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqCard
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.PrimaryButton
import com.mstudio.mawaqit.ui.ProgressBar
import com.mstudio.mawaqit.ui.SecondaryButton
import com.mstudio.mawaqit.ui.Segmented
import com.mstudio.mawaqit.ui.TopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun arNum(n: Int): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return n.toString().map { digits[it - '0'] }.joinToString("")
}

@Composable
fun ReciterPickerScreen(onBack: () -> Unit, onPicked: () -> Unit) {
    val c = LocalMqColors.current
    var query by remember { mutableStateOf("") }
    val list = remember(query) { Reciters.search(query) }
    Column(Modifier.fillMaxSize().padding(horizontal = MqDims.margin)) {
        TopBar(title = "القراء", onBack = onBack)
        Row(
            Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp))
                .background(c.surface).border(1.dp, c.border, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MqIc(MqIcon.Search, 16.dp, c.textTer)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text("ابحث باسم القارئ", style = MqType.helper, color = c.textTer)
                BasicTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    textStyle = MqType.body.copy(color = c.textPri), cursorBrush = SolidColor(c.gold)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("مكتبة قراء مصر", style = MqType.section, color = c.textPri)
        Text("كل التلاوات من مصادر عامة مجانية — بدون سيرفر بتاعنا.", style = MqType.label, color = c.textTer)
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.fillMaxWidth()) {
            items(list.size) { i ->
                val r = list[i]
                val selected = r.id == Store.reciterId
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(16.dp))
                        .background(c.surface)
                        .border(1.dp, if (selected) c.gold.copy(alpha = 0.6f) else c.border, RoundedCornerShape(16.dp))
                        .clickable {
                            QuranPlayer.init(Store.appContext)
                            QuranPlayer.setReciter(r.id)
                            onPicked()
                        }.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(c.gold.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                        MqIc(MqIcon.Play, 16.dp, c.gold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.name, style = MqType.body, color = c.textPri)
                        Text(
                            buildString {
                                append(r.style)
                                append(" · ")
                                append(if (r.tracksAyah) "تتبّع الآية" else "سورة كاملة")
                                if (r.surahCount < 114) { append(" · ${arNum(r.surahCount)} سورة متاحة") }
                            },
                            style = MqType.label, color = c.textTer
                        )
                    }
                    if (selected) MqIc(MqIcon.Check, 18.dp, c.gold)
                }
            }
        }
    }
}

@Composable
fun DownloadsScreen(onBack: () -> Unit, onOpenReciters: () -> Unit) {
    val c = LocalMqColors.current
    val context = LocalContext.current
    var version by remember { mutableStateOf(0) }
    var confirmAll by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }
    val reciter = Reciters.byId(Store.reciterId)
    val count = remember(version) { Audio.count(context, reciter.id) }
    val sizeMb = remember(version) { Audio.sizeBytes(context, reciter.id) / (1024 * 1024) }

    Column(Modifier.fillMaxSize().padding(horizontal = MqDims.margin)) {
        TopBar(title = "التحميلات", onBack = onBack)
        MqCard(Modifier.fillMaxWidth(), onClick = { onOpenReciters() }) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("القارئ", style = MqType.label, color = c.textTer)
                    Text(reciter.label, style = MqType.cardTitle, color = c.textPri)
                    Text("${arNum(count)} سورة محفوظة · ${arNum(sizeMb.toInt())} ميجا", style = MqType.label, color = c.textSec)
                }
                Text("تغيير", style = MqType.label, color = c.gold)
            }
        }
        Spacer(Modifier.height(10.dp))
        if (Downloader.busy) {
            val total = Downloader.total.coerceAtLeast(1)
            MqCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth()) {
                    Text("بننزّل ${arNum(Downloader.currentSurah)}… (${arNum(Downloader.done)}/${arNum(total)})", style = MqType.body, color = c.textPri)
                    Spacer(Modifier.height(8.dp))
                    ProgressBar(Downloader.done.toFloat() / total, height = 6.dp)
                    Spacer(Modifier.height(8.dp))
                    SecondaryButton("إيقاف التحميل", onClick = { Downloader.cancel() }, modifier = Modifier.fillMaxWidth())
                }
            }
        } else {
            PrimaryButton("تحميل المصحف كامل", onClick = { confirmAll = true }, modifier = Modifier.fillMaxWidth(), icon = MqIcon.Download)
        }
        if (toast != null) {
            Spacer(Modifier.height(6.dp))
            Text(toast!!, style = MqType.label, color = c.gold)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("السور", style = MqType.section, color = c.textPri, modifier = Modifier.weight(1f))
            Text("حذف الكل", style = MqType.label, color = c.red, modifier = Modifier.clickable {
                Audio.deleteAll(context, reciter.id)
                version += 1
                toast = "اتشالت كل ملفات ${reciter.name}."
            })
        }
        Spacer(Modifier.height(6.dp))
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            items(114) { idx ->
                val s = idx + 1
                val surah = remember(s, version) { QuranRepo.surah(context, s) }
                val saved = remember(s, version, reciter.id) { Audio.isDownloaded(context, reciter.id, s) }
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 4.dp).clip(RoundedCornerShape(14.dp))
                        .background(c.surface).border(1.dp, c.border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(arNum(s), style = MqType.label, color = c.textTer, modifier = Modifier.width(28.dp))
                    Text(surah?.name ?: "سورة $s", style = MqType.body, color = c.textPri, modifier = Modifier.weight(1f))
                    if (saved) {
                        Text("محفوظة", style = MqType.label, color = c.gold)
                        Spacer(Modifier.width(10.dp))
                        Text("حذف", style = MqType.label, color = c.red, modifier = Modifier.clickable {
                            Audio.delete(context, reciter.id, s)
                            version += 1
                        })
                    } else {
                        Text("تنزيل", style = MqType.label, color = c.textSec, modifier = Modifier.clickable {
                            Downloader.startOne(context, reciter, s) { ok ->
                                version += 1
                                toast = if (ok) "اتحمّلت ${surah?.name ?: "السورة"}." else "التحميل فشل. جرّب تاني."
                            }
                        })
                    }
                }
            }
        }
    }

    if (confirmAll) {
        com.mstudio.mawaqit.ui.ConfirmSheet(
            title = "تحميل المصحف كامل",
            body = "هننزّل ١١٤ سورة بصوت ${reciter.name} — تقريباً ٣٠٠ ميجا، وبياخد وقت على النت البطيء. تحب نكمل؟",
            confirmLabel = "ابدأ التحميل",
            onCancel = { confirmAll = false },
            onConfirm = {
                confirmAll = false
                toast = null
                Downloader.startAll(context, reciter)
            }
        )
    }
}

@Composable
fun FavoritesScreen(onBack: () -> Unit, onOpen: (Int, Int) -> Unit) {
    val c = LocalMqColors.current
    val context = LocalContext.current
    var tab by remember { mutableStateOf(0) }
    var version by remember { mutableStateOf(0) }
    val favs = remember(version) { Store.db.quranFavs() }
    val lists = remember(version) { Store.db.playlists() }
    var openList by remember { mutableStateOf<Long?>(null) }

    Column(Modifier.fillMaxSize().padding(horizontal = MqDims.margin)) {
        TopBar(title = if (openList == null) "المفضلة والقوائم" else (lists.firstOrNull { it.first == openList }?.second ?: "قائمة"), onBack = {
            if (openList != null) openList = null else onBack()
        })
        if (openList == null) {
            Segmented(listOf("المفضلة", "قوائم التشغيل"), tab, { tab = it })
            Spacer(Modifier.height(10.dp))
            if (tab == 0) {
                if (favs.isEmpty()) {
                    Text("مفيش آيات في المفضلة. دوس مطوّل على أي آية واختار «المفضلة».", style = MqType.helper, color = c.textSec)
                } else {
                    LazyColumn(Modifier.fillMaxWidth()) {
                        items(favs.size) { i ->
                            val (s, a) = favs[i]
                            val surah = remember(s) { QuranRepo.surah(context, s) }
                            MqCard(Modifier.fillMaxWidth().padding(bottom = 8.dp), onClick = { onOpen(s, a) }) {
                                Column(Modifier.fillMaxWidth()) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text("${surah?.name ?: "سورة $s"} · آية ${arNum(a)}", style = MqType.cardTitle, color = c.textPri, modifier = Modifier.weight(1f))
                                        Text("حذف", style = MqType.label, color = c.red, modifier = Modifier.clickable {
                                            Store.db.toggleQuranFav(s, a)
                                            version += 1
                                        })
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(surah?.ayahs?.getOrNull(a - 1) ?: "", style = MqType.body.copy(fontSize = 13.sp), color = c.textSec, maxLines = 2)
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(Modifier.fillMaxWidth()) {
                    items(lists.size) { i ->
                        val (id, name) = lists[i]
                        val items = remember(id, version) { Store.db.playlistItems(id) }
                        MqCard(Modifier.fillMaxWidth().padding(bottom = 8.dp), onClick = { openList = id }) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(name, style = MqType.cardTitle, color = c.textPri)
                                    Text("${arNum(items.size)} آية", style = MqType.label, color = c.textTer)
                                }
                                Text("حذف", style = MqType.label, color = c.red, modifier = Modifier.clickable {
                                    Store.db.deletePlaylist(id)
                                    version += 1
                                })
                            }
                        }
                    }
                    if (lists.isEmpty()) {
                        item { Text("مفيش قوائم لسه. اعمل قائمة من أي آية (دوس مطوّل ← أضف لقائمة تشغيل).", style = MqType.helper, color = c.textSec) }
                    }
                }
            }
        } else {
            val id = openList!!
            val items = remember(id, version) { Store.db.playlistItems(id) }
            if (items.isEmpty()) {
                Text("القائمة فاضية.", style = MqType.helper, color = c.textSec)
            } else {
                PrimaryButton("شغّل القائمة", onClick = {
                    val first = items.firstOrNull()
                    if (first != null) {
                        QuranPlayer.init(context)
                        // A segment only makes sense inside one surah; across surahs it would jump
                        // back to a wrong ayah, so it is cleared instead.
                        if (items.all { it.first == first.first }) {
                            QuranPlayer.setSegment(first.second, items.last().second)
                        } else {
                            QuranPlayer.clearSegment()
                        }
                        QuranPlayer.play(first.first, first.second)
                    }
                }, modifier = Modifier.fillMaxWidth(), icon = MqIcon.Play)
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.fillMaxWidth()) {
                    items(items.size) { i ->
                        val (s, a) = items[i]
                        val surah = remember(s) { QuranRepo.surah(context, s) }
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(14.dp))
                                .background(c.surface).border(1.dp, c.border, RoundedCornerShape(14.dp))
                                .clickable { onOpen(s, a) }.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("${surah?.name ?: "سورة $s"} · آية ${arNum(a)}", style = MqType.body, color = c.textPri)
                                Text(surah?.ayahs?.getOrNull(a - 1) ?: "", style = MqType.label, color = c.textTer, maxLines = 1)
                            }
                            Text("حذف", style = MqType.label, color = c.red, modifier = Modifier.clickable {
                                Store.db.removeFromPlaylist(id, s, a)
                                version += 1
                            })
                        }
                    }
                }
            }
        }
    }
}

/** Small bar above the tab bar so playback stays controllable from anywhere. */
@Composable
fun NowPlayingBar(onOpen: () -> Unit) {
    val c = LocalMqColors.current
    val context = LocalContext.current
    val tawsheeh = QuranPlayer.mode == "tawsheeh"
    if (QuranPlayer.surah <= 0 && !tawsheeh) return
    val surah = remember(QuranPlayer.surah) { QuranRepo.surah(context, QuranPlayer.surah) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp)).background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(16.dp))
            .clickable { onOpen() }.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(c.gold.copy(alpha = 0.14f)).clickable {
            if (tawsheeh) QuranPlayer.resumeOrPlay() else QuranPlayer.toggle()
        }, contentAlignment = Alignment.Center) {
            MqIc(if (QuranPlayer.playing) MqIcon.Pause else MqIcon.Play, 15.dp, c.gold)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (tawsheeh) QuranPlayer.externalTitle else (surah?.name ?: "القرآن"),
                style = MqType.body, color = c.textPri, maxLines = 1
            )
            Text(
                if (tawsheeh) QuranPlayer.externalSubtitle
                else if (QuranPlayer.ayah > 0) "آية ${arNum(QuranPlayer.ayah)} · ${Reciters.byId(Store.reciterId).name}"
                else Reciters.byId(Store.reciterId).name,
                style = MqType.label, color = c.textTer, maxLines = 1
            )
        }
        Text("إيقاف", style = MqType.label, color = c.textSec, modifier = Modifier.clickable { QuranPlayer.stop() })
    }
}
