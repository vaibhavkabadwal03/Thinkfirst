package com.neighborly.thinkfirst.feature.dashboard

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.neighborly.thinkfirst.feature.permissions.DevicePermissionHelper
import com.neighborly.thinkfirst.service.DiagnosticLogSharer
import com.neighborly.thinkfirst.service.MonitorServiceController
import kotlinx.coroutines.launch

@Composable
fun DashboardRoute(
    onNavigateToAppSelection: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val requiresAutostart = remember { DevicePermissionHelper.requiresAutostartSetting() }
    var needsBatterySetup by remember {
        mutableStateOf(DevicePermissionHelper.needsBatteryOptimizationSetup(context))
    }
    var batteryBannerDismissed by rememberSaveable { mutableStateOf(false) }

    var hasNotificationPermission by remember {
        mutableStateOf(DevicePermissionHelper.hasNotificationPermission(context))
    }
    var hasPromptedNotification by rememberSaveable { mutableStateOf(false) }
    var notificationBannerDismissed by rememberSaveable { mutableStateOf(false) }
    var isExportingLogs by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {
            hasNotificationPermission = DevicePermissionHelper.hasNotificationPermission(context)
            MonitorServiceController.syncMonitoringState(context)
        },
    )

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        needsBatterySetup = DevicePermissionHelper.needsBatteryOptimizationSetup(context)
        hasNotificationPermission = DevicePermissionHelper.hasNotificationPermission(context)
    }

    LaunchedEffect(Unit) {
        MonitorServiceController.syncMonitoringState(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission && !hasPromptedNotification) {
            hasPromptedNotification = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val showNotificationBanner = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        hasPromptedNotification &&
        !hasNotificationPermission &&
        !notificationBannerDismissed

    DashboardScreen(
        uiState = state,
        onManageAppsClick = onNavigateToAppSelection,
        onLightCooldownChanged = viewModel::onLightCooldownChanged,
        showBatteryOptimizationBanner = needsBatterySetup && !batteryBannerDismissed,
        requiresAutostartSetting = requiresAutostart,
        onFixBatteryOptimizationClick = {
            DevicePermissionHelper.openBatteryOptimizationSettings(context)
        },
        onDismissBatteryBanner = {
            batteryBannerDismissed = true
        },
        showNotificationBanner = showNotificationBanner,
        onAllowNotificationClick = {
            DevicePermissionHelper.openNotificationSettings(context)
        },
        onDismissNotificationBanner = {
            notificationBannerDismissed = true
        },
        isExportingLogs = isExportingLogs,
        onSendLogsClick = {
            if (!isExportingLogs) {
                isExportingLogs = true
                scope.launch {
                    try {
                        DiagnosticLogSharer.shareLogsViaEmail(
                            context = context,
                            monitoredModes = state.restrictedAppModes,
                            lightCooldownSeconds = state.lightCooldownSeconds,
                        )
                    } finally {
                        isExportingLogs = false
                    }
                }
            }
        },
    )
}
