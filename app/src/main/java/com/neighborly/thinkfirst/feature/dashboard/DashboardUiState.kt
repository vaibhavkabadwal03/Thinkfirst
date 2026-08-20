package com.neighborly.thinkfirst.feature.dashboard

data class DashboardUiState(
    val restrictedPackageNames: Set<String> = emptySet()
) {
    val restrictedAppsCount: Int
        get() = restrictedPackageNames.size

    val monitoringEnabled: Boolean
        get() = restrictedPackageNames.isNotEmpty()
}