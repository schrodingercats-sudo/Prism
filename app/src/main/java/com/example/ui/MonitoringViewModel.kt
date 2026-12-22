package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PrismGraph
import com.example.data.local.MonitoringSampleEntity
import com.example.model.AppPreferences
import com.example.model.AppUsageSnapshot
import com.example.model.AppUsageSortOrder
import com.example.model.SystemSnapshot
import com.example.model.ThemeMode
import com.example.model.WidgetConfig
import com.example.widget.WidgetScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class MonitoringUiState(
    val snapshot: SystemSnapshot? = null,
    val appUsage: AppUsageSnapshot? = null,
    val sortOrder: AppUsageSortOrder = AppUsageSortOrder.RECENTLY_USED,
    val historySamples: List<MonitoringSampleEntity> = emptyList(),
    val appPreferences: AppPreferences = AppPreferences(),
    val widgetConfigs: Map<Int, WidgetConfig> = emptyMap(),
    val isRefreshing: Boolean = false,
    val focusedSection: String? = null
)

class MonitoringViewModel(application: Application) : AndroidViewModel(application) {
    private val graph = PrismGraph.get(application)
    private val repository = graph.metricsRepository
    private val prefsRepo = graph.preferencesRepository

    private val _snapshot = MutableStateFlow<SystemSnapshot?>(null)
    private val _appUsage = MutableStateFlow<AppUsageSnapshot?>(null)
    private val _sortOrder = MutableStateFlow(AppUsageSortOrder.RECENTLY_USED)
    private val _isRefreshing = MutableStateFlow(false)
    private val _focusedSection = MutableStateFlow<String?>(null)

    private var samplingJob: Job? = null

    val uiState: StateFlow<MonitoringUiState> = combine(
        combine(_snapshot, _appUsage, _sortOrder, _isRefreshing, _focusedSection) { snap, usage, sort, refreshing, section ->
            CoreMonitoringData(snap, usage, sort, refreshing, section)
        },
        repository.historySamples,
        prefsRepo.appPreferences,
        prefsRepo.allWidgetConfigs
    ) { core, history, prefs, widgets ->
        MonitoringUiState(
            snapshot = core.snapshot,
            appUsage = core.appUsage,
            sortOrder = core.sortOrder,
            historySamples = history,
            appPreferences = prefs,
            widgetConfigs = widgets,
            isRefreshing = core.isRefreshing,
            focusedSection = core.focusedSection
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MonitoringUiState()
    )

    init {
        refreshNow(persistHistory = true)
        refreshAppUsage()
    }

    fun startForegroundSampling() {
        if (samplingJob?.isActive == true) return
        samplingJob = viewModelScope.launch {
            while (isActive) {
                val intervalSec = uiState.value.appPreferences.dashboardSamplingSeconds.coerceIn(1, 10)
                val snap = repository.captureSnapshot(forceFullRefresh = false, persistHistory = false)
                _snapshot.value = snap
                delay(intervalSec * 1_000L)
            }
        }
    }

    fun stopForegroundSampling() {
        samplingJob?.cancel()
        samplingJob = null
    }

    fun refreshNow(persistHistory: Boolean = true) {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                _snapshot.value = repository.captureSnapshot(
                    forceFullRefresh = true,
                    persistHistory = persistHistory,
                    origin = "manual"
                )
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun refreshAppUsage() {
        viewModelScope.launch {
            _appUsage.value = repository.sampleAppUsage(_sortOrder.value)
        }
    }

    fun setSortOrder(order: AppUsageSortOrder) {
        _sortOrder.value = order
        refreshAppUsage()
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDynamicColor(enabled)
            WidgetScheduler.triggerImmediateRefresh(getApplication())
        }
    }

    fun setDashboardSamplingSeconds(seconds: Int) {
        viewModelScope.launch {
            prefsRepo.setDashboardSamplingSeconds(seconds)
        }
    }

    fun setGlassIntensity(intensity: com.example.model.GlassIntensity) {
        viewModelScope.launch {
            prefsRepo.setGlassIntensity(intensity)
        }
    }

    fun setReducedMotion(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setReducedMotion(enabled)
        }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setHapticFeedback(enabled)
        }
    }

    fun saveWidgetConfigAndRefresh(config: WidgetConfig) {
        viewModelScope.launch {
            if (config.appWidgetId == 0) {
                prefsRepo.saveDefaultWidgetConfig(config)
            } else {
                prefsRepo.saveWidgetConfig(config)
            }
            WidgetScheduler.schedulePeriodicUpdates(getApplication(), config.updateIntervalMinutes)
            WidgetScheduler.triggerImmediateRefresh(getApplication())
        }
    }

    fun refreshAllWidgets() {
        WidgetScheduler.triggerImmediateRefresh(getApplication())
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun setFocusedSection(section: String?) {
        _focusedSection.value = section
    }

    private data class CoreMonitoringData(
        val snapshot: SystemSnapshot?,
        val appUsage: AppUsageSnapshot?,
        val sortOrder: AppUsageSortOrder,
        val isRefreshing: Boolean,
        val focusedSection: String?
    )
}
