package com.neighborly.thinkfirst.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.neighborly.thinkfirst.MainActivity
import com.neighborly.thinkfirst.domain.usecase.IsAccessibilitySetupPendingUseCase
import com.neighborly.thinkfirst.domain.usecase.ObserveSelectedAppsUseCase
import com.neighborly.thinkfirst.domain.usecase.SetAccessibilitySetupPendingUseCase
import com.neighborly.thinkfirst.feature.intervention.InterventionActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.logging.Handler
import javax.inject.Inject

@AndroidEntryPoint
class ThinkFirstAccessibilityService : AccessibilityService() {

    @Inject
    lateinit var observeSelectedApps: ObserveSelectedAppsUseCase
    @Inject
    lateinit var isAccessibilitySetupPending: IsAccessibilitySetupPendingUseCase
    @Inject
    lateinit var setAccessibilitySetupPending: SetAccessibilitySetupPendingUseCase
    private var selectedPackages: Set<String> = emptySet()
    private var lastForegroundPackage: String? = null
    private var ignoredPackage: String? = null
    private val serviceScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "onServiceConnected: launching ThinkFirst")

        serviceScope.launch {
            observeSelectedApps().collectLatest { packages ->
                selectedPackages = packages

                Log.d(TAG, "Selected packages: $packages")
            }
        }

        serviceScope.launch {

            if (isAccessibilitySetupPending()) {

                Log.d(TAG, "Accessibility setup completed. " + "Returning to ThinkFirst.")

                setAccessibilitySetupPending(false)

                openThinkFirst()
            }
        }
    }

    private fun openThinkFirst() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }

        startActivity(intent)
    }

    /*override fun onAccessibilityEvent(event: AccessibilityEvent?) {

        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }

        val packageName = event.packageName?.toString() ?: return
        Log.d(
            TAG,
            "eventType=${event.eventType}, " +
                    "PACKAGE=${event.packageName}, " +
                    "class=${event.className}"+
                    "LASTFOREGROUNDPACKAGE: $lastForegroundPackage"
        )

        if (packageName == lastForegroundPackage) {
            return
        }
        if (isSystemOrOverlayPackage(packageName)) {
            Log.d(TAG, "Ignored system/overlay package: $packageName")
            return
        }
        lastForegroundPackage = packageName

//        Log.d(TAG, "Foreground app: $packageName, LASTFOREGROUNDPACKAGE: $lastForegroundPackage")

        if (packageName in selectedPackages) {
            if (packageName == InterventionBypass.activeSessionPackage) {
                Log.d(
                    TAG,
                    "Ignoring intervention for: $packageName"
                )
                InterventionBypass.activeSessionPackage = null
                return
            }

            Log.d(TAG, "SELECTED APP DETECTED: $packageName")
            openInterventionActivity(packageName)
        } else {
            Log.d(TAG, "APP NOT SELECTED: $packageName")
        }

        // We'll connect the selected-app check here.
    }*/

    private val handler = android.os.Handler(Looper.getMainLooper())
    private var sessionResetRunnable: Runnable? = null

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {

        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }

        val packageName = event.packageName?.toString() ?: return

        // 1. Ignore self app (ThinkFirst) & Intervention Activity
        if (packageName == applicationContext.packageName) {
            return
        }

        // 2. Ignore overlays & keyboards
        if (isSystemOrOverlayPackage(packageName)) {
            Log.d(TAG, "Ignored system/overlay package: $packageName")
            return
        }

        if (packageName == lastForegroundPackage) {
            return
        }
        lastForegroundPackage = packageName

        Log.d(TAG, "Foreground app: $packageName")

        if (packageName in selectedPackages) {
            // App switch / reopen hua -> Pending exit timer cancel kar do
            sessionResetRunnable?.let { handler.removeCallbacks(it) }

            if (packageName == InterventionBypass.activeSessionPackage) {
                Log.d(TAG, "Active session valid for: $packageName. Skipping intervention.")
                return
            }

            Log.d(TAG, "SELECTED APP DETECTED: $packageName")
            openInterventionActivity(packageName)
        } else {
            Log.d(TAG, "APP NOT SELECTED: $packageName")

            // Instant reset karne ke bajaye 500ms debounce delay do
            if (InterventionBypass.activeSessionPackage != null) {
                sessionResetRunnable?.let { handler.removeCallbacks(it) }

                sessionResetRunnable = Runnable {
                    Log.d(TAG, "Debounce elapsed. Resetting active session.")
                    InterventionBypass.activeSessionPackage = null
                }

                handler.postDelayed(sessionResetRunnable!!, 500) // 500ms grace period
            }
        }
    }

    private fun isSystemOrOverlayPackage(packageName: String): Boolean {
        // 1. Always treat Home Launcher as a REAL app transition (not an overlay)
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val defaultLauncher = packageManager.resolveActivity(homeIntent, 0)?.activityInfo?.packageName
        if (packageName == defaultLauncher || packageName.contains("launcher", ignoreCase = true)) {
            return false
        }

        // 2. Explicitly catch known System UI overlays & input methods (Keyboards)
        if (packageName == "com.android.systemui" || packageName.contains("inputmethod")) {
            return true
        }

        // 3. Any non-launchable transient window/dialog is considered an overlay
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        return launchIntent == null
    }


    private fun openInterventionActivity(packageName: String) {
        val appName = packageManager
            .getApplicationInfo(packageName, 0)
            .loadLabel(packageManager)
            .toString()

        val intent = Intent(
            this,
            InterventionActivity::class.java
        ).apply {
            putExtra(
                InterventionActivity.EXTRA_APP_NAME,
                appName
            )

            putExtra(
                InterventionActivity.EXTRA_PACKAGE_NAME,
                packageName
            )

            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        Log.d(
            TAG,
            "Launching intervention: appName=$appName, packageName=$packageName"
        )
        startActivity(intent)
    }

    override fun onInterrupt() {
        Log.d(TAG, "Accessibility service interrupted")
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ThinkFirstAccessibility"
    }
}