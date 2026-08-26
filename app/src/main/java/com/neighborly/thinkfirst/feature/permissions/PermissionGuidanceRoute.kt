package com.neighborly.thinkfirst.feature.permissions

import android.content.Intent
import androidx.compose.runtime.Composable
import android.provider.Settings
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.neighborly.thinkfirst.domain.usecase.SetAccessibilitySetupPendingUseCase
import com.neighborly.thinkfirst.feature.permissions.components.PermissionGuidance
import kotlinx.coroutines.launch

@Composable
fun PermissionGuidanceRoute(viewModel: PermissionViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    PermissionGuidance(
        onEnableAccessibilityClick = {
            viewModel.markAccessibilitySetupPending()
            scope.launch {
                context.startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                )
            }
        })
}