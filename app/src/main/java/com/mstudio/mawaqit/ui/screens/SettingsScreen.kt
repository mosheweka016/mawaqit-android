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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.mstudio.mawaqit.data.AsrMethod
import com.mstudio.mawaqit.data.CalcMethod
import com.mstudio.mawaqit.data.Cities
import com.mstudio.mawaqit.data.City
import com.mstudio.mawaqit.data.Store
import com.mstudio.mawaqit.ui.ChoiceSheet
import com.mstudio.mawaqit.ui.ConfirmSheet
import com.mstudio.mawaqit.ui.ListRow
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqCard
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqSwitch
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.SectionLabel
import com.mstudio.mawaqit.ui.Segmented
import com.mstudio.mawaqit.ui.TopBar

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onClearData: () -> Unit,
    onLinkGoogle: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    onRestoreDrive: () -> Unit = {},
    onPrivacy: () -> Unit = {},
    onTerms: () -> Unit = {},
    onOpenReciters: () -> Unit = {},
    accountBusy: Boolean = false,
    accountMessage: String? = null
) {
    val c = LocalMqColors.current
    var showMethod by remember { mutableStateOf(false) }
    var showAsr by remember { mutableStateOf(false) }
    var showCity by remember { mutableStateOf(false) }
    var showHighLat by remember { mutableStateOf(false) }
    var showHijri by remember { mutableStateOf(false) }
    var showPre by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var confirmDeleteAccount by remember { mutableStateOf(false) }
    var showSound by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val appCtx = androidx.compose.ui.platform.LocalContext.current
    val appVersion = remember {
        try {
            appCtx.packageManager.getPackageInfo(appCtx.packageName, 0).versionName ?: "?"
        } catch (t: Throwable) {
            "?"
        }
    }
    var soundPreview by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            try {
                soundPreview?.release()
            } catch (t: Throwable) {
            }
        }
    }
    var locating by remember { mutableStateOf(false) }
    var locationMsg by remember { mutableStateOf<String?>(null) }
    val locationPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) locateNow(appCtx) { ok, lat, lng ->
            locating = false
            if (ok) {
                Store.useGpsLocation(lat, lng)
                locationMsg = "تم تحديد موقعك."
            } else {
                locationMsg = "مش لاقيين موقعك. اتأكد إن الـGPS شغال وجرّب تاني."
            }
        } else {
            locating = false
            locationMsg = "من غير إذن الموقع مش هنقدر نحدده."
        }
    }
    val locate: () -> Unit = {
        val granted = androidx.core.content.ContextCompat.checkSelfPermission(appCtx, android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (granted) {
            locating = true
            locationMsg = null
            locateNow(appCtx) { ok, lat, lng ->
                locating = false
                if (ok) {
                    Store.useGpsLocation(lat, lng)
                    locationMsg = "تم تحديد موقعك."
                } else {
                    locationMsg = "مش لاقيين موقعك. اتأكد إن الـGPS شغال وجرّب تاني."
                }
            }
        } else {
            locationPermission.launch(android.Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }
    var showAbout by remember { mutableStateOf(false) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var importResult by remember { mutableStateOf<String?>(null) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = try {
                ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
            } catch (t: Throwable) { "" }
            val n = com.mstudio.mawaqit.data.Backup.restore(text)
            importResult = when {
                n < 0 -> "الملف مش نسخة احتياطية من مواقيت"
                n == 0 -> "مفيش بيانات في الملف"
                else -> "تم استيراد $n صف"
            }
        }
    }
    var theme by remember { mutableStateOf(Store.themeMode) }
    var notif by remember { mutableStateOf(Store.notifications) }
    var showMorning by remember { mutableStateOf(false) }
    var showEvening by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = MqDims.margin)) {
        TopBar(title = "الإعدادات", onBack = onBack)
        Text("الصلاة", style = MqType.label, color = c.textTer, modifier = Modifier.padding(bottom = 6.dp))
        MqCard(Modifier.fillMaxWidth(), pad = 0.dp) {
            Column {
                ListRow(MqIcon.Compass, "طريقة الحساب", value = Store.method.label, onClick = { showMethod = true })
                Sep()
                ListRow(MqIcon.Clock, "المذهب", value = Store.asr.label, onClick = { showAsr = true })
                Sep()
                ListRow(MqIcon.Alert, "قاعدة خطوط العرض العالية", value = Store.highLat.label, onClick = { showHighLat = true })
                Sep()
                ListRow(MqIcon.Pin, "الموقع", value = Store.cityLabel.substringBefore("،"), onClick = { showCity = true })
                Sep()
                ListRow(MqIcon.Compass, "حدد موقعي", subtitle = locationMsg ?: if (locating) "بندور على موقعك…" else "باستخدام GPS الجهاز", onClick = { locate() })
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("التنبيهات", style = MqType.label, color = c.textTer, modifier = Modifier.padding(bottom = 6.dp))
        MqCard(Modifier.fillMaxWidth(), pad = 0.dp) {
            Column {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(c.surface2), contentAlignment = Alignment.Center) { MqIc(MqIcon.Bell, 17.dp, c.textSec) }
                    Spacer(Modifier.width(12.dp))
                    Text("التنبيهات شغالة", style = MqType.body, color = c.textPri, modifier = Modifier.weight(1f))
                    MqSwitch(notif) { notif = it; Store.updateNotifications(it) }
                }
                Sep()
                Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("لكل صلاة", style = MqType.label, color = c.textTer, modifier = Modifier.weight(1f))
                    Text("أذان", style = MqType.label, color = c.textTer)
                    Spacer(Modifier.width(10.dp))
                    Text("تنبيه", style = MqType.label, color = c.textTer)
                }
                Store.PRAYERS.forEachIndexed { i, key ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(Store.prayerLabel(key), style = MqType.body, color = c.textPri, modifier = Modifier.weight(1f))
                        MqSwitch(Store.adhanFlags[key] ?: true) { Store.setAdhanOn(key, it) }
                        Spacer(Modifier.width(10.dp))
                        MqSwitch(Store.reminderFlags[key] ?: true) { Store.setReminderOn(key, it) }
                    }
                    if (i < Store.PRAYERS.lastIndex) Sep()
                }
                Sep()
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("عدّاد الصلاة القادمة", style = MqType.body, color = c.textPri)
                        Text("إشعار ثابت فيه عدّاد تنازلي للصلاة الجاية", style = MqType.label, color = c.textTer)
                    }
                    MqSwitch(Store.nextPrayerNotif) {
                        Store.updateNextPrayerNotif(it)
                        runCatching { com.mstudio.mawaqit.notify.NextPrayerNotification.refresh(appCtx) }
                    }
                }
                Sep()
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("تذكير أذكار الصباح والمساء", style = MqType.body, color = c.textPri)
                        Text(
                            "${clockLabel(Store.adhkarMorningMinutes)} و${clockLabel(Store.adhkarEveningMinutes)}",
                            style = MqType.label, color = c.textTer
                        )
                    }
                    MqSwitch(Store.adhkarReminders) {
                        Store.updateAdhkarReminders(it)
                        runCatching { com.mstudio.mawaqit.notify.AdhkarReminders.schedule(appCtx) }
                    }
                }
                if (Store.adhkarReminders) {
                    Sep()
                    ListRow(MqIcon.Sparkle, "وقت تذكير الصباح", value = clockLabel(Store.adhkarMorningMinutes), onClick = { showMorning = true })
                    Sep()
                    ListRow(MqIcon.Moon, "وقت تذكير المساء", value = clockLabel(Store.adhkarEveningMinutes), onClick = { showEvening = true })
                }
                Sep()
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("تنبيه قبل المناسبات الهجرية", style = MqType.body, color = c.textPri)
                        Text(
                            if (Store.occasionReminders) "قبلها ${Store.occasionDaysBefore} يوم" else "مقفول",
                            style = MqType.label, color = c.textTer
                        )
                    }
                    MqSwitch(Store.occasionReminders) { Store.updateOccasionReminders(it) }
                }
                Sep()
                ListRow(MqIcon.Clock, "تنبيه قبل الأذان", value = "${Store.preAdhanMinutes} دقائق", onClick = { showPre = true })
                Sep()
                ListRow(MqIcon.Moon, "المؤذن وصوت الأذان", value = soundLabel(Store.adhanSound), onClick = { showSound = true })
                Sep()
                ListRow(MqIcon.Play, "القارئ الافتراضي", value = com.mstudio.mawaqit.data.Reciters.byId(Store.reciterId).name, onClick = onOpenReciters)
                Sep()
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("التفسير جنب الآية", style = MqType.body, color = c.textPri)
                        Text("يعرض التفسير الميسر تحت الآية اللي بتقراها", style = MqType.label, color = c.textTer)
                    }
                    MqSwitch(Store.inlineTafsir) { Store.updateInlineTafsir(it) }
                }
                Sep()
                Text(
                    "لو الإشعارات مش بتظهر: اتأكد إن إذن الإشعارات مفتوح للتطبيق من إعدادات أندرويد، واستثنيه من تحسين البطارية عشان التنبيه مييجيش متأخر.",
                    style = MqType.label, color = c.textTer, modifier = Modifier.padding(14.dp)
                )
                val exactBlocked = android.os.Build.VERSION.SDK_INT >= 31 &&
                    !(appCtx.getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager).canScheduleExactAlarms()
                if (exactBlocked) {
                    Sep()
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            try {
                                appCtx.startActivity(
                                    android.content.Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                        .setData(android.net.Uri.parse("package:" + appCtx.packageName))
                                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            } catch (t: Throwable) {
                            }
                        }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MqIc(MqIcon.Alert, 16.dp, c.red)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "التنبيهات الدقيقة مقفولة، فالأذان ممكن يتأخر. دوس هنا واسمح بالمنبهات.",
                            style = MqType.label, color = c.red
                        )
                    }
                }
                val notifBlocked = android.os.Build.VERSION.SDK_INT >= 33 &&
                    androidx.core.content.ContextCompat.checkSelfPermission(
                        appCtx, android.Manifest.permission.POST_NOTIFICATIONS
                    ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                if (notifBlocked) {
                    Sep()
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            try {
                                appCtx.startActivity(
                                    android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, appCtx.packageName)
                                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            } catch (t: Throwable) {
                            }
                        }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MqIc(MqIcon.Alert, 16.dp, c.red)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "إذن الإشعارات مقفول، فالأذان مش هينبهك. دوس هنا وافتحه.",
                            style = MqType.label, color = c.red
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("المظهر", style = MqType.label, color = c.textTer, modifier = Modifier.padding(bottom = 6.dp))
        MqCard(Modifier.fillMaxWidth(), pad = 0.dp) {
            Column {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("الوضع", style = MqType.body, color = c.textPri, modifier = Modifier.weight(1f))
                    Segmented(listOf("تلقائي", "فاتح", "غامق"), when (theme) { "auto" -> 0; "light" -> 1; else -> 2 }, onSelect = { i ->
                        theme = listOf("auto", "light", "dark")[i]
                        Store.applyTheme(theme)
                    })
                }
                Sep()
                ListRow(
                    MqIcon.Moon,
                    "التاريخ الهجري",
                    subtitle = "لو التاريخ مزحوط عن إعلان الدار",
                    value = when (Store.hijriOffset) {
                        -1 -> "متقدم يوم"
                        1 -> "متأخر يوم"
                        else -> "زي أم القرى"
                    },
                    onClick = { showHijri = true }
                )
                Sep()
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("ثيم رمضان", style = MqType.body, color = c.textPri)
                        Text("أخضر وذهبي جوه رمضان بس", style = MqType.label, color = c.textTer)
                    }
                    MqSwitch(Store.ramadanTheme) { Store.updateRamadanTheme(it) }
                }

            }
        }
        Spacer(Modifier.height(16.dp))
        Text("الحساب", style = MqType.label, color = c.textTer, modifier = Modifier.padding(bottom = 6.dp))
        MqCard(Modifier.fillMaxWidth(), pad = 0.dp) {
            Column {
                val email = Store.accountEmail
                if (email == null) {
                    ListRow(MqIcon.Google, "ربط حساب جوجل", subtitle = if (accountBusy) "بنجهز حسابك…" else "يرفع بياناتك مرة واحدة ويحفظ نسخة في حسابك", onClick = { if (!accountBusy) onLinkGoogle() })
                } else {
                    ListRow(MqIcon.Google, "حساب جوجل", value = email, subtitle = if (accountBusy) "بنجهز حسابك…" else "متزامن مع Drive")
                    Sep()
                    ListRow(MqIcon.Cloud, "استرجاع من حساب جوجل", subtitle = "ينزّل النسخة اللي في حسابك", onClick = { if (!accountBusy) onRestoreDrive() })
                    Sep()
                    ListRow(MqIcon.Back, "تسجيل الخروج", subtitle = "بيوقف المزامنة وبياناتك المحلية تفضل زي ما هي", onClick = { onSignOut() })
                }
                if (email != null) {
                    Sep()
                    ListRow(MqIcon.Trash, "حذف الحساب", subtitle = "بيمسح بياناتك من الجهاز ومن ملف Drive — مش بيحذف حساب جوجل نفسه", danger = true, onClick = { confirmDeleteAccount = true })
                }
                if (accountMessage != null) {
                    Sep()
                    Text(accountMessage, style = MqType.helper, color = c.textSec, modifier = Modifier.padding(14.dp))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        MqCard(Modifier.fillMaxWidth(), pad = 0.dp) {
            Column {
                ListRow(MqIcon.Alert, "حول التطبيق", value = appVersion, onClick = { showAbout = true })
                Sep()
                ListRow(
                    MqIcon.Refresh,
                    "فحص إعدادات التطبيق",
                    subtitle = com.mstudio.mawaqit.data.RemoteConfig.lastResult +
                        (if (com.mstudio.mawaqit.data.RemoteConfig.lastSource.isNotBlank()) " · " + com.mstudio.mawaqit.data.RemoteConfig.lastSource else ""),
                    onClick = {
                        scope.launch {
                            com.mstudio.mawaqit.data.RemoteConfig.refresh(ctx, force = true)
                        }
                    }
                )
                Sep()
                ListRow(MqIcon.User, "الدعم الفني", subtitle = "واتساب — بيتبعت معاه إصدار التطبيق والجهاز", onClick = {
                    try { ctx.startActivity(com.mstudio.mawaqit.data.Support.whatsappIntent(ctx)) } catch (t: Throwable) {}
                })
                Sep()
                ListRow(MqIcon.Lock, "سياسة الخصوصية", onClick = onPrivacy)
                Sep()
                ListRow(MqIcon.Book, "شروط الاستخدام", onClick = onTerms)
                Sep()
                ListRow(MqIcon.Download, "نسخة احتياطية على الجهاز", subtitle = "تصدير إحصاءاتك ومحفوظاتك كملف", onClick = {
                    val data = com.mstudio.mawaqit.data.Backup.snapshot()
                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_SUBJECT, "نسخة احتياطية - مواقيت")
                        putExtra(android.content.Intent.EXTRA_TEXT, data)
                    }
                    ctx.startActivity(android.content.Intent.createChooser(send, "حفظ النسخة الاحتياطية"))
                })
                Sep()
                ListRow(MqIcon.Cloud, "استيراد نسخة احتياطية", subtitle = "اختار ملف النسخة اللي صدّرته", onClick = { picker.launch(arrayOf("application/json", "text/plain", "*/*")) })
                Sep()
                ListRow(MqIcon.Trash, "مسح البيانات", onClick = { confirmClear = true })
            }
        }
        Spacer(Modifier.height(20.dp))
    }

    if (showMethod) ChoiceSheet("طريقة الحساب", CalcMethod.values().map { it.label }, CalcMethod.values().indexOf(Store.method), { showMethod = false }) { i ->
        Store.useMethod(CalcMethod.values()[i]); showMethod = false
    }
    if (showAsr) ChoiceSheet("المذهب", AsrMethod.values().map { it.label }, AsrMethod.values().indexOf(Store.asr), { showAsr = false }) { i ->
        Store.useAsr(AsrMethod.values()[i]); showAsr = false
    }
    if (showHighLat) {
        val options = com.mstudio.mawaqit.data.HighLatRule.values().map { it.label }
        ChoiceSheet("قاعدة خطوط العرض العالية", options, Store.highLat.ordinal, { showHighLat = false }) { i ->
            Store.useHighLat(com.mstudio.mawaqit.data.HighLatRule.values()[i])
            showHighLat = false
        }
    }

    if (showHijri) {
        val options = listOf("زي أم القرى", "متأخر يوم", "متقدم يوم")
        val sel = when (Store.hijriOffset) { 1 -> 1; -1 -> 2; else -> 0 }
        ChoiceSheet("التاريخ الهجري", options, sel, { showHijri = false }) { i ->
            Store.updateHijriOffset(when (i) { 1 -> 1; 2 -> -1; else -> 0 })
            showHijri = false
        }
    }

    if (showCity) ChoiceSheet("الموقع", Cities.all.map { it.label }, Cities.all.indexOfFirst { it.label == Store.cityLabel }, { showCity = false }) { i ->
        Store.useCity(Cities.all[i]); showCity = false
    }
    val morningTimes = listOf(5 * 60, 5 * 60 + 30, 6 * 60, 6 * 60 + 30, 7 * 60)
    val eveningTimes = listOf(16 * 60, 17 * 60, 17 * 60 + 30, 18 * 60, 19 * 60)
    if (showMorning) {
        ChoiceSheet("تذكير أذكار الصباح", morningTimes.map { clockLabel(it) }, morningTimes.indexOf(Store.adhkarMorningMinutes).coerceAtLeast(0), { showMorning = false }) { i ->
            Store.updateAdhkarTime(true, morningTimes[i])
            showMorning = false
            runCatching { com.mstudio.mawaqit.notify.AdhkarReminders.schedule(appCtx) }
        }
    }
    if (showEvening) {
        ChoiceSheet("تذكير أذكار المساء", eveningTimes.map { clockLabel(it) }, eveningTimes.indexOf(Store.adhkarEveningMinutes).coerceAtLeast(0), { showEvening = false }) { i ->
            Store.updateAdhkarTime(false, eveningTimes[i])
            showEvening = false
            runCatching { com.mstudio.mawaqit.notify.AdhkarReminders.schedule(appCtx) }
        }
    }
    if (showPre) {
        val preOpts = listOf(0, 1, 5, 10, 15, 20)
        val preLabels = listOf("بدون", "دقيقة واحدة (للتجربة)", "5 دقائق", "10 دقائق", "15 دقيقة", "20 دقيقة")
        ChoiceSheet("تنبيه قبل الأذان", preLabels, preOpts.indexOf(Store.preAdhanMinutes).coerceAtLeast(0), { showPre = false }) { i ->
            Store.updatePreAdhan(preOpts[i]); showPre = false
        }
    }
    if (importResult != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { importResult = null },
            confirmButton = { Text("تمام", style = MqType.button, color = c.gold, modifier = Modifier.clickable { importResult = null }) },
            title = { Text("نسخة احتياطية", style = MqType.cardTitle, color = c.textPri) },
            text = { Text(importResult ?: "", style = MqType.helper, color = c.textSec) },
            containerColor = c.surface
        )
    }
    if (showAbout) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showAbout = false },
            confirmButton = {
                Text("تمام", style = MqType.button, color = c.gold, modifier = Modifier.clickable { showAbout = false })
            },
            title = { Text("مواقيت $appVersion", style = MqType.cardTitle, color = c.textPri) },
            text = {
                Column {
                    Text("مواقيت الصلاة والقبلة والأذكار والقرآن. كل البيانات محفوظة على جهازك، مفيش حساب ومفيش سيرفر.", style = MqType.helper, color = c.textSec)
                    Spacer(Modifier.height(8.dp))
                    Text("نص القرآن: quran-uthmani (مشروع تنزيل، alquran.cloud). الخطوط: IBM Plex Sans Arabic وAmiri (رخصة OFL). صوت الأذان: تسجيل عام من archive.org.", style = MqType.label, color = c.textTer)
                }
            },
            containerColor = c.surface
        )
    }
    if (showSound) {
        val sounds = listOf("harak", "adhan", "alt1", "alt2")
        ChoiceSheet("صوت الأذان", sounds.map { soundLabel(it) }, sounds.indexOf(Store.adhanSound).coerceAtLeast(0), { showSound = false }) { i ->
            Store.updateAdhanSound(sounds[i])
            showSound = false
            try {
                val res = when (sounds[i]) {
                    "alt1" -> com.mstudio.mawaqit.R.raw.adhan_alt1
                    "alt2" -> com.mstudio.mawaqit.R.raw.adhan_alt2
                    "harak" -> com.mstudio.mawaqit.R.raw.muezzin_harak
                    else -> com.mstudio.mawaqit.R.raw.adhan
                }
                soundPreview?.let { runCatching { it.release() } }
                val p = android.media.MediaPlayer.create(ctx, res)
                soundPreview = p
                p.setOnCompletionListener {
                    runCatching { it.release() }
                    soundPreview = null
                }
                p.start()
            } catch (t: Throwable) {
            }
        }
    }
    if (confirmDeleteAccount) {
        ConfirmSheet(
            title = "حذف الحساب؟",
            body = "هيتشال كل حاجة: بياناتك على الجهاز، وملف النسخة الاحتياطية اللي في حسابك على Google Drive، وهتخرج من الحساب. ده مش بيحذف حساب جوجل نفسه. لو مفيش نت ساعتها، بيانات الجهاز هتتمسح وهتخرج من الحساب، وملف Drive ممكن يفضل — تقدر تمسحه من حسابك. مفيش رجوع بعد كده.",
            confirmLabel = "احذف الحساب",
            cancelLabel = "رجوع",
            danger = true,
            onConfirm = { confirmDeleteAccount = false; onDeleteAccount() },
            onCancel = { confirmDeleteAccount = false }
        )
    }
    if (confirmClear) {
        ConfirmSheet(
            title = "مسح كل البيانات؟",
            body = "هيتشال العدّاد والمحفوظات وسجل القراءة من على الجهاز. مفيش رجوع بعد كده.",
            confirmLabel = "امسح البيانات",
            cancelLabel = "رجوع",
            danger = true,
            onConfirm = { Store.db.clearAll(); confirmClear = false; onClearData() },
            onCancel = { confirmClear = false }
        )
    }
}

private fun soundLabel(key: String): String = when (key) {
    "alt1" -> "أذان مكة · اضغط للتغيير"
    "alt2" -> "أذان المدينة · اضغط للتغيير"
    "harak" -> "مؤذن مصري — عبد الناصر حرك"
    else -> "الأذان الأساسي · اضغط للتغيير"
}

/** Reads the device location once: last known fix first, otherwise a single fresh update with a timeout. */
private fun locateNow(ctx: android.content.Context, onDone: (Boolean, Double, Double) -> Unit) {
    try {
        val lm = ctx.getSystemService(android.content.Context.LOCATION_SERVICE) as android.location.LocationManager
        var best: android.location.Location? = null
        for (provider in listOf(android.location.LocationManager.GPS_PROVIDER, android.location.LocationManager.NETWORK_PROVIDER)) {
            try {
                val l = lm.getLastKnownLocation(provider)
                // A fix from days ago is worse than no fix: it would move the times to another town.
                val fresh = l != null && System.currentTimeMillis() - l.time < 10 * 60 * 1000L
                if (l != null && fresh && (best == null || l.time > best!!.time)) best = l
            } catch (t: Throwable) {
            }
        }
        if (best != null) {
            onDone(true, best!!.latitude, best!!.longitude)
            return
        }
        var done = false
        val listener = object : android.location.LocationListener {
            override fun onLocationChanged(location: android.location.Location) {
                if (done) return
                done = true
                try { lm.removeUpdates(this) } catch (t: Throwable) {}
                onDone(true, location.latitude, location.longitude)
            }
        }
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        handler.postDelayed({
            if (!done) {
                done = true
                try { lm.removeUpdates(listener) } catch (t: Throwable) {}
                onDone(false, 0.0, 0.0)
            }
        }, 15000)
        var requested = false
        try {
            lm.requestSingleUpdate(android.location.LocationManager.NETWORK_PROVIDER, listener, android.os.Looper.getMainLooper())
            requested = true
        } catch (t: Throwable) {
        }
        if (!requested) {
            try {
                lm.requestSingleUpdate(android.location.LocationManager.GPS_PROVIDER, listener, android.os.Looper.getMainLooper())
                requested = true
            } catch (t: Throwable) {
            }
        }
        if (!requested) {
            done = true
            onDone(false, 0.0, 0.0)
        }
    } catch (t: Throwable) {
        onDone(false, 0.0, 0.0)
    }
}

@Composable
private fun Sep() {
    val c = LocalMqColors.current
    Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
}

/** Minutes after midnight as a 12-hour clock label, matching the rest of the app. */
private fun clockLabel(minutes: Int): String {
    val h = (minutes / 60) % 24
    val m = minutes % 60
    val suffix = if (h < 12) "ص" else "م"
    val h12 = when {
        h == 0 -> 12
        h > 12 -> h - 12
        else -> h
    }
    return if (m == 0) "$h12 $suffix" else "$h12:${m.toString().padStart(2, '0')} $suffix"
}
