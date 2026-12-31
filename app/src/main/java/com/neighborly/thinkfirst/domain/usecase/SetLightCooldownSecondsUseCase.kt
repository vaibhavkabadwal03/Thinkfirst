package com.neighborly.thinkfirst.domain.usecase

import com.neighborly.thinkfirst.domain.repository.AppRepository
import javax.inject.Inject

class SetLightCooldownSecondsUseCase @Inject constructor(
    private val repository: AppRepository,
) {
    suspend operator fun invoke(seconds: Long) {
        repository.setLightCooldownSeconds(seconds)
    }
}
