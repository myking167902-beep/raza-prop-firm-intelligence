package com.raza.propfirm.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.raza.propfirm.data.AlertDto
import com.raza.propfirm.data.ChangeDto
import com.raza.propfirm.data.CommunityDto
import com.raza.propfirm.data.DashboardDto
import com.raza.propfirm.data.FirmDetailDto
import com.raza.propfirm.data.MonitorStatusDto
import com.raza.propfirm.data.Prefs
import com.raza.propfirm.data.ProtectionDto
import com.raza.propfirm.data.Repository
import com.raza.propfirm.data.SourceHealthDto
import com.raza.propfirm.data.TrustpilotReportDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UiState(
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val dashboard: DashboardDto? = null,
    val protection: List<ProtectionDto> = emptyList(),
    val changes: List<ChangeDto> = emptyList(),
    val trustpilot: List<TrustpilotReportDto> = emptyList(),
    val community: List<CommunityDto> = emptyList(),
    val alerts: List<AlertDto> = emptyList(),
    val monitor: MonitorStatusDto? = null,
    val sources: List<SourceHealthDto> = emptyList(),
    val firmDetails: Map<String, FirmDetailDto> = emptyMap(),
    val error: String? = null,
    val offline: Boolean = false,
    val lastSync: Long? = null,
    val runningJob: String? = null,
    val toast: String? = null,
) {
    val unread: Int get() = alerts.count { !it.read }

    val sphereMode: SphereModeKind
        get() = when {
            runningJob != null -> SphereModeKind.MONITORING
            changes.isNotEmpty() && alerts.any { !it.read && it.severity == "high" } -> SphereModeKind.ALERT
            error != null -> SphereModeKind.ALERT
            lastSync != null -> SphereModeKind.COMPLETE
            else -> SphereModeKind.IDLE
        }
}

enum class SphereModeKind { IDLE, MONITORING, ALERT, COMPLETE }

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val prefs = Prefs(app)
    private val repo = Repository(prefs)
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    init {
        _state.update { it.copy(dashboard = repo.cachedDashboard(), loading = true) }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(refreshing = true, error = null) }
            var failures = 0
            val dashboard = runCatching { repo.dashboard() }
                .onFailure { failures++ }
                .getOrNull() ?: repo.cachedDashboard()

            val protection = runCatching { repo.protection() }.getOrElse { failures++; emptyList() }
            val changes = runCatching { repo.changes() }.getOrElse { failures++; emptyList() }
            val trustpilot = runCatching { repo.trustpilot() }.getOrElse { failures++; emptyList() }
            val community = runCatching { repo.community() }.getOrElse { failures++; emptyList() }
            val alerts = runCatching { repo.alerts() }.getOrElse { failures++; emptyList() }
            val monitor = runCatching { repo.monitorStatus() }.getOrNull()
            val sources = runCatching { repo.sourceHealth() }.getOrElse { emptyList() }

            _state.update {
                it.copy(
                    loading = false,
                    refreshing = false,
                    dashboard = dashboard ?: it.dashboard,
                    protection = protection,
                    changes = changes,
                    trustpilot = trustpilot,
                    community = community,
                    alerts = alerts,
                    monitor = monitor,
                    sources = sources,
                    offline = dashboard == null,
                    error = if (dashboard == null) {
                        "Cannot reach the intelligence backend. Showing the last saved snapshot."
                    } else null,
                    lastSync = if (dashboard == null) it.lastSync else System.currentTimeMillis(),
                )
            }
        }
    }

    fun loadFirm(slug: String, force: Boolean = false) {
        if (!force && _state.value.firmDetails.containsKey(slug)) return
        viewModelScope.launch {
            _state.update { it.copy(refreshing = true) }
            runCatching { repo.firm(slug) }
                .onSuccess { detail ->
                    _state.update { s -> s.copy(firmDetails = s.firmDetails + (slug to detail), refreshing = false, error = null) }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(refreshing = false, error = "Firm data not available: ${e.message ?: "network error"}")
                    }
                }
        }
    }

    fun runMonitor(kind: String) {
        viewModelScope.launch {
            _state.update { it.copy(runningJob = kind, toast = "Monitoring started on the backend…") }
            runCatching { repo.runMonitor(kind) }
                .onSuccess { result ->
                    val message = when (kind) {
                        "official" -> "Official sweep: ${result.checked} checked, ${result.changes} change(s), ${result.failed} access issue(s)."
                        "trustpilot" -> "Trustpilot sweep complete."
                        else -> "Community sweep complete: ${result.stored} report(s)."
                    }
                    _state.update { it.copy(runningJob = null, toast = message) }
                    refresh()
                    loadAllFirms(force = true)
                }
                .onFailure { e ->
                    _state.update { it.copy(runningJob = null, toast = "Monitor run failed: ${e.message}") }
                }
        }
    }

    fun loadAllFirms(force: Boolean = true) {
        _state.value.dashboard?.firms?.forEach { loadFirm(it.slug, force) }
    }

    fun markRead(id: Int) {
        viewModelScope.launch {
            runCatching { repo.markRead(id) }
            _state.update { s -> s.copy(alerts = s.alerts.map { if (it.id == id) it.copy(read = true) else it }) }
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            runCatching { repo.markAllRead() }
            _state.update { s -> s.copy(alerts = s.alerts.map { it.copy(read = true) }) }
        }
    }

    fun saveConnection(baseUrl: String, apiKey: String) {
        prefs.baseUrl = baseUrl
        prefs.apiKey = apiKey
        _state.update { it.copy(toast = "Connection saved. Refreshing…") }
        refresh()
    }

    fun setReduceMotion(value: Boolean) { prefs.reduceMotion = value }
    fun setNotifyOfficial(value: Boolean) { prefs.notifyOfficial = value }
    fun setNotifyTrustpilot(value: Boolean) { prefs.notifyTrustpilot = value }
    fun setNotifyMonitor(value: Boolean) { prefs.notifyMonitor = value }
    fun setBackgroundSync(value: Boolean) { prefs.backgroundSync = value }
    fun clearToast() = _state.update { it.copy(toast = null) }
    fun clearError() = _state.update { it.copy(error = null) }
}
