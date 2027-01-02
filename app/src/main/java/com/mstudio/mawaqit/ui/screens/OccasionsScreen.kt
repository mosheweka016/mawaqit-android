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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mstudio.mawaqit.data.Hijri
import com.mstudio.mawaqit.data.Occasion
import com.mstudio.mawaqit.data.Occasions
import com.mstudio.mawaqit.data.Store
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqCard
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqSwitch
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.TopBar
import java.time.LocalDate

private fun daysLabel(days: Long): String = when {
    days < 0 -> ""
    days == 0L -> "النهارده"
    days == 1L -> "بكرة"
    days == 2L -> "بعد بكرة"
    else -> "فاضل $days يوم"
}

/**
 * المناسبات الهجرية: the coming occasions with the Gregorian day each falls on, and a reminder a
 * few days before them.
 */
@Composable
fun OccasionsScreen(onBack: () -> Unit) {
    val c = LocalMqColors.current
    val context = LocalContext.current
    val today = remember { LocalDate.now(Store.cityZone()) }
    val list = remember { Occasions.upcoming(today, 400) }
    var reminders by remember { mutableStateOf(Store.occasionReminders) }
    var daysBefore by remember { mutableStateOf(Store.occasionDaysBefore) }

    Column(Modifier.fillMaxSize().padding(horizontal = MqDims.margin)) {
        TopBar(title = "المناسبات الهجرية", onBack = onBack)
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            item {
                MqCard(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Column(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("تنبيه قبل المناسبة", style = MqType.body, color = c.textPri)
                                Text(
                                    if (reminders) "هيوصلك تنبيه $daysBefore يوم قبلها" else "مقفول",
                                    style = MqType.label, color = c.textTer
                                )
                            }
                            MqSwitch(reminders) { on ->
                                reminders = on
                                Store.updateOccasionReminders(on)
                                runCatching { com.mstudio.mawaqit.notify.OccasionReminders.schedule(context) }
                            }
                        }
                        if (reminders) {
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(1, 3, 7).forEach { d ->
                                    val on = d == daysBefore
                                    Box(
                                        Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(12.dp))
                                            .background(if (on) c.gold.copy(alpha = 0.18f) else c.surface)
                                            .border(1.dp, if (on) c.gold.copy(alpha = 0.6f) else c.border, RoundedCornerShape(12.dp))
                                            .clickable {
                                                daysBefore = d
                                                Store.updateOccasionDaysBefore(d)
                                                runCatching { com.mstudio.mawaqit.notify.OccasionReminders.schedule(context) }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("$d يوم", style = MqType.label, color = if (on) c.gold else c.textSec)
                                    }
                                }
                            }
                        }
                    }
                }
                Text("المناسبات الجاية", style = MqType.section, color = c.textPri)
                Spacer(Modifier.height(8.dp))
            }
            items(list.size) { i ->
                val o: Occasion = list[i]
                val days = o.daysLeft(today)
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(16.dp))
                        .background(c.surface).padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(c.gold.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) { MqIc(MqIcon.Moon, 17.dp, c.gold) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(o.title, style = MqType.body, color = c.textPri)
                        Text(
                            "${o.hijriLabel()} · ${Hijri.gregorian(o.date)}",
                            style = MqType.label, color = c.textTer
                        )
                    }
                    Text(daysLabel(days), style = MqType.label.copy(fontSize = 11.sp), color = if (days <= 7) c.gold else c.textSec)
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
