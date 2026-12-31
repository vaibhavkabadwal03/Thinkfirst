package com.neighborly.thinkfirst.feature.dashboard

import androidx.compose.runtime.Composable

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onManageAppsClick: () -> Unit,
    onLightCooldownChanged: (Long) -> Unit = {},
    showBatteryOptimizationBanner: Boolean = false,
    requiresAutostartSetting: Boolean = false,
    onFixBatteryOptimizationClick: () -> Unit = {},
    onDismissBatteryBanner: () -> Unit = {},
    showNotificationBanner: Boolean = false,
    onAllowNotificationClick: () -> Unit = {},
    onDismissNotificationBanner: () -> Unit = {},
    isExportingLogs: Boolean = false,
    onSendLogsClick: () -> Unit = {},
) {
    DashboardContent(
        restrictedApps = uiState,
        onManageAppsClick = onManageAppsClick,
        onLightCooldownChanged = onLightCooldownChanged,
        showBatteryOptimizationBanner = showBatteryOptimizationBanner,
        requiresAutostartSetting = requiresAutostartSetting,
        onFixBatteryOptimizationClick = onFixBatteryOptimizationClick,
        onDismissBatteryBanner = onDismissBatteryBanner,
        showNotificationBanner = showNotificationBanner,
        onAllowNotificationClick = onAllowNotificationClick,
        onDismissNotificationBanner = onDismissNotificationBanner,
        isExportingLogs = isExportingLogs,
        onSendLogsClick = onSendLogsClick,
    )
}
