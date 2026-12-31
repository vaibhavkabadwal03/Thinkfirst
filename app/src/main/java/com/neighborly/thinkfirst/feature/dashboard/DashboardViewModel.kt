package com.neighborly.thinkfirst.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neighborly.thinkfirst.domain.usecase.ObserveAppMonitoringModesUseCase
import com.neighborly.thinkfirst.domain.usecase.ObserveLightCooldownSecondsUseCase
import com.neighborly.thinkfirst.domain.usecase.SetLightCooldownSecondsUseCase
import com.neighborly.thinkfirst.service.AppMonitorService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    observeAppMonitoringModes: ObserveAppMonitoringModesUseCase,
    observeLightCooldownSeconds: ObserveLightCooldownSecondsUseCase,
    private val setLightCooldownSeconds: SetLightCooldownSecondsUseCase,
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        observeAppMonitoringModes(),
        AppMonitorService.isRunning,
        observeLightCooldownSeconds(),
    ) { appModes, isRunning, cooldownSeconds ->
        DashboardUiState(
            restrictedAppModes = appModes,
            isServiceRunning = isRunning,
            lightCooldownSeconds = cooldownSeconds,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DashboardUiState(
            isServiceRunning = AppMonitorService.isRunning.value,
        ),
    )

    fun onLightCooldownChanged(seconds: Long) {
        viewModelScope.launch {
            setLightCooldownSeconds(seconds)
        }
    }
}
