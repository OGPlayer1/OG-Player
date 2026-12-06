package com.teja.ogplayer.data.update

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.teja.ogplayer.data.settings.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object UpdateManager {
    // TODO: GitHub "user/repo"
    const val REPO = "TejaKoduru-0329/OG-Player"

    data class Info(val version: String, val notes: String, val apkUrl: String, val size: Long)

    var available by mutableStateOf<Info?>(null); private set
    var readyFile by mutableStateOf<File?>(null); private set
    var downloading by mutableStateOf(false); private set
    var showDialog by mutableStateOf(false)

    private var receiver: BroadcastReceiver? = null

    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences("og_player_update", Context.MODE_PRIVATE)

    fun currentVersion(c: Context): String =
        runCatching { c.packageManager.getPackageInfo(c.packageName, 0).versionName }.getOrNull() ?: "0"

    private fun newer(remote: String, local: String): Boolean {
        fun p(s: String) = s.trim().removePrefix("v").split('.', '-')
            .map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val a = p(remote); val b = p(local)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private fun fileFor(c: Context, info: Info) = File(
        c.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "OGPlayer-${info.version}.apk"
    )

    private fun refreshReady(c: Context, info: Info) {
        val f = fileFor(c, info)
        readyFile = if (f.isFile && info.size > 0 && f.length() == info.size) f else null
    }

    /** 1 = update available, 0 = up to date, -1 = couldn't check */
    suspend fun check(context: Context, manual: Boolean): Int {
        val app = context.applicationContext
        val json = withContext(Dispatchers.IO) {
            runCatching {
                val c = URL("https://api.github.com/repos/$REPO/releases/latest")
                    .openConnection() as HttpURLConnection
                c.connectTimeout = 8000; c.readTimeout = 8000
                c.setRequestProperty("Accept", "application/vnd.github+json")
                c.setRequestProperty("User-Agent", "OGPlayer")
                if (c.responseCode != 200) null
                else JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            }.getOrNull()
        } ?: return -1

        val p = prefs(app)
        p.edit().putLong("last", System.currentTimeMillis()).apply()

        val tag = json.optString("tag_name")
        var url = ""; var size = 0L
        json.optJSONArray("assets")?.let { arr ->
            for (i in 0 until arr.length()) {
                val a = arr.getJSONObject(i)
                if (a.optString("name").endsWith(".apk")) {
                    url = a.optString("browser_download_url"); size = a.optLong("size"); break
                }
            }
        }

        if (tag.isBlank() || url.isBlank() || !newer(tag, currentVersion(app))) {
            available = null; readyFile = null
            app.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.listFiles()?.forEach { it.delete() }
            return 0
        }

        val info = Info(
            tag.removePrefix("v"),
            json.optString("body").ifBlank { "Bug fixes and improvements." }, url, size
        )
        available = info
        refreshReady(app, info)

        val skipped = p.getString("skip", "") == info.version
        val firstTime = p.getString("notified", "") != info.version
        val readyNotShown = readyFile != null && p.getString("prompted", "") != info.version
        if (manual || (!skipped && (firstTime || readyNotShown))) {
            showDialog = true
            p.edit().putString("notified", info.version)
                .apply { if (readyFile != null) putString("prompted", info.version) }.apply()
        }

        if (AppSettings.updateMode != 0 && readyFile == null) download(app, info)
        return 1
    }

    fun skip(context: Context) {
        available?.let { prefs(context).edit().putString("skip", it.version).apply() }
        showDialog = false
    }

    fun download(context: Context, info: Info) {
        val app = context.applicationContext
        if (downloading || readyFile != null) return

        val file = fileFor(app, info)
        file.parentFile?.mkdirs()
        if (file.exists()) file.delete()

        val wifiOnly = AppSettings.updateMode == 1
        val req = DownloadManager.Request(Uri.parse(info.apkUrl))
            .setTitle("OG Player ${info.version}")
            .setDestinationUri(Uri.fromFile(file))
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
            .setAllowedNetworkTypes(
                if (wifiOnly) DownloadManager.Request.NETWORK_WIFI
                else DownloadManager.Request.NETWORK_WIFI or DownloadManager.Request.NETWORK_MOBILE
            )
        val id = app.getSystemService(DownloadManager::class.java).enqueue(req)
        downloading = true

        receiver?.let { runCatching { app.unregisterReceiver(it) } }
        receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                if (i.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) != id) return
                downloading = false
                refreshReady(app, info)
                runCatching { app.unregisterReceiver(this) }
                if (readyFile != null) {
                    showDialog = true
                    prefs(app).edit().putString("prompted", info.version).apply()
                }
            }
        }
        ContextCompat.registerReceiver(
            app, receiver!!, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    fun install(context: Context, file: File) {
        if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}