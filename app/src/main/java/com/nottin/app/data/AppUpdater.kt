package com.nottin.app.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdate(
    val versionName: String,
    val notes: String,
    val apkUrl: String,
)

object AppUpdater {

    fun installedVersionName(ctx: Context): String {
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        return info.versionName ?: "1.0.0"
    }

    fun installedVersionCode(ctx: Context): Long {
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        return PackageInfoCompat.getLongVersionCode(info)
    }

    private fun parseVersionParts(raw: String): List<Int> =
        raw.trim().removePrefix("v").removePrefix("V")
            .substringBefore("-")
            .split(".")
            .mapNotNull { it.filter(Char::isDigit).toIntOrNull() }

    private fun isNewer(remoteTag: String, currentName: String): Boolean {
        val r = parseVersionParts(remoteTag)
        val c = parseVersionParts(currentName)
        if (r.isEmpty()) return false
        val len = maxOf(r.size, c.size)
        for (i in 0 until len) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv != cv) return rv > cv
        }
        return false
    }

    /** Checks the latest GitHub Release for Repo.GITHUB_REPO and returns an AppUpdate if newer. */
    suspend fun checkForUpdate(ctx: Context): AppUpdate? = withContext(Dispatchers.IO) {
        val repo = Repo.GITHUB_REPO.trim()
        if (repo.isBlank() || !repo.contains("/")) return@withContext null

        val conn = (URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Nottin-Android")
        }
        try {
            if (conn.responseCode !in 200..299) return@withContext null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "").trim()
            if (tag.isBlank() || !isNewer(tag, installedVersionName(ctx))) return@withContext null

            val assets = json.optJSONArray("assets") ?: return@withContext null
            var apkUrl = ""
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                val name = a.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = a.optString("browser_download_url", "")
                    break
                }
            }
            if (apkUrl.isBlank()) return@withContext null

            AppUpdate(
                versionName = tag.removePrefix("v").removePrefix("V"),
                notes = json.optString("body", "").ifBlank { "A new version of Nottin is ready to install." },
                apkUrl = apkUrl,
            )
        } finally {
            conn.disconnect()
        }
    }

    /** Downloads the APK from GitHub Releases and opens the Android package installer. */
    suspend fun downloadAndInstall(ctx: Context, apkUrl: String, onProgress: (Float) -> Unit) {
        val file = withContext(Dispatchers.IO) {
            val outFile = File(ctx.cacheDir, "nottin-update.apk")
            val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 20_000
                readTimeout = 60_000
                setRequestProperty("User-Agent", "Nottin-Android")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    throw Exception("Download failed (${conn.responseCode})")
                }
                val total = conn.contentLengthLong.coerceAtLeast(1L)
                var downloaded = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buf)
                            if (read == -1) break
                            output.write(buf, 0, read)
                            downloaded += read
                            onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
                outFile
            } finally {
                conn.disconnect()
            }
        }

        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(installIntent)
    }
}
