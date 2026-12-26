package com.pcdeck.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * In-app updates: checks the GitHub Release feed and installs the new APK over the current one.
 * The APK is signed with the project keystore, so Android treats it as an update — settings,
 * containers and saves stay in place.
 */
data class UpdateInfo(
    val version: String,
    val apkUrl: String,
    val pageUrl: String,
    val notes: String,
    val sizeBytes: Long
)

object UpdateManager {

    private const val OWNER = "meri64990-sys"
    private const val REPO = "App232-"

    suspend fun latestRelease(): UpdateInfo? = withContext(Dispatchers.IO) {
        try {
            val url = URL("https://api.github.com/repos/$OWNER/$REPO/releases/latest")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 12000
                readTimeout = 12000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "PCDeck-Updater")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "").removePrefix("v")
            val assets = json.optJSONArray("assets")
            var apkUrl = ""
            var size = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.optJSONObject(i) ?: continue
                    val name = a.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url", "")
                        size = a.optLong("size", 0L)
                        break
                    }
                }
            }
            if (apkUrl.isEmpty()) return@withContext null
            UpdateInfo(
                version = tag,
                apkUrl = apkUrl,
                pageUrl = json.optString("html_url", ""),
                notes = json.optString("body", ""),
                sizeBytes = size
            )
        } catch (_: Exception) {
            null
        }
    }

    /** true when [remote] is a higher version than [current] (semver-ish comparison). */
    fun isNewer(remote: String, current: String): Boolean {
        val a = remote.split(".", "-").mapNotNull { it.toIntOrNull() }
        val b = current.split(".", "-").mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** Downloads the APK into the app cache and opens the system installer. */
    suspend fun downloadApk(
        context: Context,
        url: String,
        onProgress: (Float) -> Unit = {}
    ): File? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.cacheDir, "updates")
            dir.mkdirs()
            dir.listFiles()?.forEach { it.delete() }
            val target = File(dir, "pcdeck-update.apk")
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20000
                readTimeout = 30000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "PCDeck-Updater")
            }
            conn.inputStream.use { input ->
                val total = conn.contentLengthLong
                var written = 0L
                target.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                        written += read
                        if (total > 0) onProgress(written.toFloat() / total.toFloat())
                    }
                }
            }
            conn.disconnect()
            if (target.length() > 1024 * 1024) target else null
        } catch (_: Exception) {
            null
        }
    }

    fun installApk(context: Context, file: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context, context.packageName + ".fileprovider", file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openPage(context: Context, url: String) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
        }
    }
}
