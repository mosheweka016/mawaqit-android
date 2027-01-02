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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mstudio.mawaqit.data.MushafPages
import com.mstudio.mawaqit.data.Store
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqCard
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.PrimaryButton
import com.mstudio.mawaqit.ui.ProgressBar
import com.mstudio.mawaqit.ui.TopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.ceil

private fun ar(n: Int): String {
    val d = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return n.toString().map { d[it - '0'] }.joinToString("")
}

private fun dateLabel(d: LocalDate): String {
    val months = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    return "${ar(d.dayOfMonth)} ${months[d.monthValue - 1]}"
}

/**
 * الورد اليومي وخطة الختمة: he says how many days he wants to finish the mushaf in, and the screen
 * turns that into pages a day, tracks what he actually read, and says when he will finish at this pace.
 */
@Composable
fun WirdScreen(onBack: () -> Unit, onOpenMushaf: (Int) -> Unit = {}) {
    val c = LocalMqColors.current
    val today = remember { LocalDate.now() }
    val todayKey = today.toString()

    var plan by remember { mutableStateOf(Store.wirdDays) }
    var start by remember { mutableStateOf(Store.wirdStart) }
    var readSince by remember { mutableStateOf(0) }
    var readToday by remember { mutableStateOf(0) }
    var days by remember { mutableStateOf<List<Pair<String, Int>>>(emptyList()) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            readToday = Store.db.pagesOn(todayKey)
            if (start.isNotBlank()) {
                readSince = Store.db.pagesSince(start)
                days = Store.db.khatmaDays(plan, start)
            }
        }
    }

    val total = MushafPages.TOTAL
    val perDay = if (plan > 0) ceil(total.toDouble() / plan).toInt() else 0
    val fraction = if (plan > 0) (readSince.toFloat() / total).coerceIn(0f, 1f) else 0f
    val startDate = runCatching { LocalDate.parse(start) }.getOrNull()
    val finishDate = startDate?.plusDays(plan.toLong().coerceAtLeast(1) - 1)
    val todayTargetLeft = (perDay - readToday).coerceAtLeast(0)

    Column(Modifier.fillMaxSize().padding(horizontal = MqDims.margin)) {
        TopBar(title = "الورد اليومي", onBack = onBack)
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            item {
                if (plan <= 0) {
                    MqCard(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                        Column(Modifier.fillMaxWidth()) {
                            Text("اختار خطة الختمة", style = MqType.cardTitle, color = c.textPri)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "المصحف ${ar(total)} صفحة. اختار في كام يوم تحب تختم، وأنا هحسبلك وردك اليومي.",
                                style = MqType.helper, color = c.textSec
                            )
                        }
                    }
                    listOf(30, 60, 90, 180).forEach { d ->
                        MqCard(Modifier.fillMaxWidth().padding(bottom = 8.dp), onClick = {
                            Store.updateWirdPlan(d)
                            plan = d
                            start = Store.wirdStart
                            readSince = Store.db.pagesSince(start)
                            readToday = Store.db.pagesOn(todayKey)
                        }) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("ختمة في ${ar(d)} يوم", style = MqType.cardTitle, color = c.textPri)
                                    Text(
                                        "${ar(ceil(total.toDouble() / d).toInt())} صفحة في اليوم",
                                        style = MqType.label, color = c.textTer
                                    )
                                }
                                MqIc(MqIcon.Chevron, 16.dp, c.textTer)
                            }
                        }
                    }
                } else {
                    MqCard(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                        Column(Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("وردك النهارده", style = MqType.label, color = c.textTer)
                                    Text(
                                        if (todayTargetLeft == 0) "خلصت ورد النهارده ✓"
                                        else "${ar(todayTargetLeft)} صفحة فاضلة",
                                        style = MqType.cardTitle, color = if (todayTargetLeft == 0) c.gold else c.textPri
                                    )
                                }
                                Box(
                                    Modifier.size(64.dp).clip(RoundedCornerShape(20.dp))
                                        .background(c.gold.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${ar(readToday)}/${ar(perDay)}",
                                        style = MqType.label, color = c.gold
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            ProgressBar(
                                if (perDay > 0) (readToday.toFloat() / perDay).coerceIn(0f, 1f) else 0f,
                                Modifier.fillMaxWidth(), height = 8.dp
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Labeled("الخطة", "ختمة في ${ar(plan)} يوم")
                                Labeled("اليومي", "${ar(perDay)} صفحة")
                                Labeled("الختمة", finishDate?.let { dateLabel(it) } ?: "—")
                            }
                        }
                    }
                    MqCard(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                        Column(Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("تقدّم الختمة", style = MqType.cardTitle, color = c.textPri, modifier = Modifier.weight(1f))
                                Text(
                                    "${ar((fraction * 100).toInt())}%",
                                    style = MqType.cardTitle, color = c.gold
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            ProgressBar(fraction, Modifier.fillMaxWidth(), height = 10.dp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "قريت ${ar(readSince)} من ${ar(total)} صفحة من ${startDate?.let { dateLabel(it) } ?: "بداية الخطة"}",
                                style = MqType.label, color = c.textSec
                            )
                        }
                    }
                    PrimaryButton("افتح المصحف واقرا ورد النهارده", {
                        val page = if (readSince > 0) (readSince + 1).coerceAtMost(total) else 1
                        onOpenMushaf(page)
                    }, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "تغيير الخطة يبدأ من النهارده من جديد.",
                        style = MqType.label, color = c.textTer,
                        modifier = Modifier.fillMaxWidth().clickable {
                            Store.updateWirdPlan(0)
                            plan = 0
                            start = ""
                        },
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Text("آخر أيام القراءة", style = MqType.section, color = c.textPri)
                    Spacer(Modifier.height(8.dp))
                    if (days.isEmpty()) {
                        Text("لسه مفيش صفحات متسجلة في الخطة دي.", style = MqType.helper, color = c.textSec)
                    }
                }
            }
            items(days.size) { i ->
                val (day, pages) = days[days.size - 1 - i]
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(14.dp))
                        .background(c.surface).padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        runCatching { dateLabel(LocalDate.parse(day)) }.getOrDefault(day),
                        style = MqType.body, color = c.textPri, modifier = Modifier.weight(1f)
                    )
                    Text("${ar(pages)} صفحة", style = MqType.label, color = if (pages >= perDay) c.gold else c.textSec)
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun Labeled(label: String, value: String) {
    val c = LocalMqColors.current
    Column {
        Text(label, style = MqType.label, color = c.textTer)
        Text(value, style = MqType.body.copy(fontSize = 13.sp), color = c.textPri)
    }
}
