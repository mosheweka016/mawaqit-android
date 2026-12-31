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
import androidx.compose.foundation.layout.aspectRatio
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
import com.mstudio.mawaqit.data.Hijri
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqCard
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.TopBar
import java.time.LocalDate

private val weekLabels = listOf("ح", "ن", "ث", "ر", "خ", "ج", "س")

@Composable
fun HijriCalendarScreen(onBack: () -> Unit, onOpenMoon: (Int, Int) -> Unit = { _, _ -> }) {
    val c = LocalMqColors.current
    val today = remember { LocalDate.now() }
    val todayParts = remember { Hijri.parts(today) }
    var year by remember { mutableStateOf(todayParts.third) }
    var month by remember { mutableStateOf(todayParts.second) }

    fun shift(delta: Int) {
        var m = month + delta
        var y = year
        if (m < 1) { m = 12; y -= 1 }
        if (m > 12) { m = 1; y += 1 }
        month = m
        year = y
    }

    val length = remember(year, month) { Hijri.monthLength(year, month) }
    val firstDate = remember(year, month) { Hijri.firstOfMonth(year, month) }
    // Monday = 0 in our labels, LocalDate.dayOfWeek: Monday = 1
    val leading = remember(firstDate) { firstDate.dayOfWeek.value - 1 }
    val events = remember(year, month) { Hijri.eventsInMonth(year, month) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = MqDims.margin)) {
        TopBar(title = "التقويم الهجري", onBack = onBack)

        MqCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(c.surface2).clickable { shift(1) }, contentAlignment = Alignment.Center) {
                        MqIc(MqIcon.Back, 16.dp, c.textSec)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${Hijri.monthName(month)} $year", style = MqType.cardTitle, color = c.textPri)
                        Text(Hijri.gregorian(firstDate) + " — " + Hijri.gregorian(firstDate.plusDays((length - 1).toLong())), style = MqType.label, color = c.textTer, textAlign = TextAlign.Center)
                    }
                    Box(Modifier.size(36.dp).clip(CircleShape).background(c.surface2).clickable { shift(-1) }, contentAlignment = Alignment.Center) {
                        MqIc(MqIcon.Chevron, 16.dp, c.textSec)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth()) {
                    weekLabels.forEach { label ->
                        Text(label, style = MqType.label, color = c.textTer, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(6.dp))
                var cell = 0
                val total = leading + length
                val rows = (total + 6) / 7
                for (r in 0 until rows) {
                    Row(Modifier.fillMaxWidth()) {
                        for (col in 0 until 7) {
                            val index = r * 7 + col
                            val dayNumber = index - leading + 1
                            Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                                if (dayNumber in 1..length) {
                                    val isToday = year == todayParts.third && month == todayParts.second && dayNumber == todayParts.first
                                    val hasEvent = Hijri.events(month, dayNumber).isNotEmpty()
                                    Box(
                                        Modifier.size(34.dp).clip(CircleShape)
                                            .background(if (isToday) c.gold else if (hasEvent) c.gold.copy(alpha = 0.14f) else androidx.compose.ui.graphics.Color.Transparent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            dayNumber.toString(),
                                            style = MqType.body.copy(fontSize = 13.sp),
                                            color = if (isToday) (if (c.isDark) androidx.compose.ui.graphics.Color(0xFF1A1409) else androidx.compose.ui.graphics.Color.White) else c.textPri
                                        )
                                    }
                                }
                            }
                            cell++
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("المناسبات في الشهر", style = MqType.label, color = c.textTer, modifier = Modifier.padding(bottom = 6.dp))
        MqCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                if (events.isEmpty()) {
                    Text("مفيش مناسبات معروفة في الشهر ده", style = MqType.helper, color = c.textSec)
                } else {
                    events.forEach { (day, name) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(30.dp).clip(CircleShape).background(c.gold.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                                Text(day.toString(), style = MqType.label, color = c.gold)
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(name, style = MqType.body, color = c.textPri)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        MqCard(Modifier.fillMaxWidth(), onClick = { onOpenMoon(year, month) }) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MqIc(MqIcon.Moon, 18.dp, c.gold)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("الأهلة — رؤية هلال الشهر", style = MqType.cardTitle, color = c.textPri)
                    Text("خريطة مركز الفلك الدولي للشهر اللي فوق", style = MqType.label, color = c.textTer)
                }
                MqIc(MqIcon.Chevron, 16.dp, c.textTer)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
