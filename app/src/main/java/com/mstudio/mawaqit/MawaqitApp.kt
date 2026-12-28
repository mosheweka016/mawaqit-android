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

    private fun version(app: Application): String = try {
        val pi = app.packageManager.getPackageInfo(app.packageName, 0)
        pi.versionName + " (" + pi.longVersionCode + ")"
    } catch (t: Throwable) {
        "?"
    }
}
