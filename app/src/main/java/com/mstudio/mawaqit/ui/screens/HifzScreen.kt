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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mstudio.mawaqit.data.HifzRange
import com.mstudio.mawaqit.data.QuranRepo
import com.mstudio.mawaqit.data.Store
import com.mstudio.mawaqit.data.Surah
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
import kotlinx.coroutines.withContext

private fun ar(n: Int): String {
    val d = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return n.toString().map { d[it - '0'] }.joinToString("")
}

/** Days until a review, said the way a person says it. */
private fun whenDue(day: String): String {
    val today = java.time.LocalDate.now()
    val d = runCatching { java.time.LocalDate.parse(day) }.getOrNull() ?: return ""
    val days = java.time.temporal.ChronoUnit.DAYS.between(today, d)
    return when {
        days <= 0L -> "مستحق النهارده"
        days == 1L -> "بكرة"
        days == 2L -> "بعد بكرة"
        else -> "بعد ${ar(days.toInt())} يوم"
    }
}

/**
 * وضع الحفظ: he picks a surah and a range of ayahs, reads it, then hides it word by word and says it
 * from memory. Every range he finishes comes back for review on 1, 3, 7, 14, then 30 days.
 */
@Composable
fun HifzScreen(onBack: () -> Unit) {
    val c = LocalMqColors.current
    val context = LocalContext.current
    val today = remember { java.time.LocalDate.now().toString() }

    var surahs by remember { mutableStateOf<List<Surah>>(emptyList()) }
    var ranges by remember { mutableStateOf<List<HifzRange>>(emptyList()) }
    var pickedSurah by remember { mutableStateOf<Surah?>(null) }
    var fromAyah by remember { mutableStateOf(1) }
    var toAyah by remember { mutableStateOf(7) }
    var mode by remember { mutableStateOf(0) }
    var reveal by remember { mutableStateOf(0) }
    var practice by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val list = withContext(Dispatchers.IO) { QuranRepo.all(context) }
        surahs = list
        ranges = withContext(Dispatchers.IO) { Store.db.hifzAll() }
        pickedSurah = list.firstOrNull { it.number == 1 }
    }

    fun refresh() { ranges = Store.db.hifzAll() }

    Column(Modifier.fillMaxSize().padding(horizontal = MqDims.margin)) {
        TopBar(title = "وضع الحفظ", onBack = onBack)
        val s = pickedSurah
        if (s == null) {
            Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                Text("بيحمّل المصحف…", style = MqType.helper, color = c.textSec)
            }
            return@Column
        }

        if (practice) {
            // The ayahs of the chosen range, with the words he has not said yet still hidden.
            val ayahs = (fromAyah..toAyah).mapNotNull { n -> s.ayahs.getOrNull(n - 1)?.let { n to it } }
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                item {
                    Text(
                        "${s.name} · ${ar(fromAyah)}–${ar(toAyah)}",
                        style = MqType.cardTitle, color = c.gold,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), textAlign = TextAlign.Center
                    )
                }
                items(ayahs.size) { i ->
                    val (n, text) = ayahs[i]
                    val words = remember(text) { text.split(" ") }
                    val shown = if (mode == 0) words.size else (reveal - i * words.size).coerceIn(0, words.size)
                    MqCard(Modifier.fillMaxWidth().padding(bottom = 8.dp), onClick = {
                        if (mode == 1) reveal = (reveal + 1).coerceAtMost(ayahs.sumOf { it.second.split(" ").size })
                    }) {
                        Column(Modifier.fillMaxWidth()) {
                            Text(
                                buildString {
                                    words.forEachIndexed { wi, w ->
                                        if (wi < shown) append(w) else append("•••")
                                        append(' ')
                                    }
                                    append("﴿")
                                    append(ar(n))
                                    append("﴾")
                                },
                                style = MqType.verse.copy(fontSize = 24.sp, lineHeight = 46.sp),
                                color = c.textPri, textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (mode == 1) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "دوس على الصفحة تكشف الكلمة اللي بعدها",
                                    style = MqType.label, color = c.textTer,
                                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(6.dp))
                    PrimaryButton("خلصت الحفظ — ذاكره بعد يوم", {
                        Store.db.addHifz(s.number, fromAyah, toAyah, today)
                        refresh(); practice = false
                    }, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    SecondaryButton("رجوع من غير ما أسجّل", {
                        practice = false
                    }, Modifier.fillMaxWidth())
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                item {
                    // The plan: which surah, which ayahs, and how much of it is hidden.
                    MqCard(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                        Column(Modifier.fillMaxWidth()) {
                            Text("السورة", style = MqType.label, color = c.textTer)
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(1, 2, 18, 36, 67).forEach { n ->
                                    val target = surahs.firstOrNull { it.number == n } ?: return@forEach
                                    val on = target.number == s.number
                                    Box(
                                        Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(12.dp))
                                            .background(if (on) c.gold.copy(alpha = 0.18f) else c.surface)
                                            .border(1.dp, if (on) c.gold.copy(alpha = 0.6f) else c.border, RoundedCornerShape(12.dp))
                                            .clickable { pickedSurah = target; fromAyah = 1; toAyah = minOf(7, target.ayahs.size) },
                                        contentAlignment = Alignment.Center
                                    ) { Text(target.name, style = MqType.label, color = if (on) c.gold else c.textSec, maxLines = 1) }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text("من آية", style = MqType.label, color = c.textTer)
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StepBox { fromAyah = (fromAyah - 1).coerceAtLeast(1) }
                                Text(
                                    ar(fromAyah), style = MqType.cardTitle, color = c.textPri,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                                StepBox(plus = true) { fromAyah = (fromAyah + 1).coerceAtMost(toAyah) }
                                Spacer(Modifier.width(20.dp))
                                Text("لآية", style = MqType.label, color = c.textTer)
                                Spacer(Modifier.width(10.dp))
                                StepBox { toAyah = (toAyah - 1).coerceAtLeast(fromAyah) }
                                Text(
                                    ar(toAyah), style = MqType.cardTitle, color = c.textPri,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                                StepBox(plus = true) { toAyah = (toAyah + 1).coerceAtMost(s.ayahs.size) }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text("طريقة الحفظ", style = MqType.label, color = c.textTer)
                            Spacer(Modifier.height(6.dp))
                            Segmented(listOf("قراءة", "إخفاء كلمة كلمة", "اختبار كامل"), mode, onSelect = { mode = it })
                        }
                    }
                    PrimaryButton("ابدأ", {
                        reveal = if (mode == 2) 0 else 0
                        practice = true
                    }, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(14.dp))
                    Text("المحفوظ والمراجعة", style = MqType.section, color = c.textPri)
                    Spacer(Modifier.height(8.dp))
                    if (ranges.isEmpty()) {
                        Text(
                            "لسه مفيش حاجة محفوظة. اختار سورة ونطاق آيات وابدأ، وأنا هفكّرك تراجعها في ميعادها.",
                            style = MqType.helper, color = c.textSec
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }
                items(ranges.size) { i ->
                    val r = ranges[i]
                    val name = surahs.firstOrNull { it.number == r.surah }?.name ?: "سورة ${ar(r.surah)}"
                    MqCard(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        Column(Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(name, style = MqType.cardTitle, color = c.textPri)
                                    Text(
                                        "الآيات ${ar(r.from)}–${ar(r.to)} · ${whenDue(r.nextReview)}",
                                        style = MqType.label, color = c.textTer
                                    )
                                }
                                Text(
                                    "راجع", style = MqType.label, color = c.gold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(c.gold.copy(alpha = 0.12f))
                                        .clickable {
                                            Store.db.reviewHifz(r.surah, r.from, today)
                                            refresh()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(c.surface), contentAlignment = Alignment.Center) {
                                    MqIc(MqIcon.Trash, 15.dp, c.textTer, modifier = Modifier.clickable {
                                        Store.db.removeHifz(r.surah, r.from)
                                        refresh()
                                    })
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            ProgressBar((r.step / 5f).coerceIn(0f, 1f), Modifier.fillMaxWidth())
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (r.step >= 5) "ثابت — آخر مرحلة" else "المرحلة ${ar(r.step)} من ${ar(5)}",
                                style = MqType.label, color = c.textTer
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun StepBox(plus: Boolean = false, onClick: () -> Unit) {
    val c = LocalMqColors.current
    Box(
        Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(12.dp)).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { MqIc(if (plus) MqIcon.Plus else MqIcon.Minus, 15.dp, c.textSec) }
}
