package com.neighborly.thinkfirst.domain.usecase

import com.neighborly.thinkfirst.domain.repository.AccessibilitySetupRepository
import javax.inject.Inject

class SetAccessibilitySetupPendingUseCase @Inject constructor(private val accessibilitySetupRepository: AccessibilitySetupRepository) {
    suspend operator fun invoke(pending: Boolean) {
        accessibilitySetupRepository.setAccessibilitySetupPending(pending)
    }
}