package com.neighborly.thinkfirst.domain.repository

interface AccessibilitySetupRepository {

    suspend fun setAccessibilitySetupPending(pending: Boolean)

    suspend fun isAccessibilitySetupPending(): Boolean
}