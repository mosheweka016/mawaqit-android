package com.mstudio.mawaqit.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mstudio.mawaqit.data.Hijri
import com.mstudio.mawaqit.data.MoonSighting
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqCard
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.PrimaryButton
import com.mstudio.mawaqit.ui.SecondaryButton
import com.mstudio.mawaqit.ui.TopBar
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Moon sighting (الأهلة): the ICOP visibility maps for the Hijri month the app's own
 * calendar shows, with the central conjunction and the announced month start.
 * The month is never mixed up: each month has its own page and its own cached copy.
 */
@Composable
fun MoonSightingScreen(onBack: () -> Unit, startYear: Int = 0, startMonth: Int = 0) {
    val c = LocalMqColors.current
    val ctx = LocalContext.current
    val today = remember { Hijri.parts(LocalDate.now()) }
    var month by remember { mutableStateOf(if (startMonth in 1..12) startMonth else today.second) }
    var year by remember { mutableStateOf(if (startYear > 0) startYear else today.third) }
    var data by remember { mutableStateOf<MoonSighting.Map?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun open(force: Boolean) {
        if (busy) return
        busy = true
        scope.launch {
            data = MoonSighting.load(ctx, year, month, force)
            busy = false
        }
    }

    LaunchedEffect(year, month) { open(false) }

    fun shift(delta: Int) {
        var m = month + delta
        var y = year
        if (m < 1) { m = 12; y -= 1 }
        if (m > 12) { m = 1; y += 1 }
        month = m
        year = y
    }

    fun openSource() {
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(MoonSighting.pageUrl(year, month))))
        } catch (t: Throwable) {
            // No browser: the URL is written on the card anyway.
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopBar(title = "الأهلة", onBack = onBack)
        Column(Modifier.fillMaxWidth().padding(horizontal = MqDims.margin)) {
            Text(
                "خرائط رؤية الهلال من المشروع الإسلامي لرصد الأهلة، للشهر اللي في تقويم التطبيق.",
                style = MqType.helper, color = c.textSec
            )
            Spacer(Modifier.height(12.dp))

            // month switcher
            MqCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    MonthArrow { shift(-1) }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(Hijri.monthName(month) + " " + year.toString(), style = MqType.cardTitle, color = c.textPri)
                        Text("الشهر الهجري", style = MqType.label, color = c.textTer)
                    }
                    MonthArrow { shift(1) }
                }
            }
            Spacer(Modifier.height(12.dp))

            val m = data
            if (m == null || (m.shots.isEmpty() && busy)) {
                MqCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("بنجيب خريطة الشهر…", style = MqType.body, color = c.textSec)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            if (m != null && m.shots.isNotEmpty()) {
                m.shots.forEachIndexed { i, shot ->
                    MqCard(Modifier.fillMaxWidth(), pad = 10.dp) {
                        Column(Modifier.fillMaxWidth()) {
                            if (shot.caption.isNotBlank()) {
                                Text(shot.caption, style = MqType.label, color = c.gold)
                                Spacer(Modifier.height(6.dp))
                            }
                            shot.bitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "خريطة رؤية الهلال",
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)),
                                    contentScale = ContentScale.FillWidth
                                )
                            }
                        }
                    }
                    if (i == 0) Spacer(Modifier.height(12.dp))
                }
                Spacer(Modifier.height(12.dp))
            }

            if (m != null && m.shots.isEmpty()) {
                MqCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth()) {
                        Text(
                            m.error ?: "خريطة الشهر ده مش متاحة دلوقتي",
                            style = MqType.body, color = c.textPri
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "تقدر تشوفها من صفحة المصدر على طول:",
                            style = MqType.label, color = c.textTer
                        )
                        Spacer(Modifier.height(10.dp))
                        SecondaryButton("افتح صفحة المصدر", onClick = { openSource() }, modifier = Modifier.fillMaxWidth(), icon = MqIcon.Share)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            if (m != null && (m.conjunction != null || m.monthStart != null)) {
                MqCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth()) {
                        if (m.conjunction != null) {
                            Text("الاقتران المركزي", style = MqType.label, color = c.gold)
                            Spacer(Modifier.height(4.dp))
                            Text(m.conjunction, style = MqType.body, color = c.textPri)
                        }
                        if (m.conjunction != null && m.monthStart != null) Spacer(Modifier.height(12.dp))
                        if (m.monthStart != null) {
                            Text("بداية الشهر", style = MqType.label, color = c.gold)
                            Spacer(Modifier.height(4.dp))
                            Text(m.monthStart, style = MqType.body, color = c.textPri)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // legend
            MqCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth()) {
                    Text("إزاي تقرا الخريطة", style = MqType.cardTitle, color = c.textPri)
                    Spacer(Modifier.height(8.dp))
                    LegendRow(Color(0xFFD64545), "رؤية الهلال مستحيلة")
                    LegendRow(Color(0xFF2D6CDF), "ممكنة بالتلسكوب فقط")
                    LegendRow(Color(0xFFD96BA0), "بالتلسكوب، وربما بالعين المجردة في صفاء تام")
                    LegendRow(c.green, "ممكنة بالعين المجردة")
                    LegendRow(c.textTer, "غير ممكنة بالعين أو التلسكوب (منطقة غير ملونة)")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "الخرائط على معيار عودة، وبتوضح الرؤية بين خطي عرض 60 شمال و60 جنوب. الرؤية بتختلف من مكان لمكان، وبداية الشهر في بلدك ممكن تختلف عن اللي في الخريطة.",
                        style = MqType.helper, color = c.textSec
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            MqCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth()) {
                    Text("المصدر: " + MoonSighting.SOURCE, style = MqType.label, color = c.textTer)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        MoonSighting.pageUrl(year, month),
                        style = MqType.helper, color = c.gold,
                        modifier = Modifier.clickable { openSource() }
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        when {
                            m == null || m.savedAt == 0L -> "لسه محصلش تحميل"
                            m.fromCache -> "آخر نسخة محفوظة على الجهاز: " + stamp(m.savedAt)
                            else -> "اتحدّثت: " + stamp(m.savedAt)
                        },
                        style = MqType.label, color = c.textTer
                    )
                    Spacer(Modifier.height(10.dp))
                    PrimaryButton(
                        if (busy) "بيحدّث…" else "تحديث الخريطة",
                        onClick = { open(true) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                        icon = MqIcon.Refresh
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MonthArrow(onClick: () -> Unit) {
    val c = LocalMqColors.current
    Box(
        Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(c.surface2)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { MqIc(MqIcon.Chevron, 18.dp, c.textSec) }
}

@Composable
private fun LegendRow(color: Color, text: String) {
    val c = LocalMqColors.current
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(14.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(10.dp))
        Text(text, style = MqType.helper, color = c.textSec)
    }
}

private fun stamp(at: Long): String = try {
    val z = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault())
    val date = DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.forLanguageTag("ar-EG-u-nu-latn")).format(z)
    val h = when {
        z.hour == 0 -> 12
        z.hour > 12 -> z.hour - 12
        else -> z.hour
    }
    val suffix = if (z.hour < 12) "ص" else "م"
    "$date - $h:${String.format(java.util.Locale.US, "%02d", z.minute)} $suffix"
} catch (t: Throwable) {
    ""
}
