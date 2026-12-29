package com.neighborly.thinkfirst.feature.dashboard

import androidx.compose.runtime.Composable

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onManageAppsClick: () -> Unit,
) {
    DashboardContent(
        restrictedApps = uiState,
        onManageAppsClick = onManageAppsClick,
    )
}
