package com.neighborly.thinkfirst.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neighborly.thinkfirst.domain.usecase.ObserveSelectedAppsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(observeSelectedApps: ObserveSelectedAppsUseCase) :
    ViewModel() {
    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState = _uiState.asStateFlow()

    init {
        observeSavedSelection(observeSelectedApps)
    }

    private fun observeSavedSelection(observeSelectedAppsUseCase: ObserveSelectedAppsUseCase) {

        viewModelScope.launch {
            observeSelectedAppsUseCase().collect { selectedApps ->
                _uiState.update { state ->
                    state.copy(
                        restrictedPackageNames = selectedApps
                    )
                }
            }
        }
    }
}