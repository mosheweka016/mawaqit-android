package com.mstudio.mawaqit.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.mstudio.mawaqit.data.QuranPlayer
import com.mstudio.mawaqit.data.Tawasheeh
import com.mstudio.mawaqit.data.Tawsheeh
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqCard
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.SectionLabel
import com.mstudio.mawaqit.ui.TopBar

/**
 * Tawasheeh and ibtihalat, grouped by munshid. Each row plays through the app's one audio engine,
 * so focus, the notification and the stop button behave exactly like the Qur'an player.
 */
@Composable
fun TawasheehScreen(onBack: () -> Unit) {
    val c = LocalMqColors.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopBar(title = "تواشيح وابتهالات", onBack = onBack)
        Column(Modifier.fillMaxWidth().padding(horizontal = MqDims.margin)) {
            Text(Tawasheeh.NOTE, style = MqType.helper, color = c.textSec)
            Spacer(Modifier.height(6.dp))
            Text(
                "عدد المقاطع: ${Tawasheeh.all.size}",
                style = MqType.label, color = c.textTer
            )

            val error = QuranPlayer.error
            if (!error.isNullOrBlank() && QuranPlayer.mode == "tawsheeh") {
                Spacer(Modifier.height(10.dp))
                MqCard(Modifier.fillMaxWidth()) {
                    Text(error, style = MqType.helper, color = c.red)
                }
            }

            Tawasheeh.byMunshid.forEach { (munshid, items) ->
                Spacer(Modifier.height(14.dp))
                SectionLabel(munshid)
                Spacer(Modifier.height(6.dp))
                Text(items.first().years, style = MqType.label, color = c.textTer)
                Spacer(Modifier.height(6.dp))
                MqCard(Modifier.fillMaxWidth(), pad = 6.dp) {
                    Column(Modifier.fillMaxWidth()) {
                        items.forEach { item -> TawsheehRow(item) }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun TawsheehRow(item: Tawsheeh) {
    val c = LocalMqColors.current
    val active = QuranPlayer.mode == "tawsheeh" && QuranPlayer.externalTitle == item.title
    val playing = active && QuranPlayer.playing
    Row(
        Modifier.fillMaxWidth().clickable {
            if (active) QuranPlayer.resumeOrPlay()
            else QuranPlayer.playUrl(item.url, item.title, item.munshid)
        }.padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(38.dp).clip(CircleShape)
                .background(if (active) c.gold.copy(alpha = 0.22f) else c.surface2),
            contentAlignment = Alignment.Center
        ) {
            MqIc(if (playing) MqIcon.Pause else MqIcon.Play, 16.dp, if (active) c.gold else c.textSec)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MqType.body, color = c.textPri)
            Text(
                "${item.munshid} · ${item.source}",
                style = MqType.label, color = c.textTer
            )
        }
        if (playing) {
            Text("بيشتغل", style = MqType.label, color = c.gold)
        }
    }
}
