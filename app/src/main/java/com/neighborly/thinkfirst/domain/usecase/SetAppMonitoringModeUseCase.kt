package com.neighborly.thinkfirst.domain.usecase

import com.neighborly.thinkfirst.domain.model.MonitoringMode
import com.neighborly.thinkfirst.domain.repository.AppRepository
import javax.inject.Inject

class SetAppMonitoringModeUseCase @Inject constructor(
    private val repository: AppRepository,
) {
    suspend operator fun invoke(packageName: String, mode: MonitoringMode) {
        repository.setAppMonitoringMode(packageName, mode)
    }
}
