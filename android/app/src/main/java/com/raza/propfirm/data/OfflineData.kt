package com.raza.propfirm.data

import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One bundled snapshot of the current verified rules, changes and alerts. */
@Serializable
data class SnapshotDto(
    @SerialName("generated_at") val generatedAt: String = "",
    val note: String = "",
    val dashboard: DashboardDto = DashboardDto(),
    val firms: Map<String, FirmDetailDto> = emptyMap(),
    val alerts: List<AlertDto> = emptyList(),
)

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
