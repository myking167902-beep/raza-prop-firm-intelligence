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
import com.raza.propfirm.data.OfflineData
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
    val snapshotAt: String? = null,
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

    /** Rules bundled in the APK, used when no backend server is reachable. */
    private val snapshot = OfflineData.load(app)

    private fun usesDefaultBackend(): Boolean {
        val url = prefs.baseUrl.trim()
        return url.isBlank() || url.contains("10.0.2.2")
    }

    init {
        _state.update {
            it.copy(
                dashboard = repo.cachedDashboard() ?: snapshot?.dashboard,
                alerts = snapshot?.alerts ?: emptyList(),
                snapshotAt = snapshot?.generatedAt,
                loading = true,
            )
        }
        refresh()
    }

    /** Use the rules bundled in the APK. Nothing here is invented. */
    private fun applySnapshot(reason: String) {
        val snap = snapshot
        _state.update {
            it.copy(
                loading = false,
                refreshing = false,
                dashboard = snap?.dashboard ?: it.dashboard,
                alerts = if (snap != null) snap.alerts else it.alerts,
                offline = true,
                snapshotAt = snap?.generatedAt,
                error = if (snap == null) {
                    "No backend and no stored snapshot. Set the backend address in Settings."
                } else reason,
            )
        }
    }

    fun refresh() {
        viewModelScope.launch {
            if (usesDefaultBackend()) {
                applySnapshot(
                    "Offline mode: this phone has no backend address yet, so the app shows the " +
                        "verified rules stored inside it. Add your backend address in Settings for " +
                        "the daily live check."
                )
                return@launch
            }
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

            if (dashboard == null) {
                applySnapshot(
                    "Cannot reach the backend. Showing the verified rules stored inside the app."
                )
                return@launch
            }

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
                    offline = false,
                    error = null,
                    lastSync = System.currentTimeMillis(),
                )
            }
        }
    }

    fun loadFirm(slug: String, force: Boolean = false) {
        if (!force && _state.value.firmDetails.containsKey(slug)) return
        val offlineMode = _state.value.offline || usesDefaultBackend()
        if (offlineMode) {
            val bundled = snapshot?.firms?.get(slug)
            if (bundled != null) {
                _state.update {
                    it.copy(
                        firmDetails = it.firmDetails + (slug to bundled),
                        offline = true,
                        snapshotAt = snapshot.generatedAt,
                    )
                }
                return
            }
        }
        viewModelScope.launch {
            _state.update { it.copy(refreshing = true) }
            runCatching { repo.firm(slug) }
                .onSuccess { detail ->
                    _state.update { s -> s.copy(firmDetails = s.firmDetails + (slug to detail), refreshing = false, error = null) }
                }
                .onFailure { e ->
                    val bundled = snapshot?.firms?.get(slug)
                    _state.update {
                        if (bundled != null) {
                            it.copy(
                                firmDetails = it.firmDetails + (slug to bundled),
                                refreshing = false, offline = true,
                                snapshotAt = snapshot.generatedAt, error = null,
                            )
                        } else {
                            it.copy(
                                refreshing = false,
                                error = "Firm data not available: ${e.message ?: "network error"}"
                            )
                        }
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
