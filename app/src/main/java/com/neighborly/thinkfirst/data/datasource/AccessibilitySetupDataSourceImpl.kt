package com.neighborly.thinkfirst.data.datasource

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.neighborly.thinkfirst.data.local.AppPreferencesKeys
import com.neighborly.thinkfirst.data.local.appDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class AccessibilitySetupDataSourceImpl @Inject constructor(@ApplicationContext private val context: Context) : AccessibilitySetupDataSource {
    override suspend fun setAccessibilitySetupPending(pending: Boolean) {
        context.appDataStore.edit { preferences ->
                preferences[AppPreferencesKeys.ACCESSIBILITY_SETUP_PENDING] = pending
        }
    }

    override suspend fun isAccessibilitySetupPending(): Boolean {
        return context.appDataStore.data.first()[
            AppPreferencesKeys.ACCESSIBILITY_SETUP_PENDING
        ] ?: false
    }
}