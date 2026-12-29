package com.mstudio.mawaqit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mstudio.mawaqit.data.QuranRepo
import com.mstudio.mawaqit.data.Store
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqCard
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.TopBar

@Composable
fun BookmarksScreen(onBack: () -> Unit, onOpen: (Int, Int) -> Unit) {
    val c = LocalMqColors.current
    val context = LocalContext.current
    var surahs by remember { mutableStateOf<List<com.mstudio.mawaqit.data.Surah>>(emptyList()) }
    LaunchedEffect(Unit) {
        surahs = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { QuranRepo.all(context) }
    }
    var reload by remember { mutableStateOf(0) }
    val items = remember(reload) {
        try { Store.db.bookmarksWithNotes() } catch (t: Throwable) { ArrayList<Triple<Int, Int, String>>() }
    }
    var editing by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var noteText by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = MqDims.margin)) {
        TopBar(title = "المحفوظات") {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(14.dp)).clickable { onBack() }, contentAlignment = Alignment.Center) {
                MqIc(MqIcon.Back, 18.dp, c.textPri)
            }
        }
        if (items.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                MqIc(MqIcon.Bookmark, 40.dp, c.textTertiaryOr())
                Spacer(Modifier.height(10.dp))
                Text("مفيش آيات محفوظة لسه", style = MqType.cardTitle, color = c.textPri)
                Text("افتح أي سورة واضغط «حفظ» عشان تظهر هنا.", style = MqType.helper, color = c.textSec, textAlign = TextAlign.Center)
            }
            return@Column
        }
        Text("${items.size} آية محفوظة", style = MqType.helper, color = c.textSec)
        Spacer(Modifier.height(10.dp))
        items.forEach { item ->
            val surah = surahs.firstOrNull { it.number == item.first }
            val text = surah?.ayahs?.getOrNull(item.second - 1) ?: ""
            MqCard(Modifier.fillMaxWidth().padding(bottom = 8.dp), onClick = { onOpen(item.first, item.second) }) {
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(surah?.name ?: "سورة ${item.first}", style = MqType.cardTitle, color = c.textPri, modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
                        Text("آية ${item.second}", style = MqType.label, color = c.gold)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(text, style = MqType.verse.copy(fontSize = 17.sp, lineHeight = 32.sp), color = c.textSec, maxLines = 2, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (item.third.isBlank()) "أضف ملاحظة" else item.third,
                            style = MqType.label,
                            color = if (item.third.isBlank()) c.textTer else c.textSec,
                            maxLines = 2,
                            modifier = Modifier.weight(1f).clickable {
                                editing = item.first to item.second
                                noteText = item.third
                            }
                        )
                        Text("افتح الآية", style = MqType.label, color = c.gold, modifier = Modifier.clickable { onOpen(item.first, item.second) })
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }

    val target = editing
    if (target != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { editing = null },
            confirmButton = {
                Text("حفظ", style = MqType.button, color = c.gold, modifier = Modifier.clickable {
                    Store.db.setBookmarkNote(target.first, target.second, noteText.trim())
                    editing = null
                    reload++
                })
            },
            dismissButton = { Text("إلغاء", style = MqType.button, color = c.textSec, modifier = Modifier.clickable { editing = null }) },
            title = { Text("ملاحظة على الآية", style = MqType.cardTitle, color = c.textPri) },
            text = {
                androidx.compose.foundation.text.BasicTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    textStyle = MqType.body.copy(color = c.textPri),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            containerColor = c.surface
        )
    }
}

private fun com.mstudio.mawaqit.ui.MqColors.textTertiaryOr() = textTer
