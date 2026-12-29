package com.neighborly.thinkfirst.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.neighborly.thinkfirst.feature.appselection.AppSelectionRoute
import com.neighborly.thinkfirst.feature.dashboard.DashboardRoute
import com.neighborly.thinkfirst.feature.permissions.PermissionGuidanceRoute
import com.neighborly.thinkfirst.feature.permissions.PermissionsRoute

@Composable
fun AppNavGraph(
    isAccessibilityEnabled: Boolean,
    initialHasSelectedApps: Boolean,
) {
    key(isAccessibilityEnabled) {
        val navController = rememberNavController()
        val startDestination: AppNavRoute = when {
            isAccessibilityEnabled -> AppNavRoute.Dashboard
            initialHasSelectedApps -> AppNavRoute.Permissions
            else -> AppNavRoute.AppSelection(isOnboarding = true)
        }

        NavHost(
            navController = navController,
            startDestination = startDestination,
        ) {
            composable<AppNavRoute.Permissions> {
                PermissionsRoute(
                    onNavigateToGuidance = {
                        navController.navigate(
                            AppNavRoute.PermissionGuidance
                        )
                    }
                )
            }

            composable<AppNavRoute.PermissionGuidance> {
                PermissionGuidanceRoute(
                    onBackPress = {
                        navController.popBackStack()
                    }
                )
            }

            composable<AppNavRoute.Dashboard> {
                DashboardRoute(
                    onNavigateToAppSelection = {
                        navController.navigate(
                            AppNavRoute.AppSelection(isOnboarding = false)
                        )
                    }
                )
            }

            composable<AppNavRoute.AppSelection> { backStackEntry ->
                val route = backStackEntry.toRoute<AppNavRoute.AppSelection>()
                AppSelectionRoute(
                    isOnboarding = route.isOnboarding,
                    onBackPress = {
                        navController.popBackStack()
                    },
                    onContinueClick = if (route.isOnboarding) {
                        {
                            navController.navigate(AppNavRoute.Permissions)
                        }
                    } else {
                        null
                    },
                )
            }
        }
    }
}
