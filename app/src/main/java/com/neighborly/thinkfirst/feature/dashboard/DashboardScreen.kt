package com.neighborly.thinkfirst.feature.dashboard

import androidx.compose.runtime.Composable

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onManageAppsClick: () -> Unit,
    showBatteryOptimizationBanner: Boolean = false,
    isXiaomiDevice: Boolean = false,
    onFixBatteryOptimizationClick: () -> Unit = {},
    onDismissBatteryBanner: () -> Unit = {},
) {
    DashboardContent(
        restrictedApps = uiState,
        onManageAppsClick = onManageAppsClick,
        showBatteryOptimizationBanner = showBatteryOptimizationBanner,
        isXiaomiDevice = isXiaomiDevice,
        onFixBatteryOptimizationClick = onFixBatteryOptimizationClick,
        onDismissBatteryBanner = onDismissBatteryBanner,
    )
}
