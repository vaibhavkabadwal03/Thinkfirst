package com.neighborly.thinkfirst.core.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppNavRoute {
    @Serializable
    data object Dashboard : AppNavRoute

    @Serializable
    data class AppSelection(val isOnboarding: Boolean = false) : AppNavRoute

    @Serializable
    data object Permissions : AppNavRoute

    @Serializable
    data object PermissionGuidance : AppNavRoute
}
