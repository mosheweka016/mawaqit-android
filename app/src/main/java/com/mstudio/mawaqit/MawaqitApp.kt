package com.mstudio.mawaqit

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MawaqitApp : Application() {
    override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(base)
        CrashGuard.install(this)
    }
}

object CrashGuard {
    private const val FILE = "crash-last.txt"

    /**
     * Web3Forms access key for the developer's inbox. Crash reports only: nothing
     * is sent while the app runs normally, and no analytics or tracking is used.
     */
    private const val WEB3FORMS_KEY = "42f89342-a922-45e7-9988-5a86183033ee"
    private const val TAG = "MawaqitCrash"

    fun install(app: Application) {
        Thread.setDefaultUncaughtExceptionHandler { _, error ->
            try {
                val sw = StringWriter()
                error.printStackTrace(PrintWriter(sw))
                val report = buildString {
                    append("مواقيت — تقرير خطأ\n")
                    append("الإصدار: ").append(version(app)).append('\n')
                    append("الجهاز: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n')
                    append("أندرويد: ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n")
                    append("الوقت: ").append(SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())).append("\n\n")
                    append(sw.toString())
                }
                File(app.filesDir, FILE).writeText(report)
                Log.e(TAG, report)
                sendReport(report)
                val i = Intent(app, CrashActivity::class.java)
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
                app.startActivity(i)
            } catch (t: Throwable) {
                Log.e(TAG, "crash handler failed", t)
            }
            try {
                Thread.sleep(900)
            } catch (_: Throwable) {
            }
            Process.killProcess(Process.myPid())
            kotlin.system.exitProcess(10)
        }
    }

    /** Best-effort: a few seconds at most, and any failure is ignored. */
    private fun sendReport(report: String) {
        if (WEB3FORMS_KEY.isBlank()) return
        try {
            val conn = java.net.URL("https://api.web3forms.com/submit").openConnection() as java.net.HttpURLConnection
            conn.requestMethod = "POST"
            conn.connectTimeout = 3000
            conn.readTimeout = 3000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Accept", "application/json")
            val payload = org.json.JSONObject()
                .put("access_key", WEB3FORMS_KEY)
                .put("subject", "Mawaqit crash report")
                .put("from_name", "Mawaqit app")
                .put("message", report.take(6000))
            java.io.OutputStreamWriter(conn.outputStream, "UTF-8").use { it.write(payload.toString()) }
            conn.responseCode
            conn.disconnect()
        } catch (t: Throwable) {
        }
    }

    private fun version(app: Application): String = try {
        val pi = app.packageManager.getPackageInfo(app.packageName, 0)
        pi.versionName + " (" + pi.longVersionCode + ")"
    } catch (t: Throwable) {
        "?"
    }
}
