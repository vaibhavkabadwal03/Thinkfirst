package com.neighborly.thinkfirst.components

import androidx.compose.runtime.Composable
import com.neighborly.thinkfirst.domain.model.MonitoringMode
import com.neighborly.thinkfirst.feature.appselection.AppFilter
import com.neighborly.thinkfirst.feature.appselection.AppSelectionContent
import com.neighborly.thinkfirst.feature.appselection.AppSelectionUiState

@Composable
fun AppSelectionScreen(
    uiState: AppSelectionUiState,
    onAppModeChanged: (String, MonitoringMode) -> Unit,
    onSaveLightCooldown: (Long) -> Unit = {},
    onDismissLightCooldownSheet: () -> Unit = {},
    onSearchQueryChanged: (String) -> Unit,
    onAppFilterChanged: (AppFilter) -> Unit,
    onBackPress: () -> Unit,
    onDismissModeLegend: () -> Unit = {},
    onToggleModeLegend: () -> Unit = {},
    isOnboarding: Boolean = false,
    onContinueClick: (() -> Unit)? = null,
) {
    AppSelectionContent(
        state = uiState,
        onAppModeChanged = onAppModeChanged,
        onSaveLightCooldown = onSaveLightCooldown,
        onDismissLightCooldownSheet = onDismissLightCooldownSheet,
        onSearchQueryChanged = onSearchQueryChanged,
        onAppFilterChanged = onAppFilterChanged,
        onBackPress = onBackPress,
        onDismissModeLegend = onDismissModeLegend,
        onToggleModeLegend = onToggleModeLegend,
        isOnboarding = isOnboarding,
        onContinueClick = onContinueClick,
    )
}
