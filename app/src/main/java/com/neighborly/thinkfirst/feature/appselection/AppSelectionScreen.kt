package com.neighborly.thinkfirst.components

import androidx.compose.runtime.Composable
import com.neighborly.thinkfirst.feature.appselection.AppFilter
import com.neighborly.thinkfirst.feature.appselection.AppSelectionContent
import com.neighborly.thinkfirst.feature.appselection.AppSelectionUiState

@Composable
fun AppSelectionScreen(
    uiState: AppSelectionUiState,
    onAppSelectionChanged: (String, Boolean) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onAppFilterChanged: (AppFilter) -> Unit,
    onBackPress: () -> Unit,
) {
    AppSelectionContent(uiState, onAppSelectionChanged,onSearchQueryChanged, onAppFilterChanged,onBackPress)
}