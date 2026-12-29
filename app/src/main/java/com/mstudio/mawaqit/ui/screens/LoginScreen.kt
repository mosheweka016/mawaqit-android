package com.mstudio.mawaqit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.PrimaryButton
import com.mstudio.mawaqit.ui.SecondaryButton

@Composable
fun LoginScreen(onGuest: () -> Unit, googleReady: Boolean, onGoogle: () -> Unit, googleBusy: Boolean = false, googleError: String? = null, onPrivacy: () -> Unit = {}, onTerms: () -> Unit = {}, consented: Boolean = false, onConsentChange: (Boolean) -> Unit = {}) {
    val c = LocalMqColors.current
    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = MqDims.margin),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(96.dp))
            Box(
                Modifier.size(84.dp).clip(RoundedCornerShape(26.dp))
                    .background(if (c.isDark) c.surface2 else c.green),
                contentAlignment = Alignment.Center
            ) {
                MqIc(MqIcon.Kaaba, 38.dp, if (c.isDark) c.gold else Color.White, 1.6f)
            }
            Spacer(Modifier.height(22.dp))
            Text("مواقيت", style = MqType.hero.copy(fontSize = 30.sp), color = c.textPri)
            Spacer(Modifier.height(8.dp))
            Text(
                "مواقيت الصلاة والقبلة والأذكار والقرآن\nكل حاجة على جهازك، من غير حساب",
                style = MqType.body, color = c.textSec, textAlign = TextAlign.Center
            )
            Spacer(Modifier.weight(1f))
            if (googleReady) {
                PrimaryButton(
                    if (googleBusy) "بنجهز حسابك…" else "تسجيل الدخول بجوجل",
                    onClick = { if (!googleBusy && consented) onGoogle() },
                    enabled = !googleBusy && consented,
                    icon = MqIcon.Google
                )
            } else {
                Box(
                    Modifier.fillMaxWidth().height(MqDims.btnHeight)
                        .clip(RoundedCornerShape(MqDims.btnRadius))
                        .background(c.surface2)
                        .border(1.dp, c.border, RoundedCornerShape(MqDims.btnRadius)),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MqIc(MqIcon.Lock, 18.dp, c.textTer)
                        Spacer(Modifier.width(8.dp))
                        Text("تسجيل الدخول بجوجل قريبًا", style = MqType.button, color = c.textTer)
                    }
                }
            }
            if (googleError != null) {
                Spacer(Modifier.height(8.dp))
                Text(googleError, style = MqType.helper, color = c.red, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(10.dp))
            SecondaryButton("تابع كضيف", onClick = { if (consented) onGuest() }, icon = MqIcon.Person, enabled = consented)
            Spacer(Modifier.height(12.dp))
            Text(
                "الضيف: كل بياناتك محفوظة على هذا الجهاز بس.\nبحساب جوجل: تتحفظ في حسابك وترجع على أي جهاز.",
                style = MqType.helper, color = c.textTer, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().clickable { onConsentChange(!consented) }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(22.dp).clip(RoundedCornerShape(7.dp))
                        .background(if (consented) c.gold else Color.Transparent)
                        .border(1.5.dp, if (consented) c.gold else c.borderStrong, RoundedCornerShape(7.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (consented) MqIc(MqIcon.Check, 14.dp, if (c.isDark) Color(0xFF1A1409) else Color.White)
                }
                Spacer(Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("أوافق على ", style = MqType.label, color = c.textSec)
                    Text("شروط الاستخدام", style = MqType.label, color = c.gold, modifier = Modifier.clickable { onTerms() })
                    Text(" و", style = MqType.label, color = c.textSec)
                    Text("سياسة الخصوصية", style = MqType.label, color = c.gold, modifier = Modifier.clickable { onPrivacy() })
                }
            }
            Spacer(Modifier.height(6.dp))
            Spacer(Modifier.height(40.dp))
        }
    }
}
