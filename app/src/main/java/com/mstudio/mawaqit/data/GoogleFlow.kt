package com.mstudio.mawaqit.data

import android.app.Activity
import android.content.IntentSender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Runs Google sign-in plus the Drive app-data backup actions and reports state back to the UI.
 * Nothing goes to a server of ours: the Google ID comes from Credential Manager, the Drive token
 * is used once and dropped, and the backup file sits in the app's private Drive folder.
 */
class GoogleFlow(
    private val activityProvider: () -> Activity?,
    private val onBusy: (Boolean) -> Unit,
    private val onError: (String?) -> Unit,
    private val onConsent: (IntentSender) -> Unit,
    private val onSignedIn: () -> Unit,
    private val onRestored: (String) -> Unit = {},
    private val onAccountDeleted: () -> Unit = {}
) {
    private var pendingAccount: GoogleAccount? = null
    private var pendingAction: (suspend (String) -> Unit)? = null

    private fun humanError(t: Throwable): String {
        val text = (t.message ?: "") + " " + (t.cause?.message ?: "")
        return when {
            text.contains("DEVELOPER_ERROR") || text.contains(":10:") || text.contains("28444") ->
                "جوجل لسه بيفعّل إعدادات التطبيق. جرّب تاني بعد شوية."
            text.contains("CANCEL", ignoreCase = true) -> "اتلغى تسجيل الدخول."
            text.contains("No credentials", ignoreCase = true) || text.contains("no credential", ignoreCase = true) ->
                "مفيش حساب جوجل متاح على الجهاز. ضيف حساب من إعدادات أندرويد الأول."
            text.contains("NETWORK", ignoreCase = true) -> "مفيش نت. جرّب تاني."
            else -> "مش عارفين نكمل. جرّب تاني."
        }
    }

    private fun currentAccount(): GoogleAccount? {
        val email = Store.accountEmail ?: return null
        return GoogleAccount(email, Store.userName)
    }

    /** Sign in and link the account, uploading the local data once. */
    suspend fun start() {
        val act = activityProvider() ?: run { onError("مش عارفين نفتح تسجيل الدخول."); return }
        onBusy(true)
        onError(null)
        try {
            val account = GoogleDrive.signIn(act)
            pendingAccount = account
            // The account is only linked once Drive actually answered: a failed token used to leave
            // "حساب جوجل" showing while the app was still signed out.
            pendingAction = { token ->
                Store.setName(account.displayName)
                Store.useGuest(false)
                Store.setAccount(account.email)
                syncBackup(token)
            }
            withToken(account)
        } catch (t: Throwable) {
            onBusy(false)
            onError(humanError(t))
        }
    }

    /** Pulls the backup from the linked account and restores it. */
    suspend fun restoreFromDrive() {
        val account = currentAccount() ?: run { onError("اربط حساب جوجل الأول."); return }
        onBusy(true)
        onError(null)
        pendingAccount = account
        pendingAction = { token -> restoreBackup(token) }
        withToken(account)
    }

    /** Deletes the Drive backup, then wipes the local data and signs out. */
    suspend fun deleteAccount() {
        val account = currentAccount()
        if (account == null) {
            Store.wipeLocalData()
            onAccountDeleted()
            return
        }
        onBusy(true)
        onError(null)
        pendingAccount = account
        pendingAction = { token -> deleteRemote(token) }
        withToken(account)
    }

    suspend fun consentResult(granted: Boolean) {
        val account = pendingAccount
        if (!granted || account == null) {
            onBusy(false)
            onError("من غير إذن Drive مش هنقدر نوصل للنسخة الاحتياطية. جرّب تاني.")
            return
        }
        onBusy(true)
        onError(null)
        withToken(account)
    }

    private suspend fun withToken(account: GoogleAccount) {
        val act = activityProvider() ?: return
        try {
            val token = GoogleDrive.accessToken(act, account.email)
            pendingAction?.invoke(token)
        } catch (e: DriveConsentRequired) {
            onBusy(false)
            onConsent(e.intentSender)
        } catch (t: Throwable) {
            onBusy(false)
            onError("مش عارفين نوصل لـDrive. جرّب تاني.")
        }
    }

    private suspend fun syncBackup(token: String) {
        val act = activityProvider() ?: return
        try {
            val remote = withContext(Dispatchers.IO) { GoogleDrive.download(token) }
            val prefs = act.getSharedPreferences("mawaqit", android.content.Context.MODE_PRIVATE)
            if (remote != null && !prefs.getBoolean("drive_restored", false)) {
                withContext(Dispatchers.IO) { Backup.restore(remote) }
                prefs.edit().putBoolean("drive_restored", true).apply()
            }
            val snapshot = withContext(Dispatchers.IO) { Backup.snapshot() }
            GoogleDrive.upload(token, snapshot)
            onBusy(false)
            onError(null)
            onSignedIn()
        } catch (t: Throwable) {
            onBusy(false)
            onError("مش عارفين نحدّث النسخة على Drive. بياناتك على الجهاز زي ما هي.")
            onSignedIn()
        }
    }

    private suspend fun restoreBackup(token: String) {
        val remote = withContext(Dispatchers.IO) { GoogleDrive.download(token) }
        if (remote == null) {
            onBusy(false)
            onRestored("مفيش نسخة احتياطية في حسابك لحد الآن.")
            return
        }
        val n = withContext(Dispatchers.IO) { Backup.restore(remote) }
        onBusy(false)
        onRestored(if (n < 0) "النسخة في الحساب مش مقروءة." else if (n == 0) "النسخة فاضية." else "تم استرجاع $n صف من حسابك.")
    }

    private suspend fun deleteRemote(token: String) {
        try {
            withContext(Dispatchers.IO) { GoogleDrive.deleteBackup(token) }
        } catch (t: Throwable) {
            // keep going: local data still gets wiped
        }
        withContext(Dispatchers.IO) { Store.wipeLocalData() }
        Store.signOutAccount()
        onBusy(false)
        onAccountDeleted()
    }
}
