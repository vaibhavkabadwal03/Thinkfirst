package com.neighborly.thinkfirst

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.core.view.WindowCompat
import com.neighborly.thinkfirst.core.navigation.AppNavGraph
import com.neighborly.thinkfirst.feature.permissions.AccessibilityPermissionChecker
import com.neighborly.thinkfirst.service.InterventionBypass
import com.neighborly.thinkfirst.ui.theme.ThinkFirstTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val isAccessibilityEnabled by lazy {
        mutableStateOf(
            AccessibilityPermissionChecker.isEnabled(this)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(
            "ThinkFirstMainActivity",
            "onCreate: accessibility=${AccessibilityPermissionChecker.isEnabled(this)}"
        )
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.BLACK,
                android.graphics.Color.BLACK
            )
        )
        WindowCompat.getInsetsController(
            window,
            window.decorView
        ).isAppearanceLightStatusBars = false
        /*isAccessibilityEnabled.value =
            AccessibilityPermissionChecker.isEnabled(this)*/
        setContent {
            ThinkFirstTheme {
                AppNavGraph(
                    isAccessibilityEnabled = isAccessibilityEnabled.value
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        InterventionBypass.clearSession()
        InterventionBypass.markForegroundResetNeeded()

        val enabled =
            AccessibilityPermissionChecker.isEnabled(this)

        /*isAccessibilityEnabled.value =
            AccessibilityPermissionChecker.isEnabled(this)*/
        Log.d(
            "ThinkFirstMainActivity",
            "onResume: accessibility=$enabled"
        )
        if (isAccessibilityEnabled.value != enabled) {
            isAccessibilityEnabled.value = enabled
        }
    }
}