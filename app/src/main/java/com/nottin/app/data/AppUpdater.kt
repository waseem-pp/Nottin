package com.nottin.app.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.nottin.app.MainActivity
import com.nottin.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class AppUpdate(
    val versionName: String,
    val description: String,
    val apkUrl: String,
    val apkSize: Long = 0L,
    val publishedAt: Long = System.currentTimeMillis(),
    val isNewer: Boolean = true,
)

private const val UPDATE_CHANNEL_ID = "app_updates"
private const val UPDATE_NOTIFICATION_ID = 4102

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

    private fun isNewerVersion(remoteTag: String, currentName: String): Boolean {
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

    private fun parseIsoTime(raw: String): Long {
        if (raw.isBlank()) return System.currentTimeMillis()
        return runCatching {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.parse(raw)?.time
        }.getOrNull() ?: System.currentTimeMillis()
    }

    private fun cleanDescription(rawBody: String, versionName: String): String {
        val lines = rawBody.lines()
            .map { it.trim() }
            .filter { line ->
                line.isNotBlank() &&
                    !line.startsWith("Automatic build from commit", ignoreCase = true)
            }
            .map { line ->
                line.removePrefix("- ").removePrefix("* ").replace("`", "").trim()
            }
            .filter { it.isNotBlank() }

        return if (lines.isNotEmpty()) {
            lines.joinToString("\n")
        } else {
            "Nottin v$versionName includes the latest improvements, performance upgrades, and fixes."
        }
    }

    /** Fetches the latest release info (used for both update checks and the Notifications feed). */
    suspend fun fetchLatestRelease(ctx: Context): AppUpdate? = withContext(Dispatchers.IO) {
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
            if (tag.isBlank()) return@withContext null

            val assets = json.optJSONArray("assets") ?: return@withContext null
            var apkUrl = ""
            var apkSize = 0L
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                val name = a.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = a.optString("browser_download_url", "")
                    apkSize = a.optLong("size", 0L)
                    break
                }
            }
            if (apkUrl.isBlank()) return@withContext null

            val versionName = tag.removePrefix("v").removePrefix("V")
            val isNewer = isNewerVersion(tag, installedVersionName(ctx))
            val description = cleanDescription(json.optString("body", ""), versionName)
            val publishedAt = parseIsoTime(json.optString("published_at", ""))

            AppUpdate(
                versionName = versionName,
                description = description,
                apkUrl = apkUrl,
                apkSize = apkSize,
                publishedAt = publishedAt,
                isNewer = isNewer,
            )
        } finally {
            conn.disconnect()
        }
    }

    /** Returns an AppUpdate only if the latest release is newer than the installed version. */
    suspend fun checkForUpdate(ctx: Context): AppUpdate? =
        fetchLatestRelease(ctx)?.takeIf { it.isNewer }

    /** Posts a clean system notification once for a new update version if notification permission is granted. */
    fun notifyUpdateIfNeeded(ctx: Context, update: AppUpdate) {
        if (!update.isNewer) return
        Prefs.init(ctx)
        if (Prefs.notifiedUpdateVersion == update.versionName) return
        if (!WorkReminderScheduler.hasNotificationPermission(ctx)) return

        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(UPDATE_CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(UPDATE_CHANNEL_ID, "App Updates", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Notifies you when a new version of Nottin is available"
                }
            )
        }

        val openApp = PendingIntent.getActivity(
            ctx,
            1,
            Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(ctx, UPDATE_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Nottin v${update.versionName} Update Available")
            .setContentText(update.description)
            .setStyle(NotificationCompat.BigTextStyle().bigText(update.description))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()

        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
        ) {
            NotificationManagerCompat.from(ctx).notify(UPDATE_NOTIFICATION_ID, notification)
            Prefs.markUpdateNotified(update.versionName)
        }
    }

    /** Downloads the APK and opens the Android package installer. */
    suspend fun downloadAndInstall(ctx: Context, apkUrl: String, expectedSize: Long = 0L, onProgress: (Float) -> Unit) {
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
                    throw Exception("Update download failed (${conn.responseCode})")
                }
                val total = conn.contentLengthLong.takeIf { it > 0L } ?: expectedSize.coerceAtLeast(1L)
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
