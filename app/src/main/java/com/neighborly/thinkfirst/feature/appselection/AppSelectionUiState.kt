package com.neighborly.thinkfirst.feature.appselection

import com.neighborly.thinkfirst.domain.model.InstalledApp
import com.neighborly.thinkfirst.domain.model.LightCooldownConfig
import com.neighborly.thinkfirst.domain.model.MonitoringMode

data class AppSelectionUiState(
    val apps: List<InstalledApp> = emptyList(),
    val appModes: Map<String, MonitoringMode> = emptyMap(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val appFilter: AppFilter = AppFilter.ALL,
    val showModeLegend: Boolean = false,
    val lightCooldownSeconds: Long = LightCooldownConfig.DEFAULT_COOLDOWN_SECONDS,
    val showLightCooldownSheet: Boolean = false,
) {
    val selectedPackages: Set<String>
        get() = appModes.keys
}

enum class AppFilter {
    ALL,
    SELECTED,
}
