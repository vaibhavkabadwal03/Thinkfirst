package com.neighborly.thinkfirst

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.neighborly.thinkfirst.core.navigation.AppNavGraph
import com.neighborly.thinkfirst.domain.usecase.ObserveSelectedAppsUseCase
import com.neighborly.thinkfirst.feature.permissions.AccessibilityPermissionChecker
import com.neighborly.thinkfirst.service.InterventionBypass
import com.neighborly.thinkfirst.ui.theme.ThinkFirstTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var observeSelectedApps: ObserveSelectedAppsUseCase

    private val isAccessibilityEnabled by lazy {
        mutableStateOf(
            AccessibilityPermissionChecker.isEnabled(this)
        )
    }

    private val initialHasSelectedApps = mutableStateOf<Boolean?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(
            "ThinkFirstMainActivity",
            "onCreate: accessibility=${AccessibilityPermissionChecker.isEnabled(this)}"
        )
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
        )

        lifecycleScope.launch {
            initialHasSelectedApps.value = observeSelectedApps().first().isNotEmpty()
        }

        setContent {
            ThinkFirstTheme {
                val accessibilityEnabled = isAccessibilityEnabled.value
                val hasSelectedApps = initialHasSelectedApps.value

                if (!accessibilityEnabled && hasSelectedApps == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )
                } else {
                    AppNavGraph(
                        isAccessibilityEnabled = accessibilityEnabled,
                        initialHasSelectedApps = hasSelectedApps ?: false,
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        InterventionBypass.clearSession()
        InterventionBypass.markForegroundResetNeeded()

        val enabled = AccessibilityPermissionChecker.isEnabled(this)
        Log.d(
            "ThinkFirstMainActivity",
            "onResume: accessibility=$enabled"
        )
        if (isAccessibilityEnabled.value != enabled) {
            if (!enabled) {
                lifecycleScope.launch {
                    initialHasSelectedApps.value = observeSelectedApps().first().isNotEmpty()
                    isAccessibilityEnabled.value = false
                }
            } else {
                isAccessibilityEnabled.value = true
            }
        }
    }
}
