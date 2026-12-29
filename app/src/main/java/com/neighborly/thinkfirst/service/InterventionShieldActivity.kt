package com.neighborly.thinkfirst.service

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowInsetsController
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import com.neighborly.thinkfirst.R
import java.lang.ref.WeakReference

/**
 * Lightweight, dark, recents-excluded backing Activity launched silently beneath
 * [InterventionOverlayController] when background activity launch is permitted.
 *
 * Serves two purposes:
 * 1. Gives WindowManager a dark full-screen Activity owner so both the status bar
 *    and 3-button navigation bar render with crisp light icons on a black bar
 *    instead of inheriting a light restricted app's white bar/dark icons.
 * 2. Transitions the restricted app underneath into `ACTIVITY_PAUSED`, so if the
 *    user opens Recents and returns to the restricted app (or presses Back),
 *    Android reliably emits a fresh `ACTIVITY_RESUMED` and ThinkFirst re-triggers.
 *
 * On OEMs that restrict background activity launches (e.g. Xiaomi HyperOS),
 * [launch] silently no-ops and [InterventionOverlayController] continues to block
 * the restricted app independently.
 */
class InterventionShieldActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK),
        )
        setContentView(createShieldView())
        suppressTransitions()
        activeInstance = WeakReference(this)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (!isOverlayActive) {
                        finishSilently()
                    }
                }
            },
        )

        if (!isOverlayActive) {
            finishSilently()
        }
    }

    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        applyDarkSystemBars()
        finishIfReturnedAfterRecents()
    }

    override fun onPause() {
        isActivityResumed = false
        super.onPause()
    }

    override fun onTopResumedActivityChanged(isTopResumedActivity: Boolean) {
        super.onTopResumedActivityChanged(isTopResumedActivity)
        if (isTopResumedActivity) {
            finishIfReturnedAfterRecents()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyDarkSystemBars()
            finishIfReturnedAfterRecents()
        }
    }

    override fun onTouchEvent(event: MotionEvent?): Boolean {
        if (!isOverlayActive) {
            finishSilently()
            return true
        }
        return super.onTouchEvent(event)
    }

    override fun onStop() {
        super.onStop()
        if (!isOverlayActive) {
            finishSilently()
        }
    }

    override fun onDestroy() {
        if (activeInstance?.get() === this) {
            activeInstance = null
        }
        super.onDestroy()
    }

    private fun createShieldView(): FrameLayout {
        val density = resources.displayMetrics.density
        val iconSizePx = (64 * density).toInt()
        val iconView = ImageView(this).apply {
            setImageResource(R.drawable.ic_app_icon)
            alpha = 0.35f
        }
        return FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(
                iconView,
                FrameLayout.LayoutParams(iconSizePx, iconSizePx, Gravity.CENTER),
            )
        }
    }

    private fun applyDarkSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.setSystemBarsAppearance(
                0,
                WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                    WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
            )
        }
    }

    private fun finishIfReturnedAfterRecents() {
        if (isOverlayActive) return
        val elapsedSinceDismiss = SystemClock.elapsedRealtime() - dismissedForRecentsAtMs
        if (dismissedForRecentsAtMs == 0L || elapsedSinceDismiss >= RECENTS_ANIMATION_GUARD_MS) {
            finishSilently()
        }
    }

    private fun finishSilently() {
        if (!isFinishing && !isDestroyed) {
            finishAndRemoveTask()
            suppressTransitions()
        }
    }

    private fun suppressTransitions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    companion object {
        private const val RECENTS_ANIMATION_GUARD_MS = 400L

        @Volatile
        private var isOverlayActive: Boolean = false

        @Volatile
        private var isActivityResumed: Boolean = false

        @Volatile
        private var dismissedForRecentsAtMs: Long = 0L

        @Volatile
        private var activeInstance: WeakReference<InterventionShieldActivity>? = null

        fun isResumed(): Boolean = isActivityResumed

        fun launch(context: Context) {
            isOverlayActive = true
            dismissedForRecentsAtMs = 0L
            val intent = Intent(context, InterventionShieldActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS,
                )
            }
            runCatching { context.startActivity(intent) }
        }

        fun dismissIfShowing(finishActivity: Boolean = true) {
            isOverlayActive = false
            if (finishActivity) {
                dismissedForRecentsAtMs = 0L
                activeInstance?.get()?.finishSilently()
            } else {
                dismissedForRecentsAtMs = SystemClock.elapsedRealtime()
            }
        }
    }
}
