package com.neighborly.thinkfirst.feature.permissions

import android.content.Intent
import androidx.compose.runtime.Composable
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
import com.neighborly.thinkfirst.feature.permissions.components.PermissionGuidance

@Composable
fun PermissionGuidanceRoute(
) {
    val context = LocalContext.current

    PermissionGuidance(
        onEnableAccessibilityClick = {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            )
        })
}