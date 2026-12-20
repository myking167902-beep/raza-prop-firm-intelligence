package com.raza.propfirm.work

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.raza.propfirm.MainActivity
import com.raza.propfirm.R
import com.raza.propfirm.RazaApp
import com.raza.propfirm.data.Prefs
import com.raza.propfirm.data.Repository

/**
 * Background alert delivery. Runs every 6 hours with WorkManager, so alerts
 * arrive even when the app is closed, without needing a Firebase project.
 */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        val repo = Repository(prefs)
        val alerts = runCatching { repo.alerts() }.getOrElse { return Result.retry() }
        val lastId = prefs.lastNotifiedId
        val fresh = alerts.filter { it.id > lastId && !it.read }
            .filter { alert ->
                when (alert.kind) {
                    "official_change", "payout_policy", "news_restriction", "risk_limit" -> prefs.notifyOfficial
                    "trustpilot_pattern", "weekly_report" -> prefs.notifyTrustpilot
                    else -> prefs.notifyMonitor
                }
            }
        if (fresh.isEmpty()) {
            alerts.maxOfOrNull { it.id }?.let { prefs.lastNotifiedId = it }
            return Result.success()
        }
        if (ContextCompat.checkSelfPermission(
                applicationContext, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return Result.success()

        val manager = NotificationManagerCompat.from(applicationContext)
        fresh.take(5).forEach { alert ->
            val channel = when (alert.kind) {
                "official_change" -> RazaApp.CHANNEL_OFFICIAL
                "trustpilot_pattern", "weekly_report" -> RazaApp.CHANNEL_COMMUNITY
                else -> RazaApp.CHANNEL_SYSTEM
            }
            val intent = Intent(applicationContext, MainActivity::class.java).apply {
                putExtra("open", "alerts")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                applicationContext, alert.id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = NotificationCompat.Builder(applicationContext, channel)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(alert.title)
                .setContentText(alert.body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(alert.body))
                .setAutoCancel(true)
                .setContentIntent(pending)
                .setPriority(
                    if (alert.severity == "high") NotificationCompat.PRIORITY_HIGH
                    else NotificationCompat.PRIORITY_DEFAULT
                )
                .build()
            runCatching { manager.notify(alert.id, notification) }
        }
        prefs.lastNotifiedId = alerts.maxOfOrNull { it.id } ?: lastId
        return Result.success()
    }
}
