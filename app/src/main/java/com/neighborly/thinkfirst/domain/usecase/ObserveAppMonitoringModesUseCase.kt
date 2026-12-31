package com.neighborly.thinkfirst.domain.usecase

import com.neighborly.thinkfirst.domain.model.MonitoringMode
import com.neighborly.thinkfirst.domain.repository.AppRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveAppMonitoringModesUseCase @Inject constructor(
    private val repository: AppRepository,
) {
    operator fun invoke(): Flow<Map<String, MonitoringMode>> {
        return repository.observeAppMonitoringModes()
    }
}
