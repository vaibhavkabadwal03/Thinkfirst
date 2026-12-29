package com.neighborly.thinkfirst.feature.dashboard

data class DashboardUiState(
    val restrictedPackageNames: Set<String> = emptySet(),
    val isServiceRunning: Boolean = false,
) {
    val restrictedAppsCount: Int
        get() = restrictedPackageNames.size

    val monitoringEnabled: Boolean
        get() = isServiceRunning && restrictedPackageNames.isNotEmpty()
}
