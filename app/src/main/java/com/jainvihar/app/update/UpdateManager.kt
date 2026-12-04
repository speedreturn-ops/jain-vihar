package com.jainvihar.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Updates the app from the GitHub "latest" release, without uninstalling.
 *
 * Android installs the new APK over the old one, so all saved data (reports,
 * settings, photos) is kept as long as: same package name, same signing key,
 * and a higher versionCode. The GitHub build guarantees all three.
 */
object UpdateManager {
    private const val VERSION_URL =
        "https://github.com/speedreturn-ops/jain-vihar/releases/download/latest/version.json"

    data class Info(val versionCode: Long, val versionName: String, val apkUrl: String, val notes: String)

    sealed interface State {
        data object Idle : State
        data object Checking : State
        data object UpToDate : State
        data class Available(val info: Info) : State
        data class Downloading(val info: Info, val percent: Int) : State
        data class Ready(val info: Info, val file: File) : State
        data class Error(val message: String) : State
    }

    @Serializable
    private data class VersionJson(
        val versionCode: Long,
        val versionName: String,
        val apkUrl: String,
        val notes: String = "",
    )

    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()

    /** (versionCode, versionName) of the installed app. */
    fun currentVersion(context: Context): Pair<Long, String> {
        val pi = context.packageManager.getPackageInfo(context.packageName, 0)
        val code = if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
        return code to (pi.versionName ?: "?")
    }

    /** @param silent when true, failures and "up to date" are not shown to the user. */
    fun check(context: Context, silent: Boolean) {
        val s = _state.value
        if (s is State.Checking || s is State.Downloading) return
        val app = context.applicationContext
        if (!silent) _state.value = State.Checking
        job = scope.launch {
            try {
                val text = httpGet(VERSION_URL)
                val v = json.decodeFromString(VersionJson.serializer(), text)
                val (installed, _) = currentVersion(app)
                _state.value = if (v.versionCode > installed) {
                    State.Available(Info(v.versionCode, v.versionName, v.apkUrl, v.notes))
                } else if (silent) State.Idle else State.UpToDate
            } catch (e: Exception) {
                _state.value = if (silent) State.Idle else State.Error("Couldn't check for updates. Check your internet connection.")
            }
        }
    }

    fun download(context: Context) {
        val info = (_state.value as? State.Available)?.info
            ?: (_state.value as? State.Error)?.let { lastInfo } ?: return
        lastInfo = info
        val app = context.applicationContext
        _state.value = State.Downloading(info, 0)
        job = scope.launch {
            try {
                val dir = File(app.cacheDir, "updates").apply { mkdirs() }
                dir.listFiles()?.forEach { it.delete() }
                val out = File(dir, "JainVihar-${info.versionCode}.apk")
                val conn = open(info.apkUrl)
                val total = conn.contentLengthLong
                conn.inputStream.use { input ->
                    out.outputStream().use { output ->
                        val buf = ByteArray(64 * 1024)
                        var done = 0L
                        var lastPct = -1
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            output.write(buf, 0, n)
                            done += n
                            if (total > 0) {
                                val pct = (done * 100 / total).toInt()
                                if (pct != lastPct) {
                                    lastPct = pct
                                    _state.value = State.Downloading(info, pct)
                                }
                            }
                        }
                    }
                }
                conn.disconnect()
                if (out.length() < 1_000_000L || !looksLikeZip(out)) {
                    out.delete()
                    throw IllegalStateException("bad file")
                }
                _state.value = State.Ready(info, out)
                install(app) // opens Android's installer; harmless if blocked in background
            } catch (e: Exception) {
                _state.value = State.Error("Download failed. Please try again.")
            }
        }
    }

    private var lastInfo: Info? = null

    /**
     * Opens Android's installer for the downloaded APK.
     * @return false if the user first has to allow "install unknown apps" for this app.
     */
    fun install(context: Context): Boolean {
        val ready = _state.value as? State.Ready ?: return false
        if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            val settings = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(settings) }
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", ready.file)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    fun reset() {
        if (_state.value !is State.Downloading) _state.value = State.Idle
    }

    // ---------- helpers ----------

    private fun open(url: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        c.instanceFollowRedirects = true
        c.useCaches = false
        c.setRequestProperty("Cache-Control", "no-cache")
        c.setRequestProperty("User-Agent", "JainVihar-Updater")
        if (c.responseCode !in 200..299) throw IllegalStateException("HTTP ${c.responseCode}")
        return c
    }

    private fun httpGet(url: String): String {
        val c = open(url)
        return try { c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
    }

    private fun looksLikeZip(f: File): Boolean = f.inputStream().use { it.read() == 'P'.code && it.read() == 'K'.code }
}
