package com.neighborly.thinkfirst.feature.intervention

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.neighborly.thinkfirst.service.InterventionBypass
import com.neighborly.thinkfirst.service.ThinkFirstAccessibilityService
import com.neighborly.thinkfirst.ui.theme.ThinkFirstTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class InterventionActivity : ComponentActivity() {
    private val viewModel: InterventionViewModel by viewModels()
    private var hasOpenedApp = false
    private var isClosing = false
    private var currentPackageName: String? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val finishFallbackRunnable = Runnable {
        if (isClosing && !isFinishing) {
            finishAndRemoveTask()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    closeIntervention()
                }
            }
        )
        if (savedInstanceState == null) {
            handleIntent(intent)
        } else {
            currentPackageName = viewModel.uiState.value.packageName.ifBlank { null }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.effect.collect { effect ->
                    when (effect) {
                        InterventionEffect.Close -> {
                            closeIntervention()
                        }

                        is InterventionEffect.OpenApp -> {
                            openApp(effect.packageName)
                        }
                    }

                }
            }
        }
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
        setContent {
            ThinkFirstTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                InterventionScreen(
                    state = state,
                    onOpenClick = viewModel::onOpenClick,
                    onCloseClick = viewModel::onCloseClick
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        val newPackageName = intent.getStringExtra(EXTRA_PACKAGE_NAME)
        val preserveCountdown = intent.getBooleanExtra(EXTRA_PRESERVE_COUNTDOWN, false)
        if (
            preserveCountdown &&
            !isClosing &&
            !hasOpenedApp &&
            (newPackageName != null) &&
            (newPackageName == currentPackageName)
        ) {
            // Same restricted app triggered another window event (e.g., splash -> home)
            // without leaving to another app — preserve the running countdown.
            return
        }

        setIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        InterventionBypass.isInterventionVisible = true
    }

    override fun onPause() {
        super.onPause()
        InterventionBypass.isInterventionVisible = false
    }

    override fun onStop() {
        super.onStop()
        mainHandler.removeCallbacks(finishFallbackRunnable)
        if (isClosing) {
            if (!isFinishing) {
                finishAndRemoveTask()
            }
            return
        }
        if (!hasOpenedApp && !isChangingConfigurations) {
            InterventionBypass.clearSession()
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(finishFallbackRunnable)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_PRESERVE_COUNTDOWN = "extra_preserve_countdown"
    }

    private fun handleIntent(intent: Intent) {
        hasOpenedApp = false
        isClosing = false
        mainHandler.removeCallbacks(finishFallbackRunnable)

        val appName = intent.getStringExtra(EXTRA_APP_NAME) ?: return

        val packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: return

        currentPackageName = packageName
        viewModel.startIntervention(
            appName = appName,
            packageName = packageName
        )
    }

    private fun openApp(packageName: String) {
        val launchIntent =
            packageManager.getLaunchIntentForPackage(packageName)

        if (launchIntent != null) {
            hasOpenedApp = true
            InterventionBypass.allowSession(packageName)
            startActivity(launchIntent)
        }
        finishAndRemoveTask()
    }

    private fun closeIntervention() {
        if (isClosing) return
        isClosing = true
        InterventionBypass.clearSession()
        InterventionBypass.markForegroundResetNeeded()

        val wentHome = ThinkFirstAccessibilityService.performHome()
        if (!wentHome) {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            startActivity(homeIntent)
        }
        // Wait for onStop() (once Home takes focus) before finishing so the
        // restricted app underneath is never exposed during the transition.
        mainHandler.postDelayed(finishFallbackRunnable, 1000L)
    }
}

