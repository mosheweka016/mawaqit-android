package com.mstudio.mawaqit.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build

/** Technical support through WhatsApp, with the device details already filled in. */
object Support {
    const val PHONE = "201067499061"

    fun deviceLine(context: Context): String {
        val version = try {
            val pi = context.packageManager.getPackageInfo(context.packageName, 0)
            pi.versionName + " (" + pi.longVersionCode + ")"
        } catch (t: Throwable) {
            "?"
        }
        return "الإصدار: $version\nالجهاز: ${Build.MANUFACTURER} ${Build.MODEL}\nأندرويد: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
    }

    fun whatsappIntent(context: Context): Intent {
        val text = "السلام عليكم، محتاج دعم في تطبيق مواقيت.\n" + deviceLine(context) + "\n\nالمشكلة: "
        val url = "https://wa.me/$PHONE?text=" + Uri.encode(text)
        return Intent(Intent.ACTION_VIEW, Uri.parse(url))
    }
}
