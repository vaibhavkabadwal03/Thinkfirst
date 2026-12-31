package com.neighborly.thinkfirst.domain.usecase

import com.neighborly.thinkfirst.domain.repository.AppRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveLightCooldownPromptSeenUseCase @Inject constructor(
    private val repository: AppRepository,
) {
    operator fun invoke(): Flow<Boolean> {
        return repository.observeLightCooldownPromptSeen()
    }
}
