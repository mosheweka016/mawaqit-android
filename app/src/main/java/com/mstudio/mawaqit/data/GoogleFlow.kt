package com.mstudio.mawaqit.data

import android.app.Activity
import android.content.Context
import android.content.IntentSender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Runs the whole Google sign-in + Drive app-data backup flow and reports state back
 * to the UI through callbacks. Nothing is sent to a server of ours: the Google ID
 * comes from Credential Manager, the Drive token lives in memory for one sync only,
 * and the backup file sits in the app's private Drive folder.
 */
class GoogleFlow(
    private val activityProvider: () -> Activity?,
    private val onBusy: (Boolean) -> Unit,
    private val onError: (String?) -> Unit,
    private val onConsent: (IntentSender) -> Unit,
    private val onSignedIn: () -> Unit
) {
    private var pending: GoogleAccount? = null

    private fun humanError(t: Throwable): String {
        val text = (t.message ?: "") + " " + (t.cause?.message ?: "")
        return when {
            text.contains("DEVELOPER_ERROR") || text.contains(":10:") || text.contains("28444") ->
                "جوجل لسه بيفعّل إعدادات التطبيق. جرّب تاني بعد شوية."
            text.contains("CANCEL", ignoreCase = true) -> "اتلغى تسجيل الدخول."
            text.contains("No credentials", ignoreCase = true) || text.contains("no credential", ignoreCase = true) ->
                "مفيش حساب جوجل متاح على الجهاز. ضيف حساب من إعدادات أندرويد الأول."
            text.contains("NETWORK", ignoreCase = true) -> "مفيش نت. جرّب تاني."
            else -> "مش عارفين نكمل تسجيل الدخول. جرّب تاني."
        }
    }

    suspend fun start() {
        val act = activityProvider() ?: run { onError("مش عارفين نفتح تسجيل الدخول."); return }
        onBusy(true)
        onError(null)
        try {
            val account = GoogleDrive.signIn(act)
            Store.setName(account.displayName)
            Store.useGuest(false)
            pending = account
            syncDrive(account)
        } catch (t: Throwable) {
            onBusy(false)
            onError(humanError(t))
        }
    }

    suspend fun consentResult(granted: Boolean) {
        val account = pending
        if (!granted || account == null) {
            onBusy(false)
            onError("من غير إذن Drive مش هنقدر نحفظ نسخة في حسابك. تقدر تتابع كضيف.")
            return
        }
        onBusy(true)
        onError(null)
        syncDrive(account)
    }

    private suspend fun syncDrive(account: GoogleAccount) {
        val act = activityProvider() ?: return
        try {
            val token = GoogleDrive.accessToken(act, account.email)
            val remote = withContext(Dispatchers.IO) { GoogleDrive.download(token) }
            val prefs = act.getSharedPreferences("mawaqit", Context.MODE_PRIVATE)
            if (remote != null && !prefs.getBoolean("drive_restored", false)) {
                withContext(Dispatchers.IO) { Backup.restore(remote) }
                prefs.edit().putBoolean("drive_restored", true).apply()
            }
            val snapshot = withContext(Dispatchers.IO) { Backup.snapshot() }
            GoogleDrive.upload(token, snapshot)
            prefs.edit().putBoolean("drive_linked", true).putString("drive_email", account.email).apply()
            onBusy(false)
            onError(null)
            onSignedIn()
        } catch (e: DriveConsentRequired) {
            onBusy(false)
            onConsent(e.intentSender)
        } catch (t: Throwable) {
            onBusy(false)
            onError("مش عارفين نوصل لـDrive. بياناتك على الجهاز زي ما هي، جرّب تاني.")
        }
    }
}
