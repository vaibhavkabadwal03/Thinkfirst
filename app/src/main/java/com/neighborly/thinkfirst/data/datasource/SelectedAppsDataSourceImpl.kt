package com.neighborly.thinkfirst.data.datasource

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.neighborly.thinkfirst.data.local.AppPreferencesKeys
import com.neighborly.thinkfirst.data.local.appDataStore
import com.neighborly.thinkfirst.domain.model.LightCooldownConfig
import com.neighborly.thinkfirst.domain.model.MonitoringMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class SelectedAppsDataSourceImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : SelectedAppsDataSource {

    override suspend fun addSelectedApp(packageName: String) {
        setAppMonitoringMode(packageName, MonitoringMode.STRICT)
    }

    override suspend fun removeSelectedApp(packageName: String) {
        setAppMonitoringMode(packageName, MonitoringMode.NONE)
    }

    override fun observeSelectedApps(): Flow<Set<String>> {
        return context.appDataStore.data.map { preferences ->
            preferences[AppPreferencesKeys.SELECTED_APPS] ?: emptySet()
        }
    }

    override suspend fun setAppMonitoringMode(packageName: String, mode: MonitoringMode) {
        context.appDataStore.edit { preferences ->
            val currentApps = preferences[AppPreferencesKeys.SELECTED_APPS] ?: emptySet()
            val currentLight = preferences[AppPreferencesKeys.LIGHT_MONITORED_APPS] ?: emptySet()

            when (mode) {
                MonitoringMode.NONE -> {
                    preferences[AppPreferencesKeys.SELECTED_APPS] = currentApps - packageName
                    preferences[AppPreferencesKeys.LIGHT_MONITORED_APPS] = currentLight - packageName
                }

                MonitoringMode.LIGHT -> {
                    preferences[AppPreferencesKeys.SELECTED_APPS] = currentApps + packageName
                    preferences[AppPreferencesKeys.LIGHT_MONITORED_APPS] = currentLight + packageName
                }

                MonitoringMode.STRICT -> {
                    preferences[AppPreferencesKeys.SELECTED_APPS] = currentApps + packageName
                    preferences[AppPreferencesKeys.LIGHT_MONITORED_APPS] = currentLight - packageName
                }
            }
        }
    }

    override fun observeAppMonitoringModes(): Flow<Map<String, MonitoringMode>> {
        return context.appDataStore.data.map { preferences ->
            val selected = preferences[AppPreferencesKeys.SELECTED_APPS] ?: emptySet()
            val light = preferences[AppPreferencesKeys.LIGHT_MONITORED_APPS] ?: emptySet()
            selected.associateWith { pkg ->
                if (pkg in light) MonitoringMode.LIGHT else MonitoringMode.STRICT
            }
        }
    }

    override fun observeModeLegendSeen(): Flow<Boolean> {
        return context.appDataStore.data.map { preferences ->
            preferences[AppPreferencesKeys.MODE_LEGEND_SEEN] ?: false
        }
    }

    override suspend fun markModeLegendSeen() {
        context.appDataStore.edit { preferences ->
            preferences[AppPreferencesKeys.MODE_LEGEND_SEEN] = true
        }
    }

    override fun observeLightCooldownSeconds(): Flow<Long> {
        return context.appDataStore.data.map { preferences ->
            preferences[AppPreferencesKeys.LIGHT_COOLDOWN_SECONDS]
                ?: LightCooldownConfig.DEFAULT_COOLDOWN_SECONDS
        }
    }

    override suspend fun setLightCooldownSeconds(seconds: Long) {
        context.appDataStore.edit { preferences ->
            preferences[AppPreferencesKeys.LIGHT_COOLDOWN_SECONDS] = seconds.coerceAtLeast(1L)
        }
    }

    override fun observeLightCooldownPromptSeen(): Flow<Boolean> {
        return context.appDataStore.data.map { preferences ->
            preferences[AppPreferencesKeys.LIGHT_COOLDOWN_PROMPT_SEEN] ?: false
        }
    }

    override suspend fun markLightCooldownPromptSeen() {
        context.appDataStore.edit { preferences ->
            preferences[AppPreferencesKeys.LIGHT_COOLDOWN_PROMPT_SEEN] = true
        }
    }
}
