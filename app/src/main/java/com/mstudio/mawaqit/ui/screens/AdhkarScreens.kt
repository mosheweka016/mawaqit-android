package com.mstudio.mawaqit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mstudio.mawaqit.data.Adhkar
import com.mstudio.mawaqit.data.AdhkarCategory
import com.mstudio.mawaqit.data.Store
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqCard
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.ProgressBar
import com.mstudio.mawaqit.ui.SectionLabel
import com.mstudio.mawaqit.ui.TopBar
import java.time.LocalDate

private fun catIcon(cat: AdhkarCategory): MqIcon = when (cat.icon) {
    "sun" -> MqIcon.Sun
    "moon" -> MqIcon.Moon
    "check" -> MqIcon.Check
    else -> MqIcon.Sparkle
}

@Composable
fun AdhkarScreen(onOpenCategory: (String) -> Unit) {
    val c = LocalMqColors.current
    val today = remember { LocalDate.now().toString() }
    var refresh by remember { mutableStateOf(0) }
    var tasbih by remember { mutableStateOf(0) }
    var showSearch by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val allItems = remember { Adhkar.all.flatMap { cat -> cat.items.map { cat to it } } }
    val results = remember(query) {
        if (query.trim().length < 2) emptyList() else allItems.filter { it.second.title.contains(query) || it.second.text.contains(query) }.take(30)
    }
    val favs = remember(refresh) { Store.db.favIds() }

    Column(Modifier.fillMaxWidth().padding(horizontal = MqDims.margin)) {
        TopBar(title = "الأذكار") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    MqIc(MqIcon.Bookmark, 18.dp, c.textSec)
                }
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface).border(1.dp, if (showSearch) c.gold.copy(alpha = 0.5f) else c.border, RoundedCornerShape(14.dp)).clickable { showSearch = !showSearch }, contentAlignment = Alignment.Center) {
                    MqIc(MqIcon.Search, 18.dp, if (showSearch) c.gold else c.textSec)
                }
            }
        }
        if (showSearch) {
            androidx.compose.foundation.layout.Row(
                Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(14.dp))
                    .background(c.surface).border(1.dp, c.border, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MqIc(MqIcon.Search, 16.dp, c.textTer)
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("ابحث في الأذكار", style = MqType.helper, color = c.textTer)
                    androidx.compose.foundation.text.BasicTextField(
                        value = query, onValueChange = { query = it }, singleLine = true,
                        textStyle = MqType.body.copy(color = c.textPri),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(c.gold)
                    )
                }
                if (query.isNotEmpty()) Text("مسح", style = MqType.label, color = c.gold, modifier = Modifier.clickable { query = "" })
            }
            Spacer(Modifier.height(12.dp))
            if (query.trim().length >= 2) {
                if (results.isEmpty()) {
                    Text("مفيش ذكر فيه «$query»", style = MqType.helper, color = c.textSec)
                } else {
                    results.forEach { pair ->
                        MqCard(Modifier.fillMaxWidth().padding(bottom = 8.dp), onClick = { onOpenCategory(pair.first.id) }) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(pair.second.title, style = MqType.cardTitle, color = c.textPri)
                                Spacer(Modifier.height(6.dp))
                                Text(pair.second.text, style = MqType.verse.copy(fontSize = 17.sp, lineHeight = 32.sp), color = c.textSec, maxLines = 2, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(4.dp))
                                Text(pair.first.title, style = MqType.label, color = c.textTer)
                            }
                        }
                    }
                }
            }
            return@Column
        }
        val current = Adhkar.evening
        val done = remember(refresh) { Store.db.dhikrDoneToday(current.id, today) }
        MqCard(Modifier.fillMaxWidth(), onClick = { onOpenCategory(current.id) }) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(c.gold.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                    MqIc(MqIcon.Back, 20.dp, c.gold)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(current.title, style = MqType.cardTitle, color = c.textPri)
                    Text("$done من ${current.count} · متبقية ${(current.count - done).coerceAtLeast(0)}", style = MqType.label, color = c.textSec)
                }
            }
            Spacer(Modifier.height(12.dp))
            ProgressBar(done.toFloat() / current.count.toFloat())
        }
        Spacer(Modifier.height(18.dp))
        SectionLabel("التصنيفات", "عرض الكل")
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Adhkar.all.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { cat ->
                        val catDone = Store.db.dhikrDoneToday(cat.id, today)
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(c.surface)
                                .border(1.dp, c.border, RoundedCornerShape(22.dp))
                                .clickable { onOpenCategory(cat.id) }.padding(14.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(c.gold.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                                MqIc(catIcon(cat), 18.dp, c.gold)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(cat.title, style = MqType.cardTitle.copy(fontSize = 14.sp), color = c.textPri)
                            Text(if (catDone > 0) "$catDone من ${cat.count} ذكر" else "${cat.count} ذكر", style = MqType.label, color = c.textSec)
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        SectionLabel("المفضلة")
        Spacer(Modifier.height(10.dp))
        MqCard(Modifier.fillMaxWidth(), pad = 0.dp, onClick = { onOpenCategory("prayer") }) {
            Column {
                if (favs.isEmpty()) {
                    FavRow("آية الكرسي", "تُقرأ مرة واحدة بعد كل صلاة")
                    Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
                    FavRow("سيد الاستغفار", "الصباح والمساء")
                } else {
                    val favItems = allItems.filter { favs.contains(it.second.id) }.take(4)
                    favItems.forEachIndexed { i, pair ->
                        if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
                        FavRow(pair.second.title, pair.first.title)
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        TasbihCard(tasbih) { tasbih++ ; Store.db.addDhikr("tasbih", "t1", 1, today); refresh++ }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun FavRow(title: String, subtitle: String) {
    val c = LocalMqColors.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(c.surface2), contentAlignment = Alignment.Center) {
            MqIc(MqIcon.Sparkle, 17.dp, c.gold)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            Text(title, style = MqType.body, color = c.textPri)
            Text(subtitle, style = MqType.label, color = c.textTer)
        }
        Spacer(Modifier.width(8.dp))
        MqIc(MqIcon.Chevron, 16.dp, c.textTer)
    }
}

@Composable
private fun TasbihCard(count: Int, onPlus: () -> Unit) {
    val c = LocalMqColors.current
    MqCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(56.dp).clip(CircleShape)
                    .background(if (c.isDark) c.gold else c.green)
                    .clickable { onPlus() },
                contentAlignment = Alignment.Center
            ) { MqIc(MqIcon.Plus, 24.dp, if (c.isDark) androidx.compose.ui.graphics.Color(0xFF1A1409) else androidx.compose.ui.graphics.Color.White) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text("السبحة", style = MqType.cardTitle, color = c.textPri)
                Text("اضغط للعدّ · $count مرة", style = MqType.label, color = c.textSec)
            }
            Spacer(Modifier.width(12.dp))
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(c.surface2), contentAlignment = Alignment.Center) {
                Text("$count", style = MqType.cardTitle.copy(fontSize = 18.sp), color = c.gold)
            }
        }
    }
}

@Composable
fun AdhkarReaderScreen(categoryId: String, onBack: () -> Unit) {
    val c = LocalMqColors.current
    val cat = Adhkar.byId(categoryId)
    val today = remember { LocalDate.now().toString() }
    var tick by remember { mutableStateOf(0) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = MqDims.margin)) {
        TopBar(title = cat.title) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(14.dp)).clickable { onBack() }, contentAlignment = Alignment.Center) {
                MqIc(MqIcon.Back, 18.dp, c.textPri)
            }
        }
        val done = remember(tick) { Store.db.dhikrDoneToday(cat.id, today) }
        ProgressBar(done.toFloat() / cat.count.toFloat())
        Spacer(Modifier.height(12.dp))
        cat.items.forEach { item ->
            val count = remember(tick) { Store.db.dhikrCount(cat.id, item.id, today) }
            val complete = count >= item.count
            MqCard(Modifier.fillMaxWidth().padding(bottom = 10.dp), onClick = {
                if (!complete) { Store.db.addDhikr(cat.id, item.id, 1, today); tick++ }
            }) {
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(item.title, style = MqType.cardTitle, color = c.textPri, modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
                        val fav = remember(tick) { Store.db.isFav(item.id) }
                        Box(Modifier.size(30.dp).clip(CircleShape).background(if (fav) c.gold.copy(alpha = 0.18f) else c.surface2).clickable {
                            Store.db.toggleFav(item.id); tick++
                        }, contentAlignment = Alignment.Center) {
                            MqIc(MqIcon.Bookmark, 14.dp, if (fav) c.gold else c.textTer)
                        }
                        Spacer(Modifier.width(6.dp))
                        Box(Modifier.size(30.dp).clip(CircleShape).background(if (complete) c.green.copy(alpha = 0.18f) else c.surface2), contentAlignment = Alignment.Center) {
                            Text(if (complete) "✓" else "$count/${item.count}", style = MqType.label.copy(fontSize = 10.sp), color = if (complete) c.green else c.textSec)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(item.text, style = MqType.verse.copy(fontSize = 19.sp, lineHeight = 38.sp), color = c.textPri, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    if (item.note.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(item.note, style = MqType.label, color = c.textTer, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}
