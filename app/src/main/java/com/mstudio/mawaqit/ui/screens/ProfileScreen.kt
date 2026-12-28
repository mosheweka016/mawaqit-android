package com.mstudio.mawaqit.ui.screens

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mstudio.mawaqit.data.Store
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqCard
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqSwitch
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.SectionLabel
import com.mstudio.mawaqit.ui.TopBar
import java.time.LocalDate

@Composable
fun ProfileScreen(onOpenSettings: () -> Unit, onOpenBookmarks: () -> Unit) {
    val c = LocalMqColors.current
    var notif by remember { mutableStateOf(Store.notifications) }
    var editing by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf(Store.userName) }
    val stats = remember { Store.stats() }
    val bookmarks = remember { Store.db.bookmarkCount() }

    Column(Modifier.fillMaxWidth().padding(horizontal = MqDims.margin)) {
        TopBar(title = "الملف الشخصي") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(14.dp)).clickable { editing = true }, contentAlignment = Alignment.Center) {
                    MqIc(MqIcon.Edit, 18.dp, c.textSec)
                }
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(14.dp)).clickable { onOpenSettings() }, contentAlignment = Alignment.Center) {
                    MqIc(MqIcon.Gear, 18.dp, c.textSec)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(Store.userName, style = MqType.cardTitle.copy(fontSize = 18.sp), color = c.textPri)
                Text("${Store.cityLabel} · بياناتك على هذا الجهاز", style = MqType.label, color = c.textSec)
            }
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier.size(62.dp).clip(RoundedCornerShape(20.dp))
                    .background(if (c.isDark) Color(0xFF16302A) else c.green)
                    .border(1.dp, c.gold.copy(alpha = 0.4f), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) { Text("م", style = MqType.section, color = if (c.isDark) c.gold else Color.White) }
        }
        Spacer(Modifier.height(16.dp))

        MqCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Stat(stats.pages.toString(), "صفحة قراءة")
                Divider()
                Stat(stats.adhkar.toString(), "ذكر هذا الشهر")
                Divider()
                Stat(stats.streak.toString(), "يوم متتالي", gold = true)
            }
        }
        Spacer(Modifier.height(12.dp))

        MqCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${stats.adherence}%", style = MqType.cardTitle, color = c.gold)
                    Spacer(Modifier.weight(1f))
                    Text("الالتزام الأسبوعي", style = MqType.cardTitle, color = c.textPri)
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    val days = listOf("س", "ج", "خ", "ر", "ت", "ن", "ح")
                    stats.weekly.forEachIndexed { i, v ->
                        val max = (stats.weekly.maxOrNull() ?: 1).coerceAtLeast(1)
                        val h = 30 + (v.toFloat() / max) * 60f
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.fillMaxWidth().height(h.dp).clip(RoundedCornerShape(10.dp))
                                    .background(if (v > 0) c.gold.copy(alpha = 0.85f) else c.surface3)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(days[i % days.size], style = MqType.label, color = c.textTer)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        MqCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("آخر 28 يوم", style = MqType.label, color = c.textTer)
                    Spacer(Modifier.weight(1f))
                    Text("سجل الشهر", style = MqType.cardTitle, color = c.textPri)
                }
                Spacer(Modifier.height(12.dp))
                stats.month.chunked(14).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        row.forEach { v ->
                            val alpha = when {
                                v <= 0 -> 0.10f
                                v < 5 -> 0.35f
                                v < 15 -> 0.6f
                                else -> 1f
                            }
                            Box(Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(c.gold.copy(alpha = alpha)))
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        MqCard(Modifier.fillMaxWidth(), pad = 0.dp) {
            Column {
                Row(Modifier.fillMaxWidth().clickable { onOpenBookmarks() }.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(c.surface2), contentAlignment = Alignment.Center) { MqIc(MqIcon.Bookmark, 17.dp, c.textSec) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("المحفوظات", style = MqType.body, color = c.textPri)
                        Text("$bookmarks آية محفوظة", style = MqType.label, color = c.textTer)
                    }
                    Spacer(Modifier.width(8.dp))
                    MqIc(MqIcon.Chevron, 16.dp, c.textTer)
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(c.surface2), contentAlignment = Alignment.Center) { MqIc(MqIcon.Bell, 17.dp, c.textSec) }
                    Spacer(Modifier.width(10.dp))
                    Text("الإشعارات", style = MqType.body, color = c.textPri, modifier = Modifier.weight(1f))
                    MqSwitch(notif) { notif = it; Store.updateNotifications(it) }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (editing) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { editing = false },
            confirmButton = {
                Text("حفظ", style = MqType.button, color = c.gold, modifier = Modifier.clickable {
                    if (nameDraft.isNotBlank()) Store.setName(nameDraft.trim())
                    editing = false
                })
            },
            dismissButton = {
                Text("إلغاء", style = MqType.button, color = c.textSec, modifier = Modifier.clickable { editing = false })
            },
            title = { Text("اسمك", style = MqType.cardTitle, color = c.textPri) },
            text = {
                Column {
                    Text("الاسم بيظهر في الملف الشخصي على الجهاز بس.", style = MqType.helper, color = c.textSec)
                    Spacer(Modifier.height(10.dp))
                    androidx.compose.foundation.text.BasicTextField(
                        value = nameDraft, onValueChange = { nameDraft = it }, singleLine = true,
                        textStyle = MqType.body.copy(color = c.textPri),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(c.gold),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.surface2).padding(12.dp)
                    )
                }
            },
            containerColor = c.surface
        )
    }
}

@Composable
private fun Stat(value: String, label: String, gold: Boolean = false) {
    val c = LocalMqColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 4.dp)) {
        Text(value, style = MqType.cardTitle.copy(fontSize = 20.sp), color = if (gold) c.gold else c.textPri)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MqType.label, color = c.textSec)
    }
}

@Composable
private fun Divider() {
    val c = LocalMqColors.current
    Box(Modifier.width(1.dp).height(34.dp).background(c.border))
}
