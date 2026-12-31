package com.neighborly.thinkfirst.data.repository

import com.neighborly.thinkfirst.data.datasource.PackageManagerDataSource
import com.neighborly.thinkfirst.data.datasource.SelectedAppsDataSource
import com.neighborly.thinkfirst.data.mapper.MyAppMapper
import com.neighborly.thinkfirst.domain.model.InstalledApp
import com.neighborly.thinkfirst.domain.model.MonitoringMode
import com.neighborly.thinkfirst.domain.repository.AppRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject

class AppRepositoryImpl @Inject constructor(
    private val dataSource: PackageManagerDataSource,
    private val mapper: MyAppMapper,
    private val selectedAppsDataSource: SelectedAppsDataSource,
) : AppRepository {
    override suspend fun getInstalledApps(): List<InstalledApp> =
        withContext(Dispatchers.IO) {
            dataSource
                .getLauncherApplications()
                .map(mapper::toInstalledApp)
                .sortedBy {
                    it.appName.lowercase()
                }
        }

    override suspend fun addSelectedApp(packageName: String) {
        selectedAppsDataSource.addSelectedApp(packageName)
    }

    override suspend fun removeSelectedApp(packageName: String) {
        selectedAppsDataSource.removeSelectedApp(packageName)
    }

    override fun observeSelectedApps(): Flow<Set<String>> {
        return selectedAppsDataSource.observeSelectedApps()
    }

    override suspend fun setAppMonitoringMode(packageName: String, mode: MonitoringMode) {
        selectedAppsDataSource.setAppMonitoringMode(packageName, mode)
    }

    override fun observeAppMonitoringModes(): Flow<Map<String, MonitoringMode>> {
        return selectedAppsDataSource.observeAppMonitoringModes()
    }

    override fun observeModeLegendSeen(): Flow<Boolean> {
        return selectedAppsDataSource.observeModeLegendSeen()
    }

    override suspend fun markModeLegendSeen() {
        selectedAppsDataSource.markModeLegendSeen()
    }

    override fun observeLightCooldownSeconds(): Flow<Long> {
        return selectedAppsDataSource.observeLightCooldownSeconds()
    }

    override suspend fun setLightCooldownSeconds(seconds: Long) {
        selectedAppsDataSource.setLightCooldownSeconds(seconds)
    }

    override fun observeLightCooldownPromptSeen(): Flow<Boolean> {
        return selectedAppsDataSource.observeLightCooldownPromptSeen()
    }

    override suspend fun markLightCooldownPromptSeen() {
        selectedAppsDataSource.markLightCooldownPromptSeen()
    }
}
