package com.mstudio.mawaqit.ui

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import android.app.Activity
import com.mstudio.mawaqit.data.GoogleFlow
import com.mstudio.mawaqit.data.RemoteConfig
import com.mstudio.mawaqit.data.Store
import kotlinx.coroutines.launch
import com.mstudio.mawaqit.ui.screens.AdhkarScreen
import com.mstudio.mawaqit.ui.screens.BookmarksScreen
import com.mstudio.mawaqit.ui.screens.ErrorScreen
import com.mstudio.mawaqit.ui.screens.AdhkarReaderScreen
import com.mstudio.mawaqit.ui.screens.HijriCalendarScreen
import com.mstudio.mawaqit.ui.screens.MaintenanceScreen
import com.mstudio.mawaqit.ui.screens.MoonSightingScreen
import com.mstudio.mawaqit.ui.screens.TawasheehScreen
import com.mstudio.mawaqit.ui.screens.RamadanLockedScreen
import com.mstudio.mawaqit.ui.screens.UpdateRequiredScreen
import com.mstudio.mawaqit.ui.screens.PrivacyPolicyScreen
import com.mstudio.mawaqit.ui.screens.TermsScreen
import com.mstudio.mawaqit.ui.screens.HomeScreen
import com.mstudio.mawaqit.ui.screens.LoginScreen
import com.mstudio.mawaqit.ui.screens.ProfileScreen
import com.mstudio.mawaqit.ui.screens.RamadanScreen
import com.mstudio.mawaqit.ui.screens.QuranReaderScreen
import com.mstudio.mawaqit.ui.screens.ReciterPickerScreen
import com.mstudio.mawaqit.ui.screens.DownloadsScreen
import com.mstudio.mawaqit.ui.screens.FavoritesScreen
import com.mstudio.mawaqit.ui.screens.NowPlayingBar
import com.mstudio.mawaqit.ui.screens.QuranScreen
import com.mstudio.mawaqit.ui.screens.MushafScreen
import com.mstudio.mawaqit.ui.screens.HifzScreen
import com.mstudio.mawaqit.ui.screens.OccasionsScreen
import com.mstudio.mawaqit.ui.screens.WirdScreen
import com.mstudio.mawaqit.ui.screens.SettingsScreen

private data class Tab(val id: String, val label: String, val icon: MqIcon)

@Composable
fun AppRoot(startEntered: Boolean, googleReady: Boolean, startAdhkar: String? = null) {
    // rememberSaveable: rotating the phone used to throw everything back to the home tab.
    var entered by rememberSaveable { mutableStateOf(startEntered) }
    var tab by rememberSaveable { mutableStateOf("home") }
    var route by rememberSaveable { mutableStateOf<String?>(if (startAdhkar != null) "adhkar" else null) }
    var routeArg by rememberSaveable { mutableStateOf(0) }
    var routeAyah by rememberSaveable { mutableStateOf(0) }
    var routeId by rememberSaveable { mutableStateOf(startAdhkar ?: "") }
    // The Hijri month the calendar was showing when the moon-sighting screen was opened.
    var routeMonth by rememberSaveable { mutableStateOf(0) }
    var routeYear by rememberSaveable { mutableStateOf(0) }

    // The Ramadan tab stays in the bar all year; its content follows the date.
    val tabs = buildList {
        add(Tab("home", "الرئيسية", MqIcon.Home))
        add(Tab("ramadan", "رمضان", MqIcon.Moon))
        add(Tab("quran", "القرآن", MqIcon.Book))
        add(Tab("adhkar", "الأذكار", MqIcon.Sparkle))
        add(Tab("profile", "الملف", MqIcon.Person))
    }
    // If the season ends while he is on the Ramadan tab, fall back to home.
    LaunchedEffect(tabs.size) { if (tabs.none { it.id == tab }) tab = "home" }

    // Every screen is a route inside one activity, so the system back button has to pop the route
    // instead of closing the app.
    BackHandler(enabled = route != null) { route = null }

    // The date the screens are drawn for. It is re-read when the app comes back to the foreground
    // and once a minute while it is open, so a section that opens on a given date (Ramadan) unlocks
    // by itself instead of waiting for the next restart.
    var today by remember { mutableStateOf(java.time.LocalDate.now()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) today = java.time.LocalDate.now()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            val now = java.time.LocalDate.now()
            if (now != today) today = now
        }
    }

    val activity = LocalContext.current as? Activity
    val scope = rememberCoroutineScope()
    var googleBusy by remember { mutableStateOf(false) }
    var googleError by remember { mutableStateOf<String?>(null) }
    var consentSender by remember { mutableStateOf<android.content.IntentSender?>(null) }
    var accountMsg by remember { mutableStateOf<String?>(null) }
    var consented by remember { mutableStateOf(Store.hasConsent()) }
    val appContext = LocalContext.current
    val versionCode = remember {
        try { appContext.packageManager.getPackageInfo(appContext.packageName, 0).longVersionCode.toInt() } catch (t: Throwable) { 0 }
    }
    val versionName = remember {
        try { appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName ?: "" } catch (t: Throwable) { "" }
    }
    var cfgBusy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        RemoteConfig.loadCached(appContext)
        RemoteConfig.refresh(appContext)
        com.mstudio.mawaqit.data.QuranPlayer.init(appContext)
    }

    val flow = remember {
        GoogleFlow(
            activityProvider = { activity },
            onBusy = { googleBusy = it },
            onError = { googleError = it },
            onConsent = { consentSender = it },
            onSignedIn = { Store.markEntered(); entered = true },
            onRestored = { accountMsg = it },
            onAccountDeleted = { accountMsg = null; entered = false }
        )
    }
    val consentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        scope.launch { flow.consentResult(result.resultCode == Activity.RESULT_OK) }
    }
    LaunchedEffect(consentSender) {
        val sender = consentSender
        if (sender != null) {
            try {
                consentLauncher.launch(IntentSenderRequest.Builder(sender).build())
            } catch (t: Throwable) {
                googleError = "مش عارفين نفتح شاشة إذن Drive. جرّب تاني."
            }
            consentSender = null
        }
    }

    MqTheme(dark = Store.isDark) {
        val c = LocalMqColors.current
        Box(Modifier.fillMaxSize().background(c.bg)) {
            if (RemoteConfig.maintenance) {
                MaintenanceScreen(
                    message = RemoteConfig.maintenanceMessage,
                    busy = cfgBusy,
                    onRetry = {
                        cfgBusy = true
                        scope.launch {
                            RemoteConfig.refresh(appContext, force = true)
                            cfgBusy = false
                        }
                    }
                )
            } else if (RemoteConfig.needsUpdate(versionCode, versionName)) {
                UpdateRequiredScreen(
                    message = RemoteConfig.updateMessage,
                    updateUrl = RemoteConfig.updateUrl,
                    latestLabel = RemoteConfig.latestLabel(),
                    currentLabel = versionName,
                    apkUrl = RemoteConfig.latestApkUrl
                )
            } else if (!entered) {
                Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                    if (route == "privacy" || route == "terms") {
                        if (route == "privacy") PrivacyPolicyScreen(onBack = { route = null })
                        else TermsScreen(onBack = { route = null })
                        return@Column
                    }
                    LoginScreen(
                        onGuest = {
                            if (consented) {
                                Store.acceptConsent()
                                Store.useGuest(true)
                                Store.markEntered()
                                entered = true
                            }
                        },
                        consented = consented,
                        onConsentChange = { consented = it },
                        googleReady = googleReady,
                        googleBusy = googleBusy,
                        googleError = googleError,
                        onPrivacy = { route = "privacy" },
                        onTerms = { route = "terms" },
                        onGoogle = {
                            if (activity == null) {
                                googleError = "مش عارفين نفتح تسجيل الدخول."
                            } else if (!googleBusy && consented) {
                                Store.acceptConsent()
                                scope.launch { flow.start() }
                            }
                        }
                    )
                }
            } else {
                Column(Modifier.fillMaxSize().statusBarsPadding()) {
                    Box(Modifier.weight(1f)) {
                        when {
                            route == "settings" -> SettingsScreen(
                                onBack = { route = null },
                                onClearData = { route = null },
                                onLinkGoogle = { scope.launch { flow.start() } },
                                onSignOut = {
                                    Store.signOutAccount()
                                    accountMsg = "اتسجل الخروج. بياناتك على الجهاز زي ما هي."
                                },
                                onDeleteAccount = { scope.launch { flow.deleteAccount() } },
                                onRestoreDrive = { scope.launch { flow.restoreFromDrive() } },
                                accountBusy = googleBusy,
                                accountMessage = accountMsg,
                                onPrivacy = { route = "privacy" },
                                onTerms = { route = "terms" },
                                onOpenReciters = { route = "reciters" }
                            )
                            route == "reader" -> QuranReaderScreen(
                                surahNumber = routeArg,
                                startAyah = routeAyah,
                                onBack = { route = null },
                                onOpenReciters = { route = "reciters" },
                                onOpenMushafPage = { p -> routeArg = p; routeAyah = 0; route = "mushaf" }
                            )
                            route == "mushaf" -> MushafScreen(startPage = routeArg.coerceAtLeast(1), onBack = { route = null })
                            route == "hifz" -> HifzScreen(onBack = { route = null })
                            route == "occasions" -> OccasionsScreen(onBack = { route = null })
                            route == "wird" -> WirdScreen(
                                onBack = { route = null },
                                onOpenMushaf = { p -> routeArg = p; routeAyah = 0; route = "mushaf" }
                            )
                            route == "reciters" -> ReciterPickerScreen(onBack = { route = null }, onPicked = { route = null })
                            route == "downloads" -> DownloadsScreen(onBack = { route = null }, onOpenReciters = { route = "reciters" })
                            route == "favorites" -> FavoritesScreen(onBack = { route = null }, onOpen = { n, a -> routeArg = n; routeAyah = a; route = "reader" })
                            route == "bookmarks" -> BookmarksScreen(onBack = { route = null }, onOpen = { n, a -> routeArg = n; routeAyah = a; route = "reader" })
                            route == "calendar" -> HijriCalendarScreen(onBack = { route = null }, onOpenMoon = { y, m ->
                                routeYear = y; routeMonth = m; route = "moonsighting"
                            })
                            route == "tawasheeh" -> TawasheehScreen(onBack = { route = null })
                            route == "moonsighting" -> MoonSightingScreen(
                                onBack = { route = null },
                                startYear = routeYear,
                                startMonth = routeMonth
                            )
                            route == "privacy" -> PrivacyPolicyScreen(onBack = { route = null })
                            route == "terms" -> TermsScreen(onBack = { route = null })
                            route == "adhkar" -> AdhkarReaderScreen(categoryId = routeId.ifBlank { "morning" }, onBack = { route = null })
                            else -> when (tab) {
                                "home" -> if (Store.todaySet().fajr.isNaN()) {
                                    ErrorScreen(
                                        onRetry = {
                                            // Re-read the saved location and recalculate, then go home.
                                            Store.init(appContext)
                                            tab = "home"
                                        },
                                        onOpenSettings = { route = "settings" }
                                    )
                                } else Scrollable { HomeScreen(
                                    onOpenQuran = { tab = "quran" },
                                    onOpenAdhkar = { tab = "adhkar" },
                                    onOpenRamadan = { tab = "ramadan" },
                                    onOpenSettings = { route = "settings" },
                                    onOpenProfile = { tab = "profile" },
                                    onOpenCalendar = { route = "calendar" },
                                    onOpenMoon = { routeYear = 0; routeMonth = 0; route = "moonsighting" },
                                    onOpenSurah = { n, a -> routeArg = n; routeAyah = a; route = "reader" },
                                    onOpenOccasions = { route = "occasions" }
                                ) }
                                "ramadan" -> if (!com.mstudio.mawaqit.data.Ramadan.isOpen(today)) {
                                    Scrollable { RamadanLockedScreen() }
                                } else Scrollable {
                                    RamadanScreen(
                                        onOpenSettings = { route = "settings" },
                                        onOpenTawasheeh = { route = "tawasheeh" }
                                    )
                                }
                                "quran" -> QuranScreen(
                                    onOpenSurah = { n, a -> routeArg = n; routeAyah = a; route = "reader" },
                                    onOpenReciters = { route = "reciters" },
                                    onOpenDownloads = { route = "downloads" },
                                    onOpenFavorites = { route = "favorites" },
                                    onOpenMushaf = { routeArg = 1; routeAyah = 0; route = "mushaf" },
                                    onOpenHifz = { route = "hifz" },
                                    onOpenWird = { route = "wird" }
                                )
                                "adhkar" -> Scrollable { AdhkarScreen(onOpenCategory = { id -> routeId = id; route = "adhkar" }) }
                                else -> Scrollable { ProfileScreen(onOpenSettings = { route = "settings" }, onOpenBookmarks = { route = "bookmarks" }) }
                            }
                        }
                    }
                    if (route != "reader" && com.mstudio.mawaqit.data.QuranPlayer.surah > 0) {
                        NowPlayingBar(onOpen = {
                            routeArg = com.mstudio.mawaqit.data.QuranPlayer.surah
                            routeAyah = if (com.mstudio.mawaqit.data.QuranPlayer.ayah > 0) com.mstudio.mawaqit.data.QuranPlayer.ayah else 1
                            route = "reader"
                        })
                    }
                    BottomBar(tabs = tabs, selected = tab, onSelect = { tab = it; route = null })
                }
            }
        }
    }
}

@Composable
private fun Scrollable(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { content() }
}

@Composable
private fun BottomBar(tabs: List<Tab>, selected: String, onSelect: (String) -> Unit) {
    val c = LocalMqColors.current
    Row(
        Modifier.fillMaxWidth().height(86.dp).background(c.bg2).navigationBarsPadding().padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        tabs.forEach { t ->
            val active = t.id == selected
            Column(
                Modifier.clip(RoundedCornerShape(14.dp)).clickable { onSelect(t.id) }.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier.size(46.dp, 28.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (active) c.gold.copy(alpha = 0.12f) else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    MqIc(t.icon, 19.dp, if (active) c.gold else c.textTer)
                }
                Spacer(Modifier.height(4.dp))
                Text(t.label, style = MqType.tab, color = if (active) c.gold else c.textTer)
            }
        }
    }
}
