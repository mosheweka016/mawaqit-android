package com.mstudio.mawaqit.data

import android.accounts.Account
import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Tasks
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Signed-in Google account, as read from Credential Manager. */
data class GoogleAccount(val email: String, val displayName: String)

/** Thrown when Google needs the user to approve the Drive scope in a system dialog. */
class DriveConsentRequired(val intentSender: android.content.IntentSender) : Exception("consent")

object GoogleDrive {
    const val WEB_CLIENT_ID = "707703708068-4tfa8m9kud8ukkbj1c4ggnkr6ru3r984.apps.googleusercontent.com"
    const val DRIVE_APP_DATA = "https://www.googleapis.com/auth/drive.appdata"
    private const val FILE_NAME = "mawaqit-backup.json"

    /** Step 1: pick the Google account and read its name. No server of ours involved. */
    suspend fun signIn(activity: Activity): GoogleAccount {
        val manager = CredentialManager.create(activity)
        val option = GetGoogleIdOption.Builder()
            .setServerClientId(WEB_CLIENT_ID)
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val response = manager.getCredential(activity, request)
        val credential = response.credential
        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val google = GoogleIdTokenCredential.createFrom(credential.data)
            val name = google.displayName?.takeIf { it.isNotBlank() } ?: google.id.substringBefore("@")
            return GoogleAccount(google.id, name)
        }
        throw IllegalStateException("credential type not supported")
    }

    /**
     * Step 2: get a short-lived access token for the drive.appdata scope.
     * Throws [DriveConsentRequired] when Google needs the approval dialog first.
     */
    suspend fun accessToken(activity: Activity, email: String): String = withContext(Dispatchers.IO) {
        val request = AuthorizationRequest.Builder()
            .setRequestedScopes(listOf(Scope(DRIVE_APP_DATA)))
            .setAccount(Account(email, "com.google"))
            .build()
        val result: AuthorizationResult = Tasks.await(Identity.getAuthorizationClient(activity).authorize(request))
        if (result.hasResolution()) {
            val sender = result.pendingIntent?.intentSender ?: throw IllegalStateException("no resolution")
            throw DriveConsentRequired(sender)
        }
        result.accessToken ?: throw IllegalStateException("no token")
    }

    private fun open(url: String, token: String, method: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = method
        c.setRequestProperty("Authorization", "Bearer $token")
        c.connectTimeout = 15000
        c.readTimeout = 20000
        return c
    }

    private fun read(c: HttpURLConnection): String {
        val stream = if (c.responseCode in 200..299) c.inputStream else c.errorStream
        val text = stream?.let { BufferedReader(InputStreamReader(it, "UTF-8")).use { r -> r.readText() } } ?: ""
        if (c.responseCode !in 200..299) throw IllegalStateException("HTTP ${c.responseCode}: ${text.take(200)}")
        return text
    }

    private suspend fun findFileId(token: String): String? = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode("name='$FILE_NAME' and trashed=false", "UTF-8")
        val c = open("https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&fields=files(id,modifiedTime)&q=$q", token, "GET")
        val body = read(c)
        val files = JSONObject(body).optJSONArray("files") ?: return@withContext null
        if (files.length() == 0) null else files.getJSONObject(0).optString("id").takeIf { it.isNotEmpty() }
    }

    /** Uploads the snapshot to the app's private Drive folder, replacing any earlier copy. */
    suspend fun upload(token: String, json: String) = withContext(Dispatchers.IO) {
        val old = findFileId(token)
        val create = open("https://www.googleapis.com/drive/v3/files?fields=id", token, "POST")
        create.doOutput = true
        create.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        OutputStreamWriter(create.outputStream, "UTF-8").use {
            val meta = JSONObject().put("name", FILE_NAME)
            meta.put("parents", org.json.JSONArray(listOf("appDataFolder")))
            it.write(meta.toString())
        }
        val id = JSONObject(read(create)).optString("id")
        if (id.isEmpty()) throw IllegalStateException("create failed")
        putContent(token, id, json)
        if (old != null && old != id) {
            try {
                read(open("https://www.googleapis.com/drive/v3/files/$old", token, "DELETE"))
            } catch (t: Throwable) {
            }
        }
    }

    private fun putContent(token: String, id: String, json: String) {
        val c = open("https://www.googleapis.com/upload/drive/v3/files/$id?uploadType=media", token, "POST")
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        OutputStreamWriter(c.outputStream, "UTF-8").use { it.write(json) }
        read(c)
    }

    /** Removes the backup file from the account's app-data folder. */
    suspend fun deleteBackup(token: String) = withContext(Dispatchers.IO) {
        val id = findFileId(token) ?: return@withContext
        read(open("https://www.googleapis.com/drive/v3/files/$id", token, "DELETE"))
    }

    /** Returns the stored backup text, or null when the account has none yet. */
    suspend fun download(token: String): String? = withContext(Dispatchers.IO) {
        val id = findFileId(token) ?: return@withContext null
        val c = open("https://www.googleapis.com/drive/v3/files/$id?alt=media", token, "GET")
        read(c)
    }
}
