package com.raza.propfirm

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.raza.propfirm.data.Prefs
import java.util.concurrent.TimeUnit

class RazaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        createChannels()
        val prefs = Prefs(this)
        if (prefs.backgroundSync) scheduleSync()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        val official = NotificationChannel(
            CHANNEL_OFFICIAL, "Official rule changes", NotificationManager.IMPORTANCE_HIGH
        ).apply { description = "Changes found on official prop firm documents" }
        val community = NotificationChannel(
            CHANNEL_COMMUNITY, "Trustpilot warnings", NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = "Weekly review intelligence" }
        val system = NotificationChannel(
            CHANNEL_SYSTEM, "Monitoring status", NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Source access and monitoring completion" }
        manager.createNotificationChannels(listOf(official, community, system))
    }

    private fun scheduleSync() {
        val request = PeriodicWorkRequestBuilder<com.raza.propfirm.work.SyncWorker>(6, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            )
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "raza-alert-sync", ExistingPeriodicWorkPolicy.UPDATE, request
        )
    }

    companion object {
        const val CHANNEL_OFFICIAL = "raza_official"
        const val CHANNEL_COMMUNITY = "raza_community"
        const val CHANNEL_SYSTEM = "raza_system"
    }
}
