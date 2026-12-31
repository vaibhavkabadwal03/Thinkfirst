package com.neighborly.thinkfirst.data.datasource

import com.neighborly.thinkfirst.domain.model.MonitoringMode
import kotlinx.coroutines.flow.Flow

interface SelectedAppsDataSource {
    suspend fun addSelectedApp(packageName: String)
    suspend fun removeSelectedApp(packageName: String)
    fun observeSelectedApps(): Flow<Set<String>>

    suspend fun setAppMonitoringMode(packageName: String, mode: MonitoringMode)
    fun observeAppMonitoringModes(): Flow<Map<String, MonitoringMode>>

    fun observeModeLegendSeen(): Flow<Boolean>
    suspend fun markModeLegendSeen()

    fun observeLightCooldownSeconds(): Flow<Long>
    suspend fun setLightCooldownSeconds(seconds: Long)

    fun observeLightCooldownPromptSeen(): Flow<Boolean>
    suspend fun markLightCooldownPromptSeen()
}
