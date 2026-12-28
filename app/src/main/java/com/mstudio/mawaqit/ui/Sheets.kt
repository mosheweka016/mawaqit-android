package com.mstudio.mawaqit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SheetScrim(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val c = LocalMqColors.current
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f))
            .clickable(interactionSource = MutableInteractionSource(), indication = null) { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(Modifier.clickable(interactionSource = MutableInteractionSource(), indication = null) { }) { content() }
    }
}

@Composable
fun ConfirmSheet(
    title: String,
    body: String,
    confirmLabel: String,
    cancelLabel: String = "رجوع",
    danger: Boolean = false,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val c = LocalMqColors.current
    SheetScrim(onDismiss = onCancel) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(c.surface).border(1.dp, c.border, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.size(40.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(c.borderStrong))
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (danger) c.red.copy(alpha = 0.16f) else c.gold.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) { MqIc(if (danger) MqIcon.Trash else MqIcon.Alert, 20.dp, if (danger) c.red else c.gold) }
                Spacer(Modifier.width(12.dp))
                Text(title, style = MqType.cardTitle.copy(fontSize = 18.sp), color = c.textPri, modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
            }
            Spacer(Modifier.height(10.dp))
            Text(body, style = MqType.body, color = c.textSec)
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(16.dp))
                        .background(if (danger) c.red else c.gold).clickable { onConfirm() },
                    contentAlignment = Alignment.Center
                ) { Text(confirmLabel, style = MqType.button, color = if (danger) Color.White else Color(0xFF1A1409)) }
                Box(
                    Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(16.dp))
                        .border(1.dp, c.borderStrong, RoundedCornerShape(16.dp)).clickable { onCancel() },
                    contentAlignment = Alignment.Center
                ) { Text(cancelLabel, style = MqType.button, color = c.textPri) }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
fun ChoiceSheet(title: String, options: List<String>, selected: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val c = LocalMqColors.current
    SheetScrim(onDismiss = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(c.surface).border(1.dp, c.border, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.size(40.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(c.borderStrong))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MqType.cardTitle.copy(fontSize = 18.sp), color = c.textPri)
            Spacer(Modifier.height(10.dp))
            Column(Modifier.height(340.dp).verticalScroll(rememberScrollState())) {
                options.forEachIndexed { i, label ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .clickable { onPick(i) }.padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MqType.body, color = if (i == selected) c.gold else c.textPri, modifier = Modifier.weight(1f))
                        if (i == selected) MqIc(MqIcon.Check, 18.dp, c.gold)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
