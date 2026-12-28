package com.mstudio.mawaqit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mstudio.mawaqit.ui.Banner
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.PrimaryButton
import com.mstudio.mawaqit.ui.SecondaryButton

@Composable
fun ErrorScreen(onRetry: () -> Unit, onOpenSettings: () -> Unit) {
    val c = LocalMqColors.current
    Column(Modifier.fillMaxSize().padding(horizontal = MqDims.margin), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(10.dp))
        Banner("مش قادرين نحسب المواقيت من الموقع الحالي")
        Spacer(Modifier.height(70.dp))
        Box(
            Modifier.size(96.dp).clip(RoundedCornerShape(28.dp)).background(c.surface)
                .border(1.dp, c.border, RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center
        ) { MqIc(MqIcon.Compass, 42.dp, c.textTer, 1.5f) }
        Spacer(Modifier.height(18.dp))
        Text("تعذّر حساب المواقيت", style = MqType.section, color = c.textPri)
        Spacer(Modifier.height(8.dp))
        Text(
            "تأكد إن المدينة أو الموقع متسجلين صح في الإعدادات. المواقيت بتتحسب على الجهاز، فمحتاجة إحداثيات صحيحة.",
            style = MqType.body, color = c.textSec, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        PrimaryButton("حاول تاني", onClick = onRetry, icon = MqIcon.Refresh)
        Spacer(Modifier.height(10.dp))
        SecondaryButton("افتح الإعدادات", onClick = onOpenSettings)
        Spacer(Modifier.height(16.dp))
        Text("آخر حساب ناجح: النهاردة 9:12 ص", style = MqType.label, color = c.textTer)
    }
}
