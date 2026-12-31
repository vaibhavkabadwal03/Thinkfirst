package com.neighborly.thinkfirst.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

val Context.appDataStore by preferencesDataStore(
    name = "thinkfirst_preferences"
)

object AppPreferencesKeys {
    val SELECTED_APPS = stringSetPreferencesKey("selected_apps")
    val LIGHT_MONITORED_APPS = stringSetPreferencesKey("light_monitored_apps")
    val MODE_LEGEND_SEEN = booleanPreferencesKey("mode_legend_seen")
    val LIGHT_COOLDOWN_SECONDS = longPreferencesKey("light_cooldown_seconds")
    val LIGHT_COOLDOWN_PROMPT_SEEN = booleanPreferencesKey("light_cooldown_prompt_seen")
}
