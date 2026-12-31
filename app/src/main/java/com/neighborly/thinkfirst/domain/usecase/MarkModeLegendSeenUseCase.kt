package com.neighborly.thinkfirst.domain.usecase

import com.neighborly.thinkfirst.domain.repository.AppRepository
import javax.inject.Inject

class MarkModeLegendSeenUseCase @Inject constructor(
    private val repository: AppRepository,
) {
    suspend operator fun invoke() {
        repository.markModeLegendSeen()
    }
}
