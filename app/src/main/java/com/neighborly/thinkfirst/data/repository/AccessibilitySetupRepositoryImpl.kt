package com.neighborly.thinkfirst.data.repository

import com.neighborly.thinkfirst.data.datasource.AccessibilitySetupDataSource
import com.neighborly.thinkfirst.domain.repository.AccessibilitySetupRepository
import javax.inject.Inject

class AccessibilitySetupRepositoryImpl @Inject constructor(private val dataSource: AccessibilitySetupDataSource) : AccessibilitySetupRepository {

    override suspend fun setAccessibilitySetupPending(pending: Boolean) {
        dataSource.setAccessibilitySetupPending(pending)
    }

    override suspend fun isAccessibilitySetupPending(): Boolean {
        return dataSource.isAccessibilitySetupPending()
    }
}