package com.neighborly.thinkfirst.feature.appselection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neighborly.thinkfirst.domain.model.InstalledApp
import com.neighborly.thinkfirst.domain.model.MonitoringMode
import com.neighborly.thinkfirst.domain.usecase.GetInstalledAppsUseCase
import com.neighborly.thinkfirst.domain.usecase.MarkLightCooldownPromptSeenUseCase
import com.neighborly.thinkfirst.domain.usecase.MarkModeLegendSeenUseCase
import com.neighborly.thinkfirst.domain.usecase.ObserveAppMonitoringModesUseCase
import com.neighborly.thinkfirst.domain.usecase.ObserveLightCooldownPromptSeenUseCase
import com.neighborly.thinkfirst.domain.usecase.ObserveLightCooldownSecondsUseCase
import com.neighborly.thinkfirst.domain.usecase.ObserveModeLegendSeenUseCase
import com.neighborly.thinkfirst.domain.usecase.SetAppMonitoringModeUseCase
import com.neighborly.thinkfirst.domain.usecase.SetLightCooldownSecondsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppSelectionViewModel @Inject constructor(
    private val getInstalledApps: GetInstalledAppsUseCase,
    private val observeAppMonitoringModes: ObserveAppMonitoringModesUseCase,
    private val setAppMonitoringMode: SetAppMonitoringModeUseCase,
    private val observeModeLegendSeen: ObserveModeLegendSeenUseCase,
    private val markModeLegendSeen: MarkModeLegendSeenUseCase,
    private val observeLightCooldownSeconds: ObserveLightCooldownSecondsUseCase,
    private val setLightCooldownSeconds: SetLightCooldownSecondsUseCase,
    private val observeLightCooldownPromptSeen: ObserveLightCooldownPromptSeenUseCase,
    private val markLightCooldownPromptSeen: MarkLightCooldownPromptSeenUseCase,
) : ViewModel() {

    private var allApps: List<InstalledApp> = emptyList()
    private var lightCooldownPromptSeen: Boolean = false
    private val _uiState = MutableStateFlow(AppSelectionUiState())
    val uiState = _uiState.asStateFlow()

    init {
        observeSavedModes()
        observeSavedCooldown()
        loadFirstTimeFlags()
        loadInstalledApps()
    }

    private fun loadFirstTimeFlags() {
        viewModelScope.launch {
            val legendSeen = observeModeLegendSeen().first()
            if (!legendSeen) {
                _uiState.update { it.copy(showModeLegend = true) }
            }
        }
        viewModelScope.launch {
            lightCooldownPromptSeen = observeLightCooldownPromptSeen().first()
        }
    }

    private fun observeSavedCooldown() {
        viewModelScope.launch {
            observeLightCooldownSeconds().collect { seconds ->
                _uiState.update { it.copy(lightCooldownSeconds = seconds) }
            }
        }
    }

    private fun observeSavedModes() {
        viewModelScope.launch {
            observeAppMonitoringModes().collect { modes ->
                _uiState.update { state ->
                    state.copy(
                        appModes = modes,
                        apps = getFilteredApps(
                            apps = allApps,
                            selectedPackages = modes.keys,
                            filter = state.appFilter,
                            searchQuery = state.searchQuery,
                        ),
                    )
                }
            }
        }
    }

    private fun loadInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            runCatching { getInstalledApps() }.onSuccess { apps ->
                allApps = apps
                _uiState.update { state ->
                    state.copy(
                        apps = getFilteredApps(
                            apps = allApps,
                            selectedPackages = state.selectedPackages,
                            filter = state.appFilter,
                            searchQuery = state.searchQuery,
                        ),
                        isLoading = false,
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = throwable.message,
                    )
                }
            }
        }
    }

    fun onAppModeChanged(
        packageName: String,
        mode: MonitoringMode,
    ) {
        viewModelScope.launch {
            setAppMonitoringMode(packageName, mode)
            if (mode == MonitoringMode.LIGHT && !lightCooldownPromptSeen) {
                lightCooldownPromptSeen = true
                _uiState.update { it.copy(showLightCooldownSheet = true) }
                markLightCooldownPromptSeen()
            }
        }
    }

    fun onSaveLightCooldown(seconds: Long) {
        _uiState.update { it.copy(showLightCooldownSheet = false) }
        viewModelScope.launch {
            setLightCooldownSeconds(seconds)
            markLightCooldownPromptSeen()
        }
    }

    fun onDismissLightCooldownSheet() {
        _uiState.update { it.copy(showLightCooldownSheet = false) }
    }

    fun onDismissModeLegend() {
        _uiState.update { it.copy(showModeLegend = false) }
        viewModelScope.launch {
            markModeLegendSeen()
        }
    }

    fun onToggleModeLegend() {
        _uiState.update { state ->
            val next = !state.showModeLegend
            if (!next) {
                viewModelScope.launch { markModeLegendSeen() }
            }
            state.copy(showModeLegend = next)
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { state ->
            state.copy(
                searchQuery = query,
                apps = getFilteredApps(
                    apps = allApps,
                    selectedPackages = state.selectedPackages,
                    filter = state.appFilter,
                    searchQuery = query,
                ),
            )
        }
    }

    fun onAppFilterChanged(filter: AppFilter) {
        _uiState.update { state ->
            state.copy(
                appFilter = filter,
                apps = getFilteredApps(
                    apps = allApps,
                    selectedPackages = state.selectedPackages,
                    filter = filter,
                    searchQuery = state.searchQuery,
                ),
            )
        }
    }

    private fun getFilteredApps(
        apps: List<InstalledApp>,
        selectedPackages: Set<String>,
        filter: AppFilter,
        searchQuery: String,
    ): List<InstalledApp> {
        val filteredApps = when (filter) {
            AppFilter.ALL -> apps
            AppFilter.SELECTED -> apps.filter { it.packageName in selectedPackages }
        }

        return if (searchQuery.isBlank()) {
            filteredApps
        } else {
            filteredApps.filter { app ->
                app.appName.contains(
                    searchQuery.trim(),
                    ignoreCase = true,
                )
            }
        }
    }
}
