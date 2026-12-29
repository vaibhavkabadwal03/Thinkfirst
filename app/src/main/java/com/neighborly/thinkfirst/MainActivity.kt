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
import com.neighborly.thinkfirst.feature.permissions.DevicePermissionHelper
import com.neighborly.thinkfirst.service.InterventionBypass
import com.neighborly.thinkfirst.service.MonitorServiceController
import com.neighborly.thinkfirst.ui.theme.ThinkFirstTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var observeSelectedApps: ObserveSelectedAppsUseCase

    private val hasAllPermissions by lazy {
        mutableStateOf(
            DevicePermissionHelper.hasAllRequiredPermissions(this)
        )
    }

    private val initialHasSelectedApps = mutableStateOf<Boolean?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val granted = DevicePermissionHelper.hasAllRequiredPermissions(this)
        Log.d(TAG, "onCreate: hasAllPermissions=$granted")

        MonitorServiceController.syncMonitoringState(this)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
        )

        lifecycleScope.launch {
            initialHasSelectedApps.value = observeSelectedApps().first().isNotEmpty()
        }

        setContent {
            ThinkFirstTheme {
                val permissionsGranted = hasAllPermissions.value
                val hasSelectedApps = initialHasSelectedApps.value

                if (!permissionsGranted && hasSelectedApps == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )
                } else {
                    AppNavGraph(
                        hasAllPermissions = permissionsGranted,
                        initialHasSelectedApps = hasSelectedApps ?: false,
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        InterventionBypass.clearSession()

        val granted = DevicePermissionHelper.hasAllRequiredPermissions(this)
        Log.d(TAG, "onResume: hasAllPermissions=$granted")

        MonitorServiceController.syncMonitoringState(this)

        if (hasAllPermissions.value != granted) {
            if (!granted) {
                lifecycleScope.launch {
                    initialHasSelectedApps.value = observeSelectedApps().first().isNotEmpty()
                    hasAllPermissions.value = false
                }
            } else {
                hasAllPermissions.value = true
            }
        }
    }

    companion object {
        private const val TAG = "ThinkFirstMainActivity"
    }
}
