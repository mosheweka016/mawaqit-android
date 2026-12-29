package com.mstudio.mawaqit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mstudio.mawaqit.R
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqCard
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.TopBar

private fun readRaw(context: android.content.Context, id: Int): String = try {
    context.resources.openRawResource(id).bufferedReader().use { it.readText() }
} catch (t: Throwable) {
    ""
}

@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val text = remember { readRaw(context, R.raw.privacy_policy) }
    LegalScreen(title = "سياسة الخصوصية", text = text, onBack = onBack)
}

@Composable
fun TermsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val text = remember { readRaw(context, R.raw.terms_of_use) }
    LegalScreen(title = "شروط الاستخدام", text = text, onBack = onBack)
}

@Composable
private fun LegalScreen(title: String, text: String, onBack: () -> Unit) {
    val c = LocalMqColors.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = MqDims.margin)
    ) {
        TopBar(title = title) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface).border(1.dp, c.border, RoundedCornerShape(14.dp)).clickable { onBack() }, contentAlignment = Alignment.Center) {
                MqIc(MqIcon.Back, 18.dp, c.textPri)
            }
        }
        MqCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    text.ifBlank { "النص مش موجود في النسخة دي من التطبيق." },
                    style = MqType.body.copy(fontSize = 14.sp, lineHeight = 26.sp),
                    color = c.textPri
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
