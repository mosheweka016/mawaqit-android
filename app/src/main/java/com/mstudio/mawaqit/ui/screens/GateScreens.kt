package com.mstudio.mawaqit.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mstudio.mawaqit.data.Support
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.PrimaryButton
import com.mstudio.mawaqit.ui.SecondaryButton

@Composable
fun MaintenanceScreen(message: String, busy: Boolean, onRetry: () -> Unit) {
    val c = LocalMqColors.current
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().background(c.bg).padding(horizontal = MqDims.margin),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size(84.dp).clip(RoundedCornerShape(26.dp)).background(c.surface2), contentAlignment = Alignment.Center) {
            MqIc(MqIcon.Cloud, 38.dp, c.gold)
        }
        Spacer(Modifier.height(20.dp))
        Text("صيانة سريعة", style = MqType.hero.copy(fontSize = 26.sp), color = c.textPri)
        Spacer(Modifier.height(10.dp))
        Text(message, style = MqType.body, color = c.textSec, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        PrimaryButton(if (busy) "بنجرّب…" else "حاول تاني", onClick = { if (!busy) onRetry() }, enabled = !busy, icon = MqIcon.Refresh)
        Spacer(Modifier.height(10.dp))
        SecondaryButton("الدعم الفني على واتساب", onClick = { context.startActivity(Support.whatsappIntent(context)) }, icon = MqIcon.User)
    }
}

@Composable
fun UpdateRequiredScreen(message: String, updateUrl: String) {
    val c = LocalMqColors.current
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().background(c.bg).padding(horizontal = MqDims.margin),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size(84.dp).clip(RoundedCornerShape(26.dp)).background(c.surface2), contentAlignment = Alignment.Center) {
            MqIc(MqIcon.Download, 38.dp, c.gold)
        }
        Spacer(Modifier.height(20.dp))
        Text("لازم تحديث", style = MqType.hero.copy(fontSize = 26.sp), color = c.textPri)
        Spacer(Modifier.height(10.dp))
        Text(message, style = MqType.body, color = c.textSec, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        PrimaryButton("افتح صفحة التحديث", onClick = {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(updateUrl)))
            } catch (t: Throwable) {
            }
        }, icon = MqIcon.Download)
        Spacer(Modifier.height(10.dp))
        SecondaryButton("الدعم الفني على واتساب", onClick = { context.startActivity(Support.whatsappIntent(context)) }, icon = MqIcon.User)
        Spacer(Modifier.height(12.dp))
        Text("الإصدار الحالي مش مدعوم بعد التحديث اللي نزل.", style = MqType.label, color = c.textTer, textAlign = TextAlign.Center)
    }
}
