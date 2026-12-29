package com.neighborly.thinkfirst.feature.permissions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

@Composable
fun PermissionsRoute() {
    val context = LocalContext.current

    var hasUsageAccess by remember {
        mutableStateOf(DevicePermissionHelper.hasUsageStatsPermission(context))
    }
    var hasOverlayAccess by remember {
        mutableStateOf(DevicePermissionHelper.hasOverlayPermission(context))
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasUsageAccess = DevicePermissionHelper.hasUsageStatsPermission(context)
        hasOverlayAccess = DevicePermissionHelper.hasOverlayPermission(context)
    }

    PermissionsScreen(
        hasUsageAccess = hasUsageAccess,
        hasOverlayAccess = hasOverlayAccess,
        onGrantUsageAccessClick = {
            DevicePermissionHelper.openUsageAccessSettings(context)
        },
        onGrantOverlayAccessClick = {
            DevicePermissionHelper.openOverlaySettings(context)
        },
    )
}
