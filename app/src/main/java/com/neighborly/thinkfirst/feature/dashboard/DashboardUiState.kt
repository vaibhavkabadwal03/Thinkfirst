package com.neighborly.thinkfirst.feature.dashboard

import com.neighborly.thinkfirst.domain.model.LightCooldownConfig
import com.neighborly.thinkfirst.domain.model.MonitoringMode

data class DashboardUiState(
    val restrictedAppModes: Map<String, MonitoringMode> = emptyMap(),
    val isServiceRunning: Boolean = false,
    val lightCooldownSeconds: Long = LightCooldownConfig.DEFAULT_COOLDOWN_SECONDS,
) {
    val restrictedPackageNames: Set<String>
        get() = restrictedAppModes.keys

    val restrictedAppsCount: Int
        get() = restrictedAppModes.size

    val hasLightApps: Boolean
        get() = restrictedAppModes.values.any { it == MonitoringMode.LIGHT }

    val monitoringEnabled: Boolean
        get() = isServiceRunning && restrictedAppModes.isNotEmpty()
}
