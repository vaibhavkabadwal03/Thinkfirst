package com.neighborly.thinkfirst.feature.appselection

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.neighborly.thinkfirst.components.AppSelectionScreen

@Composable
fun AppSelectionRoute(
    onBackPress: () -> Unit,
    isOnboarding: Boolean = false,
    onContinueClick: (() -> Unit)? = null,
    viewModel: AppSelectionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AppSelectionScreen(
        onBackPress = onBackPress,
        uiState = uiState,
        onAppModeChanged = viewModel::onAppModeChanged,
        onSaveLightCooldown = viewModel::onSaveLightCooldown,
        onDismissLightCooldownSheet = viewModel::onDismissLightCooldownSheet,
        onAppFilterChanged = viewModel::onAppFilterChanged,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onDismissModeLegend = viewModel::onDismissModeLegend,
        onToggleModeLegend = viewModel::onToggleModeLegend,
        isOnboarding = isOnboarding,
        onContinueClick = onContinueClick,
    )
}
