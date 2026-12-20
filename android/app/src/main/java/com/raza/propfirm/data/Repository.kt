package com.raza.propfirm.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class Repository(private val prefs: Prefs) {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    private fun api() = ApiFactory.create(prefs.baseUrl, prefs.apiKey)

    suspend fun dashboard(): DashboardDto = withContext(Dispatchers.IO) {
        val fresh = api().dashboard()
        prefs.dashboardCache = json.encodeToString(DashboardDto.serializer(), fresh)
        fresh
    }

    fun cachedDashboard(): DashboardDto? = prefs.dashboardCache?.let {
        runCatching { json.decodeFromString(DashboardDto.serializer(), it) }.getOrNull()
    }

    suspend fun firm(slug: String): FirmDetailDto = withContext(Dispatchers.IO) {
        api().firm(slug)
    }

    suspend fun protection(): List<ProtectionDto> = withContext(Dispatchers.IO) { api().protection() }
    suspend fun changes(): List<ChangeDto> = withContext(Dispatchers.IO) { api().changes() }
    suspend fun trustpilot(): List<TrustpilotReportDto> = withContext(Dispatchers.IO) { api().trustpilot() }
    suspend fun community(): List<CommunityDto> = withContext(Dispatchers.IO) { api().community() }
    suspend fun alerts(): List<AlertDto> = withContext(Dispatchers.IO) { api().notifications() }
    suspend fun monitorStatus(): MonitorStatusDto = withContext(Dispatchers.IO) { api().monitorStatus() }
    suspend fun sourceHealth(): List<SourceHealthDto> = withContext(Dispatchers.IO) { api().sourceHealth() }
    suspend fun markRead(id: Int) = withContext(Dispatchers.IO) { api().markRead(id) }
    suspend fun markAllRead() = withContext(Dispatchers.IO) {
        api().notifications().filter { !it.read }.forEach { api().markRead(it.id) }
    }
    suspend fun runMonitor(kind: String): RunResultDto = withContext(Dispatchers.IO) {
        api().runMonitor(kind)
    }
}
