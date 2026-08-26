package com.neighborly.thinkfirst.data.datasource

interface AccessibilitySetupDataSource {

    suspend fun setAccessibilitySetupPending(pending: Boolean)

    suspend fun isAccessibilitySetupPending(): Boolean
}