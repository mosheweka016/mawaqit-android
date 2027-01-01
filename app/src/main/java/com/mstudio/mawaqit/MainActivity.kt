package com.mstudio.mawaqit

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.mstudio.mawaqit.data.Store
import com.mstudio.mawaqit.notify.Adhan
import com.mstudio.mawaqit.notify.NextPrayerNotification
import com.mstudio.mawaqit.notify.AdhkarReminders
import com.mstudio.mawaqit.ui.AppRoot

class MainActivity : ComponentActivity() {

    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            Store.updateNotifications(true)
            Adhan.reschedule(this)
        }
    }

    override fun onResume() {
        super.onResume()
        runCatching { NextPrayerNotification.refresh(this) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        Store.systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        Adhan.ensureChannels(this)
        Adhan.reschedule(this)
        com.mstudio.mawaqit.notify.RamadanAlarms.reschedule(this)
        NextPrayerNotification.refresh(this)
        AdhkarReminders.schedule(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val started = getSharedPreferences("mawaqit", MODE_PRIVATE).getBoolean("entered", false)
        val adhkar = intent?.getStringExtra("adhkar")
        setContent {
            AppRoot(startEntered = started, googleReady = true, startAdhkar = adhkar)
        }
    }
}
