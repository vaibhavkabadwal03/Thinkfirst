package com.neighborly.thinkfirst.feature.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.neighborly.thinkfirst.feature.permissions.DevicePermissionHelper

@Composable
fun DashboardRoute(
    onNavigateToAppSelection: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val isXiaomi = remember { DevicePermissionHelper.isXiaomiOrHyperOs() }
    var needsHyperOsBackgroundPopup by remember {
        mutableStateOf(
            isXiaomi && !DevicePermissionHelper.canStartBackgroundActivityOnXiaomi(context)
        )
    }
    var hyperOsCardDismissed by rememberSaveable { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (isXiaomi) {
            needsHyperOsBackgroundPopup =
                !DevicePermissionHelper.canStartBackgroundActivityOnXiaomi(context)
        }
    }

    DashboardScreen(
        uiState = state,
        onManageAppsClick = onNavigateToAppSelection,
        showHyperOsBackgroundBanner = needsHyperOsBackgroundPopup && !hyperOsCardDismissed,
        onFixHyperOsBackgroundClick = {
            DevicePermissionHelper.openXiaomiBackgroundPopupSettings(context)
        },
        onDismissHyperOsBanner = {
            hyperOsCardDismissed = true
        },
    )
}
