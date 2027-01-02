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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mstudio.mawaqit.data.Adhkar
import com.mstudio.mawaqit.data.Hijri
import com.mstudio.mawaqit.data.PrayerTimes
import com.mstudio.mawaqit.data.Store
import com.mstudio.mawaqit.ui.CountdownRing
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqCard
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.Pill
import com.mstudio.mawaqit.ui.ProgressBar
import com.mstudio.mawaqit.ui.SectionLabel
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

@Composable
fun HomeScreen(onOpenQuran: () -> Unit, onOpenAdhkar: () -> Unit, onOpenRamadan: () -> Unit, onOpenSettings: () -> Unit, onOpenProfile: () -> Unit = {}, onOpenCalendar: () -> Unit = {}, onOpenMoon: () -> Unit = {}, onOpenSurah: (Int, Int) -> Unit = { _, _ -> }, onOpenOccasions: () -> Unit = {}) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var toolsOpen by remember { mutableStateOf(false) }
    val c = LocalMqColors.current
    val today = remember { LocalDate.now(Store.cityZone()) }
    var now by remember { mutableStateOf(Store.nowLocal()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Store.nowLocal()
            delay(1000)
        }
    }
    val set = remember(now.minute, Store.method, Store.asr, Store.cityLabel) { Store.todaySet(now.toLocalDate()) }
    val triple = remember(now.minute, set) { Store.nextPrayer(now) }
    val nextName = triple.first
    val nextHour = triple.second
    val nextDay = triple.third
    val current = now.hour + now.minute / 60.0 + now.second / 3600.0
    val diffHours = if (nextDay == now.toLocalDate()) nextHour - current else (24 - current) + nextHour
    val totalSec = (diffHours * 3600).toLong().coerceAtLeast(0)
    val hh = totalSec / 3600
    val mm = (totalSec % 3600) / 60
    val ss = totalSec % 60
    val countdown = if (hh > 0) String.format(Locale.US, "%d:%02d:%02d", hh, mm, ss)
    else String.format(Locale.US, "%02d:%02d", mm, ss)
    val prevHour = set.ordered().lastOrNull { !it.second.isNaN() && it.second <= current }?.second ?: 0.0
    // After Isha the coming prayer is tomorrow's Fajr, so the window has to run to the end of the
    // night instead of going negative (which left the ring empty all night).
    val span = (if (nextDay != now.toLocalDate()) (24.0 - prevHour) + nextHour else nextHour - prevHour)
        .let { if (it <= 0) 1.0 else it }
    val progress = (1.0 - (diffHours / span)).coerceIn(0.0, 1.0).toFloat()
    val minutesLeft = (diffHours * 60).toInt()

    Column(Modifier.fillMaxWidth().padding(horizontal = MqDims.margin)) {
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.clip(CircleShape).background(c.surface).border(1.dp, c.border, CircleShape)
                    .clickable { onOpenSettings() }.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MqIc(MqIcon.Pin, 15.dp, c.gold)
                Spacer(Modifier.width(6.dp))
                Text(Store.cityLabel, style = MqType.helper, color = c.textPri)
                Spacer(Modifier.width(6.dp))
                MqIc(MqIcon.Chevron, 13.dp, c.textTer)
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(38.dp).clip(CircleShape).background(c.surface).border(1.dp, c.border, CircleShape).clickable { onOpenSettings() }, contentAlignment = Alignment.Center) {
                MqIc(MqIcon.Bell, 18.dp, c.textSec)
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { onOpenCalendar() }) {
            Text(Hijri.of(today), style = MqType.hero.copy(fontSize = 30.sp), color = c.textPri)
            Spacer(Modifier.width(8.dp))
            MqIc(MqIcon.Chevron, 14.dp, c.textTer)
        }
        Spacer(Modifier.height(4.dp))
        Text("${Hijri.weekday(today)}، ${Hijri.gregorian(today)} · ${Store.cityLabel.substringBefore("،")}",
            style = MqType.helper, color = c.textSec)
        Spacer(Modifier.height(16.dp))

        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.linearGradient(
                        if (c.isDark) listOf(Color(0xFF131C28), Color(0xFF0E1520))
                        else listOf(Color(0xFFFFFFFF), Color(0xFFFBF7EE))
                    )
                )
                .border(1.dp, if (c.isDark) c.gold.copy(alpha = 0.22f) else c.border, RoundedCornerShape(26.dp))
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CountdownRing(progress = progress, timeText = countdown, caption = "متبقي", size = 132.dp, strokeWidth = 7.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text("الصلاة القادمة", style = MqType.label, color = c.textSec)
                    Text(nextName, style = MqType.hero, color = c.textPri)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "الأذان ${PrayerTimes.format12(nextHour)} · بعد $minutesLeft دقيقة",
                        style = MqType.helper, color = c.textSec, textAlign = TextAlign.End
                    )
                    Spacer(Modifier.height(10.dp))
                    Pill(if (Store.notifications) "التنبيه مفعّل" else "التنبيه مغلق", if (Store.notifications) c.green else c.textTer)
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            set.ordered().reversed().forEach { pair ->
                val name = pair.first
                val hour = pair.second
                val active = name == nextName
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                        .background(if (active) (if (c.isDark) c.gold.copy(alpha = 0.14f) else c.surface) else c.surface)
                        .border(1.dp, if (active) c.gold.copy(alpha = 0.55f) else c.border, RoundedCornerShape(14.dp))
                        .padding(vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(name, style = MqType.label.copy(fontSize = 10.sp), color = if (active) c.gold else c.textSec, maxLines = 1)
                    Spacer(Modifier.height(4.dp))
                    Text(PrayerTimes.format12(hour), style = MqType.helper.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = if (active) c.gold else c.textPri)
                }
            }
        }
        Spacer(Modifier.height(20.dp))

        // آية اليوم: one ayah a day, and a button that turns it into a picture to send.
        val daily = remember(today) { com.mstudio.mawaqit.data.DailyAyah.of(context, today) }
        if (daily != null) {
            MqCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("آية اليوم", style = MqType.label, color = c.gold, modifier = Modifier.weight(1f))
                        Box(
                            Modifier.size(32.dp).clip(RoundedCornerShape(11.dp)).background(c.gold.copy(alpha = 0.12f))
                                .clickable { runCatching { com.mstudio.mawaqit.data.AyahShare.share(context, daily) } },
                            contentAlignment = Alignment.Center
                        ) { MqIc(MqIcon.Share, 15.dp, c.gold) }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        daily.text + " ﴿" + daily.ayah + "﴾",
                        style = MqType.verse.copy(fontSize = 20.sp, lineHeight = 38.sp),
                        color = c.textPri, textAlign = TextAlign.Center,
                        maxLines = 4, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "سورة ${daily.surahName} · آية ${daily.ayah}",
                            style = MqType.label, color = c.textTer, modifier = Modifier.weight(1f)
                        )
                        Text(
                            "اقرأ السورة",
                            style = MqType.label, color = c.gold,
                            modifier = Modifier.clickable { onOpenSurah(daily.surah, daily.ayah) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // The tools card starts closed; tapping the header opens it in place and shows the tools.
        Spacer(Modifier.height(4.dp))
        MqCard(Modifier.fillMaxWidth(), pad = 0.dp) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().clickable { toolsOpen = !toolsOpen }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(c.gold.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) { MqIc(MqIcon.Sparkle, 18.dp, c.gold) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("الأدوات", style = MqType.cardTitle, color = c.textPri)
                        Text(
                            if (toolsOpen) "دوس تقفلها" else "الأهلة والتقويم والأذكار وغيرها",
                            style = MqType.label, color = c.textTer
                        )
                    }
                    Text(
                        if (toolsOpen) "إخفاء" else "اعرض",
                        style = MqType.label, color = c.gold
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier.size(24.dp).graphicsLayer { rotationZ = if (toolsOpen) 90f else 0f },
                        contentAlignment = Alignment.Center
                    ) { MqIc(MqIcon.Chevron, 16.dp, c.textSec) }
                }
                if (toolsOpen) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                        com.mstudio.mawaqit.ui.ListRow(MqIcon.Moon, "الأهلة", subtitle = "خرائط رؤية الهلال شهر بشهر", onClick = onOpenMoon)
                        com.mstudio.mawaqit.ui.ListRow(MqIcon.Calendar, "التقويم الهجري", subtitle = "الشهور والمناسبات", onClick = onOpenCalendar)
                        com.mstudio.mawaqit.ui.ListRow(MqIcon.Bell, "المناسبات الهجرية", subtitle = "وموعد كل مناسبة بالتاريخ الميلادي", onClick = onOpenOccasions)
                        com.mstudio.mawaqit.ui.ListRow(MqIcon.Book, "القرآن", subtitle = "114 سورة وتلاوة", onClick = onOpenQuran)
                        com.mstudio.mawaqit.ui.ListRow(MqIcon.Sparkle, "الأذكار", subtitle = "صباح ومساء وبعد الصلاة والنوم", onClick = onOpenAdhkar)
                        com.mstudio.mawaqit.ui.ListRow(MqIcon.Person, "الملف الشخصي", subtitle = "إحصاءاتك على الجهاز", onClick = onOpenProfile)
                        com.mstudio.mawaqit.ui.ListRow(MqIcon.Gear, "الإعدادات", subtitle = "الحساب والتنبيهات والوضع", onClick = onOpenSettings)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        val day = today.toString()
        // Evening adhkar from Asr (≈15:00) until Fajr, morning ones for the rest of the day.
        val hour = now.hour
        val cat = if (hour in 15..23 || hour < 4) Adhkar.evening else Adhkar.morning
        val done = remember(now.minute) { Store.db.dhikrDoneToday(cat.id, day) }
        MqCard(Modifier.fillMaxWidth(), onClick = onOpenAdhkar) {
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    MqIc(MqIcon.Sparkle, 16.dp, c.gold)
                    Spacer(Modifier.width(8.dp))
                    Text(cat.title, style = MqType.cardTitle, color = c.textPri, modifier = Modifier.weight(1f))
                    Text("$done من ${cat.count}", style = MqType.label, color = c.gold)
                }
                Spacer(Modifier.height(10.dp))
                ProgressBar(done.toFloat() / cat.count.toFloat())
            }
        }
        Spacer(Modifier.height(12.dp))

        MqCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("آية اليوم", style = MqType.label, color = c.textTer)
                    Spacer(Modifier.weight(1f))
                    Text("الرعد · ١١", style = MqType.label, color = c.gold)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "إِنَّ اللَّهَ لَا يُغَيِّرُ مَا بِقَوْمٍ حَتَّى يُغَيِّرُوا مَا بِأَنْفُسِهِمْ",
                    style = MqType.verse.copy(fontSize = 21.sp), color = c.textPri, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }

}

@Composable
private fun QuickCard(label: String, icon: MqIcon, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalMqColors.current
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(20.dp))
            .clickable { onClick() }.padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(if (c.isDark) c.gold.copy(alpha = 0.12f) else c.surface2), contentAlignment = Alignment.Center) {
            MqIc(icon, 18.dp, c.gold)
        }
        Spacer(Modifier.height(8.dp))
        Text(label, style = MqType.helper.copy(fontWeight = FontWeight.Medium), color = c.textPri)
    }
}
