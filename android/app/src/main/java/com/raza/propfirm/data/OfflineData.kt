package com.raza.propfirm.data

import android.content.Context
import kotlinx.serialization.json.Json

/**
 * The APK ships with a snapshot of the last verified official rule text for the
 * five accounts. It is used when no backend server is reachable, so the rules
 * are always visible per firm. The snapshot is not invented: every rule block
 * carries the source URL it was read from.
 */
object OfflineData {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    @Volatile
    private var cached: SnapshotDto? = null

    fun load(context: Context): SnapshotDto? {
        cached?.let { return it }
        val parsed = runCatching {
            context.assets.open("snapshot.json").bufferedReader().use { reader ->
                json.decodeFromString(SnapshotDto.serializer(), reader.readText())
            }
        }.getOrNull()
        cached = parsed
        return parsed
    }
}
