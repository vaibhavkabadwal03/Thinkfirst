package com.neighborly.thinkfirst.feature.permissions

import androidx.compose.runtime.Composable

@Composable
fun PermissionsRoute(
    onNavigateToGuidance: () -> Unit
) {
    PermissionsScreen(
        onEnableAccessibilityClick = onNavigateToGuidance
    )

}