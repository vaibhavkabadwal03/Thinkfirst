package com.neighborly.thinkfirst.feature.dashboard

import androidx.compose.runtime.Composable

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onManageAppsClick: () -> Unit,
    showHyperOsBackgroundBanner: Boolean = false,
    onFixHyperOsBackgroundClick: () -> Unit = {},
    onDismissHyperOsBanner: () -> Unit = {},
) {
    DashboardContent(
        restrictedApps = uiState,
        onManageAppsClick = onManageAppsClick,
        showHyperOsBackgroundBanner = showHyperOsBackgroundBanner,
        onFixHyperOsBackgroundClick = onFixHyperOsBackgroundClick,
        onDismissHyperOsBanner = onDismissHyperOsBanner,
    )
}
