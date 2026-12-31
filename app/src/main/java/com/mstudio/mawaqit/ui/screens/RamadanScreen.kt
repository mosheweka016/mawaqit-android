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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mstudio.mawaqit.data.PrayerTimes
import com.mstudio.mawaqit.data.Ramadan
import com.mstudio.mawaqit.data.Store
import com.mstudio.mawaqit.notify.RamadanAlarms
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqCard
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqSwitch
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.PrimaryButton
import com.mstudio.mawaqit.ui.ProgressBar
import com.mstudio.mawaqit.ui.SecondaryButton
import com.mstudio.mawaqit.ui.SectionLabel
import com.mstudio.mawaqit.ui.TopBar
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime

private fun arNum(n: Int): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return n.toString().map { digits[it - '0'] }.joinToString("")
}

private fun arDigits(s: String): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return s.map { if (it in '0'..'9') digits[it - '0'] else it }.joinToString("")
}

/** "٢:١٥:٣٠" style countdown. */
private fun countdown(sec: Long): String {
    if (sec < 0) return "--"
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return arDigits(if (h > 0) String.format(java.util.Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(java.util.Locale.US, "%02d:%02d", m, s))
}

@Composable
fun RamadanScreen(onOpenSettings: () -> Unit, onOpenMoon: () -> Unit = {}, onOpenTawasheeh: () -> Unit = {}) {
    val c = LocalMqColors.current
    val context = LocalContext.current
    var now by remember { mutableStateOf(Store.nowLocal()) }
    var refresh by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            now = Store.nowLocal()
            delay(1000)
        }
    }
    val today: LocalDate = now.toLocalDate()
    val day = Ramadan.dayNumber(today)
    val fasting = Ramadan.isFastingDay(today)

    Column(Modifier.fillMaxWidth().padding(horizontal = MqDims.margin)) {
        TopBar(title = "رمضان") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface)
                        .border(1.dp, c.border, RoundedCornerShape(14.dp))
                        .clickable { Imsakiyya.share(context) },
                    contentAlignment = Alignment.Center
                ) { MqIc(MqIcon.Share, 18.dp, c.textSec) }
            }
        }
        Spacer(Modifier.height(6.dp))

        HeroCard(day = day, today = today)
        Spacer(Modifier.height(12.dp))

        if (fasting) {
            TodayCard(now = now, today = today)
            Spacer(Modifier.height(12.dp))
        }

        if (fasting) {
            WirdCard(today = today, refresh = refresh) { refresh += 1 }
            Spacer(Modifier.height(12.dp))
            SadaqahCard(today = today, refresh = refresh) { refresh += 1 }
            Spacer(Modifier.height(12.dp))
            KidsFastingCard(now = now, today = today, refresh = refresh) { refresh += 1 }
            Spacer(Modifier.height(12.dp))
        }

        if (Ramadan.inLastTen(today)) {
            QadrCard(today = today)
            Spacer(Modifier.height(12.dp))
            ItikafCard()
            Spacer(Modifier.height(12.dp))
        }

        SectionLabel("أذكار رمضان")
        Spacer(Modifier.height(8.dp))
        Ramadan.adhkar.forEach { d ->
            DuaCard(title = d.title, text = d.text, meaning = d.meaning, source = d.source)
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(6.dp))
        SectionLabel("دعاء اليوم")
        Spacer(Modifier.height(8.dp))
        val dailyIndex = ((day - 1).coerceAtLeast(0)) % Ramadan.dailyDuas.size
        val daily = Ramadan.dailyDuas[dailyIndex]
        DuaCard(title = daily.title, text = daily.text, meaning = daily.meaning, source = daily.source)
        Spacer(Modifier.height(8.dp))
        Ramadan.dailyDuas.filterIndexed { i, _ -> i != dailyIndex }.take(5).forEach { d ->
            DuaCard(title = d.title, text = d.text, meaning = d.meaning, source = d.source)
            Spacer(Modifier.height(8.dp))
        }

        MqCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().clickable { onOpenTawasheeh() }, verticalAlignment = Alignment.CenterVertically) {
                MqIc(MqIcon.Play, 18.dp, c.gold)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("تواشيح وابتهالات", style = MqType.cardTitle, color = c.textPri)
                    Text("للمنشدين القدامى — علي محمود، الفشني، البهتيمي، النقشبندي", style = MqType.label, color = c.textTer)
                }
                MqIc(MqIcon.Chevron, 16.dp, c.textTer)
            }
        }
        Spacer(Modifier.height(12.dp))

        Spacer(Modifier.height(6.dp))
        SectionLabel("الإمساكية والتنبيهات")
        Spacer(Modifier.height(8.dp))
        MqCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().clickable { Imsakiyya.share(context) }, verticalAlignment = Alignment.CenterVertically) {
                    MqIc(MqIcon.Share, 18.dp, c.gold)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("إمساكية رمضان كصورة", style = MqType.cardTitle, color = c.textPri)
                        Text("ابعتها واتساب أو حطها ستوري", style = MqType.label, color = c.textTer)
                    }
                    MqIc(MqIcon.Chevron, 16.dp, c.textTer)
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("تنبيهات رمضان", style = MqType.body, color = c.textPri)
                        Text(
                            "قبل الإفطار بـ${arNum(Ramadan.IFTAR_REMINDER)} دقيقة، والسحور قبل الإمساك، والليالي الوترية",
                            style = MqType.label, color = c.textTer
                        )
                    }
                    MqSwitch(Store.ramadanNotifs) {
                        Store.updateRamadanNotifs(it)
                        RamadanAlarms.reschedule(context)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("ثيم رمضان", style = MqType.body, color = c.textPri)
                        Text("أخضر وذهبي، بيتقفل من هنا أو من الإعدادات", style = MqType.label, color = c.textTer)
                    }
                    MqSwitch(Store.ramadanTheme) { Store.updateRamadanTheme(it) }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

/**
 * Shown when the Ramadan tab is tapped before the section opens. The tab stays in the bar; this
 * explains when it opens and how long is left, instead of hiding the tab or opening it early.
 */
@Composable
fun RamadanLockedScreen() {
    val c = LocalMqColors.current
    val today = LocalDate.now()
    val days = Ramadan.daysToOpen(today)
    Column(Modifier.fillMaxWidth().padding(horizontal = MqDims.margin)) {
        TopBar(title = "رمضان")
        Spacer(Modifier.height(10.dp))
        MqCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(64.dp).clip(RoundedCornerShape(22.dp)).background(c.gold.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) { MqIc(MqIcon.Moon, 26.dp, c.gold) }
                Spacer(Modifier.height(14.dp))
                Text("قسم رمضان لسه مقفول", style = MqType.cardTitle, color = c.textPri)
                Spacer(Modifier.height(6.dp))
                Text(
                    "بيفتح يوم ${arNum(7)} يناير ${arNum(2027)} — باقي ${arNum(days)} يوم.",
                    style = MqType.body, color = c.textSec
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "لما يفتح هتلاقي الإمساكية وعدّاد الإفطار والتراويح وورد القرآن والأدعية وتواشيح رمضان.",
                    style = MqType.helper, color = c.textTer
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        MqCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Text("في الوقت الحالي", style = MqType.label, color = c.gold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "تقدر تستخدم باقي التطبيق عادي: المواقيت والأذان، القرآن، الأذكار، والتقويم الهجري.",
                    style = MqType.helper, color = c.textSec
                )
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun HeroCard(day: Int, today: LocalDate) {
    val c = LocalMqColors.current
    val dark = c.isDark
    MqCard(
        Modifier.fillMaxWidth(),
        color = null
    ) {
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        if (dark) listOf(Color(0xFF0E2A22), Color(0xFF10231F))
                        else listOf(Color(0xFFEAF5EF), Color(0xFFF6F1E3))
                    )
                ).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                when {
                    Ramadan.isEid(today) -> "عيد فطر مبارك"
                    Ramadan.isOver(today) -> "رمضان ١٤٤٨ خلص"
                    day >= 1 -> "رمضان كريم"
                    else -> "باقي على رمضان"
                },
                style = MqType.label, color = c.gold
            )
            Spacer(Modifier.height(6.dp))
            if (Ramadan.isEid(today)) {
                Text("تقبّل الله صيامك وقيامك", style = MqType.cardTitle, color = c.textPri)
            } else if (Ramadan.isOver(today)) {
                Text(arNum(Ramadan.daysToNext(today)), style = MqType.hero.copy(fontSize = 46.sp, lineHeight = 52.sp), color = c.textPri)
                Text("يوم على رمضان ١٤٤٩", style = MqType.label, color = c.textSec)
                Spacer(Modifier.height(6.dp))
                Text(
                    "تقبّل الله منك. الأذكار والأدعية والإمساكية والأهلة فاضلين هنا طول السنة.",
                    style = MqType.helper, color = c.textSec
                )
            } else {
                val big = if (day >= 1) day else (1 - day)
                Text(arNum(big), style = MqType.hero.copy(fontSize = 46.sp, lineHeight = 52.sp), color = c.textPri)
                Text(
                    if (day >= 1) "يوم من رمضان" else "يوم",
                    style = MqType.label, color = c.textSec
                )
                if (day >= 1) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "باقي ${arNum(Ramadan.daysRemaining(today))} يوم على العيد",
                        style = MqType.helper, color = c.textSec
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            ProgressBar(
                if (day in 1..Ramadan.totalDays()) (day.toFloat() / Ramadan.totalDays()) else 0f,
                height = 8.dp, color = c.green
            )
        }
    }
}

@Composable
private fun TodayCard(now: LocalDateTime, today: LocalDate) {
    val c = LocalMqColors.current
    val set = remember(today) { Ramadan.times(today) }
    val imsak = Ramadan.imsakHour(today)
    val iftar = Ramadan.iftarHour(today)
    val taraweeh = Ramadan.taraweehHour(today)
    val secImsak = Ramadan.secondsUntil(now, imsak)
    val secIftar = Ramadan.secondsUntil(now, iftar)
    val secTaraweeh = Ramadan.secondsUntil(now, taraweeh)
    MqCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            Text("النهاردة", style = MqType.label, color = c.textTer)
            Spacer(Modifier.height(8.dp))
            RamadanRow("الإمساك", PrayerTimes.format12(imsak), if (secImsak > 0) countdown(secImsak) else "خلص", c)
            Spacer(Modifier.height(8.dp))
            RamadanRow("الإفطار", PrayerTimes.format12(iftar), if (secIftar > 0) countdown(secIftar) else "خلص", c)
            Spacer(Modifier.height(8.dp))
            RamadanRow("التراويح", PrayerTimes.format12(taraweeh), if (secTaraweeh > 0) countdown(secTaraweeh) else "خلص", c)
            if (!set.fajr.isNaN() && !set.maghrib.isNaN()) {
                Spacer(Modifier.height(10.dp))
                val length = (iftar - imsak) * 3600.0
                val passed = if (length > 0) ((secImsak * -1.0) / length).coerceIn(0.0, 1.0) else 0.0
                ProgressBar(passed.toFloat(), height = 8.dp, color = c.green)
                Spacer(Modifier.height(6.dp))
                Text("طول الصيام النهاردة ${arNum(((iftar - imsak) * 60).toInt() / 60)} ساعة و${arNum(((iftar - imsak) * 60).toInt() % 60)} دقيقة",
                    style = MqType.label, color = c.textTer)
            }
        }
    }
}

@Composable
private fun RamadanRow(label: String, time: String, left: String, c: com.mstudio.mawaqit.ui.MqColors) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MqType.body, color = c.textPri, modifier = Modifier.weight(1f))
        Text(time, style = MqType.cardTitle, color = c.textPri)
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.clip(RoundedCornerShape(9.dp)).background(c.surface2).padding(horizontal = 8.dp, vertical = 4.dp)
        ) { Text(left, style = MqType.label, color = c.gold) }
    }
}

@Composable
private fun WirdCard(today: LocalDate, refresh: Int, onChanged: () -> Unit) {
    val c = LocalMqColors.current
    val target = Ramadan.targetJuz(today)
    val finished = remember(refresh) { Store.khatmaFinished }
    val suggested = Ramadan.suggestedJuz(today, finished)
    MqCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MqIc(MqIcon.Book, 18.dp, c.gold)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("ورد القرآن — ختمة رمضان", style = MqType.cardTitle, color = c.textPri)
                    Text("انت خلّصت ${arNum(finished)} جزء من ٣٠", style = MqType.label, color = c.textTer)
                }
                Text("النهاردة: ${arNum(target)}", style = MqType.label, color = c.gold)
            }
            Spacer(Modifier.height(10.dp))
            ProgressBar((finished.toFloat() / 30f).coerceIn(0f, 1f), height = 8.dp, color = c.green)
            Spacer(Modifier.height(10.dp))
            Text(
                if (finished >= 30) "ختمت المصحف — تقبّل الله"
                else "الجزء اللي بعده: الجزء ${arNum(suggested)}",
                style = MqType.body, color = c.textPri
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton("جزء أقدم", onClick = {
                    if (Store.khatmaFinished > 0) Store.updateKhatmaFinished(Store.khatmaFinished - 1)
                    onChanged()
                }, modifier = Modifier.weight(1f))
                PrimaryButton("خلصت الجزء ${arNum(suggested)}", onClick = {
                    if (Store.khatmaFinished < 30) Store.updateKhatmaFinished(Store.khatmaFinished + 1)
                    onChanged()
                }, modifier = Modifier.weight(1f), icon = MqIcon.Check)
            }
        }
    }
}

@Composable
private fun SadaqahCard(today: LocalDate, refresh: Int, onChanged: () -> Unit) {
    val c = LocalMqColors.current
    val day = today.toString()
    val done = remember(refresh) { Store.sadaqahDay == day }
    MqCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MqIc(MqIcon.Sparkle, 18.dp, c.gold)
                Spacer(Modifier.width(10.dp))
                Text("صدقة النهاردة", style = MqType.cardTitle, color = c.textPri, modifier = Modifier.weight(1f))
                if (done) Text("تم", style = MqType.label, color = c.green)
            }
            Spacer(Modifier.height(6.dp))
            Text(Ramadan.sadaqahIdea(today), style = MqType.body, color = c.textSec)
            Spacer(Modifier.height(10.dp))
            SecondaryButton(
                if (done) "شيل علامة «تم»" else "تم — عملتها",
                onClick = {
                    Store.updateSadaqahDay(if (done) "" else day)
                    onChanged()
                },
                modifier = Modifier.fillMaxWidth(),
                icon = if (done) MqIcon.Refresh else MqIcon.Check
            )
        }
    }
}

@Composable
private fun KidsFastingCard(now: LocalDateTime, today: LocalDate, refresh: Int, onChanged: () -> Unit) {
    val c = LocalMqColors.current
    val day = today.toString()
    val running = remember(refresh) { Store.kidsDay == day && Store.kidsStart > 0 }
    val imsak = Ramadan.imsakHour(today)
    val iftar = Ramadan.iftarHour(today)
    val halfMinutes = ((iftar - imsak) * 60 / 2).coerceAtLeast(1.0)
    val startMillis = remember(refresh) { Store.kidsStart }
    val elapsed = if (running) ((System.currentTimeMillis() - startMillis) / 60000.0) else 0.0
    val left = (halfMinutes - elapsed).coerceAtLeast(0.0)
    MqCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MqIc(MqIcon.Clock, 18.dp, c.gold)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("مؤقت صيام الأطفال", style = MqType.cardTitle, color = c.textPri)
                    Text("نص اليوم — ${arNum(halfMinutes.toInt())} دقيقة", style = MqType.label, color = c.textTer)
                }
            }
            Spacer(Modifier.height(10.dp))
            if (running) {
                ProgressBar((elapsed / halfMinutes).toFloat().coerceIn(0f, 1f), height = 8.dp, color = c.green)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (left <= 0.0) "خلص النص — كمل لو حب"
                    else "باقي ${arNum(left.toInt())} دقيقة",
                    style = MqType.body, color = c.textPri
                )
                Spacer(Modifier.height(8.dp))
                SecondaryButton("وقّف المؤقت", onClick = {
                    Store.setKidsStart(0L, "")
                    onChanged()
                }, modifier = Modifier.fillMaxWidth())
            } else {
                Text("دوس ابدأ لما الطفل يبدأ صيامه، والمؤقت هيحسب نص اليوم.", style = MqType.label, color = c.textTer)
                Spacer(Modifier.height(8.dp))
                PrimaryButton("ابدأ المؤقت", onClick = {
                    Store.setKidsStart(System.currentTimeMillis(), day)
                    onChanged()
                }, modifier = Modifier.fillMaxWidth(), icon = MqIcon.Play)
            }
        }
    }
}

@Composable
private fun QadrCard(today: LocalDate) {
    val c = LocalMqColors.current
    MqCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MqIc(MqIcon.Moon, 18.dp, c.gold)
                Spacer(Modifier.width(10.dp))
                Text(
                    if (Ramadan.isOddNight(today)) "الليلة ليلة وترية" else "العشر الأواخر",
                    style = MqType.cardTitle, color = c.textPri, modifier = Modifier.weight(1f)
                )
                if (Ramadan.isOddNight(today)) Text("اطلب ليلة القدر", style = MqType.label, color = c.gold)
            }
            Spacer(Modifier.height(6.dp))
            Text("الليالي الوترية من العشر الأواخر هي أرجى ليالي القدر: ٢١، ٢٣، ٢٥، ٢٧، ٢٩.",
                style = MqType.label, color = c.textTer)
            Spacer(Modifier.height(8.dp))
            Text("«اللهم إنك عفو تحب العفو فاعف عني»", style = MqType.verse.copy(fontSize = 20.sp, lineHeight = 36.sp), color = c.textPri, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ItikafCard() {
    val c = LocalMqColors.current
    MqCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MqIc(MqIcon.Bell, 18.dp, c.gold)
                Spacer(Modifier.width(10.dp))
                Text("الاعتكاف", style = MqType.cardTitle, color = c.textPri, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Text("العشر الأواخر وقت الاعتكاف — لو مش قادر على الاعتكاف الكامل، خصص ساعات في المسجد بعد العشاء.",
                style = MqType.body, color = c.textSec)
        }
    }
}

@Composable
private fun DuaCard(title: String, text: String, meaning: String, source: String) {
    val c = LocalMqColors.current
    MqCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            Text(title, style = MqType.label, color = c.gold)
            Spacer(Modifier.height(6.dp))
            Text(text, style = MqType.verse.copy(fontSize = 19.sp, lineHeight = 38.sp), color = c.textPri, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            if (meaning.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(meaning, style = MqType.helper, color = c.textSec)
            }
            if (source.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(source, style = MqType.label, color = c.textTer)
            }
        }
    }
}
