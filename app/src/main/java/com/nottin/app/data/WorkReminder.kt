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
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.nottin.app.MainActivity
import com.nottin.app.R
import java.util.concurrent.TimeUnit

private const val WORK_NAME = "pending_work_reminder"
private const val CHANNEL_ID = "pending_work_reminders"
private const val PREF_NAME = "nottin_reminders"
private const val KEY_COUNT = "pending_count"
private const val KEY_TITLES = "pending_titles"
private const val NOTIFICATION_ID = 4101

/** Schedules or cancels the periodic reminder for works not yet marked as finished. */
object WorkReminderScheduler {

    fun formatInterval(minutes: Int): String {
        val m = minutes.coerceAtLeast(15)
        val h = m / 60
        val rem = m % 60
        return when {
            h == 0 -> "$m minute${if (m == 1) "" else "s"}"
            rem == 0 -> "$h hour${if (h == 1) "" else "s"}"
            else -> "$h hr $rem min"
        }
    }

    fun hasNotificationPermission(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Pending Work Reminders",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Reminds you periodically about pending works until marked as finished"
            }
            nm.createNotificationChannel(ch)
        }
    }

    fun sync(ctx: Context, works: List<Work>, reschedule: Boolean = false) {
        Prefs.init(ctx)
        if (!Prefs.reminderEnabled) {
            cancel(ctx)
            return
        }
        val pending = works.filter { !it.finished }
        val sp = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        if (pending.isEmpty()) {
            sp.edit().putInt(KEY_COUNT, 0).putString(KEY_TITLES, "").apply()
            cancel(ctx)
            return
        }
        val preview = pending.take(4).joinToString(", ") { w ->
            if (w.clientName.isNotBlank()) "${w.title} (${w.clientName})" else w.title
        } + if (pending.size > 4) " +${pending.size - 4} more" else ""

        sp.edit().putInt(KEY_COUNT, pending.size).putString(KEY_TITLES, preview).apply()
        ensureChannel(ctx)

        if (reschedule) {
            WorkManager.getInstance(ctx).cancelUniqueWork(WORK_NAME)
        }

        val mins = Prefs.reminderMinutes.coerceAtLeast(15).toLong()
        val request = PeriodicWorkRequestBuilder<PendingWorkReminderWorker>(mins, TimeUnit.MINUTES)
            .setInitialDelay(mins, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
            WORK_NAME,
            if (reschedule) ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE else ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    fun cancel(ctx: Context) {
        WorkManager.getInstance(ctx).cancelUniqueWork(WORK_NAME)
        NotificationManagerCompat.from(ctx).cancel(NOTIFICATION_ID)
    }
}

class PendingWorkReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : Worker(appContext, params) {

    override fun doWork(): Result {
        val ctx = applicationContext
        Prefs.init(ctx)
        if (!Prefs.reminderEnabled) return Result.success()
        if (Firebase.auth.currentUser == null) return Result.success()
        if (!WorkReminderScheduler.hasNotificationPermission(ctx)) return Result.success()

        val sp = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val count = sp.getInt(KEY_COUNT, 0)
        val titles = sp.getString(KEY_TITLES, "").orEmpty()
        if (count <= 0) return Result.success()

        WorkReminderScheduler.ensureChannel(ctx)

        val openApp = PendingIntent.getActivity(
            ctx,
            0,
            Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = if (count == 1) "1 pending work reminder" else "$count pending works reminder"
        val body = if (titles.isNotBlank()) {
            "Still pending: $titles. Open Nottin and mark as finished when done."
        } else {
            "You have $count pending work${if (count > 1) "s" else ""}. Mark as finished once done."
        }

        val notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()

        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
        ) {
            NotificationManagerCompat.from(ctx).notify(NOTIFICATION_ID, notification)
        }
        return Result.success()
    }
}
