package com.neighborly.thinkfirst.feature.permissions

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import com.neighborly.thinkfirst.service.ThinkFirstAccessibilityService

object AccessibilityPermissionChecker {

    fun isEnabled(context: Context): Boolean {
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val expectedComponent = ComponentName(
            context,
            ThinkFirstAccessibilityService::class.java
        )

        return enabledServices
            .split(":")
            .any { entry ->
                val parsed = ComponentName.unflattenFromString(entry)
                parsed == expectedComponent ||
                    entry.equals(expectedComponent.flattenToString(), ignoreCase = true) ||
                    entry.equals(expectedComponent.flattenToShortString(), ignoreCase = true)
            }
    }
}