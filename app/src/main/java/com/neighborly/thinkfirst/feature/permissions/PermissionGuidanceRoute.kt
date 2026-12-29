package com.neighborly.thinkfirst.feature.permissions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.neighborly.thinkfirst.feature.permissions.components.PermissionGuidance

@Composable
fun PermissionGuidanceRoute(
    onBackPress: () -> Unit,
    viewModel: PermissionViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val isXiaomiOrHyperOs = remember { DevicePermissionHelper.isXiaomiOrHyperOs() }
    val isHyperOs = remember { DevicePermissionHelper.isHyperOs() }
    val isSideloadedRestricted = remember(context) {
        DevicePermissionHelper.isSideloadedRestricted(context)
    }

    PermissionGuidance(
        isXiaomiOrHyperOs = isXiaomiOrHyperOs,
        isHyperOs = isHyperOs,
        isSideloadedRestricted = isSideloadedRestricted,
        onBackPress = onBackPress,
        onOpenAppInfoClick = {
            DevicePermissionHelper.openAppInfoSettings(context)
        },
        onEnableAccessibilityClick = {
            viewModel.markAccessibilitySetupPending {
                DevicePermissionHelper.openAccessibilitySettings(context)
            }
        },
    )
}
