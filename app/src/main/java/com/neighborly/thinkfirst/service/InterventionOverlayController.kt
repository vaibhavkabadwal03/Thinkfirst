package com.neighborly.thinkfirst.service

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.ContextThemeWrapper
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.FrameLayout
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.neighborly.thinkfirst.R
import com.neighborly.thinkfirst.data.appIcon.toBitmap
import com.neighborly.thinkfirst.feature.intervention.InterventionScreen
import com.neighborly.thinkfirst.feature.intervention.InterventionUiState
import com.neighborly.thinkfirst.ui.theme.ThinkFirstTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Displays [InterventionScreen] inside a full-screen [WindowManager] overlay
 * (`TYPE_APPLICATION_OVERLAY`), avoiding Activity task races and Xiaomi HyperOS
 * background-activity restrictions.
 */
class InterventionOverlayController(
    private val context: Context,
) {
    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val overlayScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val uiState = MutableStateFlow(InterventionUiState())

    private var rootView: FrameLayout? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var countdownJob: Job? = null
    private var dismissRunnable: Runnable? = null

    @Volatile
    private var activePackageName: String? = null

    @Volatile
    private var isClosing: Boolean = false

    fun isShowing(): Boolean = rootView != null

    fun isShowingFor(packageName: String): Boolean {
        return rootView != null && activePackageName == packageName
    }

    fun show(packageName: String, appName: String) {
        mainHandler.post {
            showOnMain(packageName = packageName, appName = appName)
        }
    }

    fun dismiss() {
        mainHandler.post {
            dismissOnMain()
        }
    }

    fun destroy() {
        dismiss()
        overlayScope.cancel()
    }

    private fun showOnMain(packageName: String, appName: String) {
        if (!Settings.canDrawOverlays(context)) {
            Log.w(TAG, "Overlay permission missing; cannot show intervention for $packageName")
            return
        }

        // Preserve running countdown if already showing for the same package.
        if (rootView != null && activePackageName == packageName && !isClosing) {
            return
        }

        dismissOnMain()

        activePackageName = packageName
        isClosing = false

        uiState.value = InterventionUiState(
            appName = appName,
            countDown = COUNTDOWN_SECONDS,
            isCountdownFinish = false,
            showDecision = false,
            packageName = packageName,
            appIcon = null,
        )

        val owner = OverlayLifecycleOwner()
        owner.onCreate()
        lifecycleOwner = owner

        val themedContext = ContextThemeWrapper(context, R.style.Theme_ThinkFirst)
        val container = OverlayRootFrameLayout(
            context = themedContext,
            onBackPressed = { handleCloseClick() },
        ).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            isFocusable = true
            isFocusableInTouchMode = true
        }

        val composeView = ComposeView(themedContext).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ThinkFirstTheme {
                    val state by uiState.collectAsStateWithLifecycle()
                    InterventionScreen(
                        state = state,
                        onOpenClick = { handleOpenClick() },
                        onCloseClick = { handleCloseClick() },
                    )
                }
            }
        }
        container.addView(
            composeView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )

        val params = createLayoutParams()

        val attached = runCatching {
            windowManager.addView(container, params)
            container.requestFocus()
        }.onFailure { error ->
            Log.e(TAG, "Failed to add intervention overlay for $packageName", error)
            owner.onDestroy()
            lifecycleOwner = null
            activePackageName = null
        }.isSuccess

        if (!attached) return

        rootView = container
        startIconLoadAndCountdown(packageName)
    }

    private fun startIconLoadAndCountdown(packageName: String) {
        countdownJob?.cancel()
        countdownJob = overlayScope.launch {
            launch {
                val iconBitmap = withContext(Dispatchers.IO) {
                    runCatching {
                        context.packageManager
                            .getApplicationIcon(packageName)
                            .toBitmap()
                            .asImageBitmap()
                    }.getOrNull()
                }
                if (activePackageName == packageName && iconBitmap != null) {
                    uiState.update { it.copy(appIcon = iconBitmap) }
                }
            }

            for (seconds in COUNTDOWN_SECONDS downTo 1) {
                uiState.update { it.copy(countDown = seconds) }
                delay(1000L)
            }
            uiState.update {
                it.copy(
                    countDown = 0,
                    isCountdownFinish = true,
                    showDecision = true,
                )
            }
        }
    }

    private fun handleOpenClick() {
        val pkg = activePackageName ?: return
        InterventionBypass.allowSession(pkg)
        dismissOnMain()
    }

    private fun handleCloseClick() {
        if (isClosing) return
        isClosing = true
        InterventionBypass.clearSession()

        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(homeIntent) }

        // Keep overlay up briefly while Home animates in so the restricted app
        // underneath does not flash before Home takes the foreground.
        dismissRunnable?.let { mainHandler.removeCallbacks(it) }
        dismissRunnable = Runnable { dismissOnMain() }
        mainHandler.postDelayed(dismissRunnable!!, CLOSE_DISMISS_DELAY_MS)
    }

    private fun dismissOnMain() {
        dismissRunnable?.let { mainHandler.removeCallbacks(it) }
        dismissRunnable = null
        countdownJob?.cancel()
        countdownJob = null

        val view = rootView
        rootView = null
        activePackageName = null
        isClosing = false

        if (view != null) {
            runCatching { windowManager.removeViewImmediate(view) }
                .onFailure {
                    runCatching { windowManager.removeView(view) }
                }
        }

        lifecycleOwner?.onDestroy()
        lifecycleOwner = null
    }

    private fun createLayoutParams(): WindowManager.LayoutParams {
        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            windowType,
            flags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private class OverlayRootFrameLayout(
        context: Context,
        private val onBackPressed: () -> Unit,
    ) : FrameLayout(context) {

        private var backInvokedCallback: OnBackInvokedCallback? = null

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val callback = OnBackInvokedCallback { onBackPressed() }
                backInvokedCallback = callback
                runCatching {
                    findOnBackInvokedDispatcher()?.registerOnBackInvokedCallback(
                        OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                        callback,
                    )
                }
            }
        }

        override fun onDetachedFromWindow() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                backInvokedCallback?.let { callback ->
                    runCatching {
                        findOnBackInvokedDispatcher()?.unregisterOnBackInvokedCallback(callback)
                    }
                }
                backInvokedCallback = null
            }
            super.onDetachedFromWindow()
        }

        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
            if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                onBackPressed()
                return true
            }
            return super.dispatchKeyEvent(event)
        }
    }

    private class OverlayLifecycleOwner :
        LifecycleOwner,
        SavedStateRegistryOwner,
        ViewModelStoreOwner {

        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateController = SavedStateRegistryController.create(this)
        override val viewModelStore = ViewModelStore()

        override val lifecycle: Lifecycle
            get() = lifecycleRegistry

        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateController.savedStateRegistry

        fun onCreate() {
            savedStateController.performRestore(null)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun onDestroy() {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            viewModelStore.clear()
        }
    }

    companion object {
        private const val TAG = "ThinkFirstOverlay"
        private const val COUNTDOWN_SECONDS = 5
        private const val CLOSE_DISMISS_DELAY_MS = 250L
    }
}
