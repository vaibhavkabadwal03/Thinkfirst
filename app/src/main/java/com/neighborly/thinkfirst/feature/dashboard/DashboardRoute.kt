package com.neighborly.thinkfirst.feature.dashboard

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.neighborly.thinkfirst.feature.permissions.DevicePermissionHelper
import com.neighborly.thinkfirst.service.MonitorServiceController

@Composable
fun DashboardRoute(
    onNavigateToAppSelection: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val isXiaomi = remember { DevicePermissionHelper.isXiaomiDevice() }
    var needsBatterySetup by remember {
        mutableStateOf(DevicePermissionHelper.needsBatteryOptimizationSetup(context))
    }
    var batteryBannerDismissed by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {
            MonitorServiceController.syncMonitoringState(context)
        },
    )

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        needsBatterySetup = DevicePermissionHelper.needsBatteryOptimizationSetup(context)
    }

    LaunchedEffect(Unit) {
        MonitorServiceController.syncMonitoringState(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasNotifPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasNotifPermission) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    DashboardScreen(
        uiState = state,
        onManageAppsClick = onNavigateToAppSelection,
        showBatteryOptimizationBanner = needsBatterySetup && !batteryBannerDismissed,
        isXiaomiDevice = isXiaomi,
        onFixBatteryOptimizationClick = {
            DevicePermissionHelper.openBatteryOptimizationSettings(context)
        },
        onDismissBatteryBanner = {
            batteryBannerDismissed = true
        },
    )
}
