package com.neighborly.thinkfirst.domain.usecase

import com.neighborly.thinkfirst.domain.repository.AccessibilitySetupRepository
import javax.inject.Inject

class IsAccessibilitySetupPendingUseCase @Inject constructor(private val accessibilitySetupRepository: AccessibilitySetupRepository) {
    suspend operator fun invoke(): Boolean {
        return accessibilitySetupRepository.isAccessibilitySetupPending()
    }
}