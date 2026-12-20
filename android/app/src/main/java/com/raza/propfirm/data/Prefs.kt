package com.raza.propfirm.data

import android.content.Context
import androidx.core.content.edit
import com.raza.propfirm.BuildConfig

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("raza_prefs", Context.MODE_PRIVATE)

    var baseUrl: String
        get() = sp.getString("base_url", BuildConfig.DEFAULT_API_BASE) ?: BuildConfig.DEFAULT_API_BASE
        set(value) = sp.edit { putString("base_url", value.trim()) }

    var apiKey: String
        get() = sp.getString("api_key", "") ?: ""
        set(value) = sp.edit { putString("api_key", value.trim()) }

    var reduceMotion: Boolean
        get() = sp.getBoolean("reduce_motion", false)
        set(value) = sp.edit { putBoolean("reduce_motion", value) }

    var notifyOfficial: Boolean
        get() = sp.getBoolean("notify_official", true)
        set(value) = sp.edit { putBoolean("notify_official", value) }

    var notifyTrustpilot: Boolean
        get() = sp.getBoolean("notify_trustpilot", true)
        set(value) = sp.edit { putBoolean("notify_trustpilot", value) }

    var notifyMonitor: Boolean
        get() = sp.getBoolean("notify_monitor", false)
        set(value) = sp.edit { putBoolean("notify_monitor", value) }

    var backgroundSync: Boolean
        get() = sp.getBoolean("background_sync", true)
        set(value) = sp.edit { putBoolean("background_sync", value) }

    var lastNotifiedId: Int
        get() = sp.getInt("last_notified_id", 0)
        set(value) = sp.edit { putInt("last_notified_id", value) }

    var dashboardCache: String?
        get() = sp.getString("cache_dashboard", null)
        set(value) = sp.edit { putString("cache_dashboard", value) }

    var firmCache: String?
        get() = sp.getString("cache_firms", null)
        set(value) = sp.edit { putString("cache_firms", value) }
}
