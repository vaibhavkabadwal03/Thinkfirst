package com.neighborly.thinkfirst.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neighborly.thinkfirst.domain.usecase.ObserveSelectedAppsUseCase
import com.neighborly.thinkfirst.service.AppMonitorService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    observeSelectedApps: ObserveSelectedAppsUseCase,
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        observeSelectedApps(),
        AppMonitorService.isRunning,
    ) { selectedApps, isRunning ->
        DashboardUiState(
            restrictedPackageNames = selectedApps,
            isServiceRunning = isRunning,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DashboardUiState(
            isServiceRunning = AppMonitorService.isRunning.value,
        ),
    )
}
