package com.neighborly.thinkfirst.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.SystemClock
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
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
    private var lastInterventionLaunchTime: Long = 0L
    private val serviceScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate
    )
    private var isScreenOffReceiverRegistered = false
    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                Log.d(TAG, "Screen off: clearing active session and foreground state.")
                InterventionBypass.clearSession()
                lastForegroundPackage = null
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "onServiceConnected: launching ThinkFirst")
        instanceRef = WeakReference(this)

        if (!isScreenOffReceiverRegistered) {
            registerReceiver(
                screenOffReceiver,
                IntentFilter(Intent.ACTION_SCREEN_OFF)
            )
            isScreenOffReceiverRegistered = true
        }

        serviceScope.launch {
            observeSelectedApps()
                .distinctUntilChanged()
                .collectLatest { packages ->
                    selectedPackages = packages

                    Log.d(TAG, "Selected packages: $packages")

                    // Re-check current foreground app in case it opened before
                    // DataStore finished its initial load after service connect.
                    val foreground = lastForegroundPackage
                    if (
                        foreground != null &&
                        foreground in selectedPackages &&
                        !InterventionBypass.isSessionAllowed(foreground) &&
                        !InterventionBypass.isInterventionVisible
                    ) {
                        Log.d(TAG, "Cold-start re-check triggered intervention for: $foreground")
                        openInterventionActivity(foreground)
                    }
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

        // Re-evaluate foreground package when an intervention was dismissed
        // without opening the app or when returning from ThinkFirst.
        if (InterventionBypass.consumeForegroundReset()) {
            lastForegroundPackage = null
        }

        if (packageName in selectedPackages) {
            if (InterventionBypass.isSessionAllowed(packageName)) {
                Log.d(TAG, "Active session valid for: $packageName. Skipping intervention.")
                InterventionBypass.markAllowedAppEntered()
                lastForegroundPackage = packageName
                return
            }

            val isSamePackage = (packageName == lastForegroundPackage)
            val isInterventionVisible = InterventionBypass.isInterventionVisible
            val now = SystemClock.uptimeMillis()
            val timeSinceLastLaunch = now - lastInterventionLaunchTime

            if (!isSamePackage || (!isInterventionVisible && timeSinceLastLaunch > 300)) {
                Log.d(
                    TAG,
                    "SELECTED APP DETECTED: $packageName (isSamePackage=$isSamePackage, isInterventionVisible=$isInterventionVisible, timeSinceLastLaunch=${timeSinceLastLaunch}ms)"
                )
                lastForegroundPackage = packageName
                openInterventionActivity(
                    packageName = packageName,
                    preserveCountdown = isSamePackage
                )
            } else {
                Log.d(
                    TAG,
                    "Skipping intervention launch for $packageName (isSamePackage=$isSamePackage, isInterventionVisible=$isInterventionVisible, timeSinceLastLaunch=${timeSinceLastLaunch}ms)"
                )
            }
        } else {
            if (InterventionBypass.isWithinOpenHandoff()) {
                Log.d(
                    TAG,
                    "Ignoring transient window during OPEN handoff: $packageName"
                )
                return
            }
            Log.d(TAG, "APP NOT SELECTED: $packageName (clearing session)")
            InterventionBypass.clearSession()
            lastForegroundPackage = packageName
        }
    }

    private fun isLauncherPackage(packageName: String): Boolean {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val defaultLauncher = packageManager.resolveActivity(homeIntent, 0)?.activityInfo?.packageName
        return packageName == defaultLauncher || packageName.contains("launcher", ignoreCase = true)
    }

    private fun isSystemOrOverlayPackage(packageName: String): Boolean {
        // 1. Always treat Home Launcher as a REAL app transition (not an overlay)
        if (isLauncherPackage(packageName)) {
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


    private fun openInterventionActivity(
        packageName: String,
        preserveCountdown: Boolean = false
    ) {
        val appName = runCatching {
            packageManager
                .getApplicationInfo(packageName, 0)
                .loadLabel(packageManager)
                .toString()
        }.getOrNull() ?: return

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

            putExtra(
                InterventionActivity.EXTRA_PRESERVE_COUNTDOWN,
                preserveCountdown
            )

            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        Log.d(
            TAG,
            "Launching intervention: appName=$appName, packageName=$packageName, preserveCountdown=$preserveCountdown"
        )
        lastInterventionLaunchTime = SystemClock.uptimeMillis()
        startActivity(intent)
    }

    override fun onInterrupt() {
        Log.d(TAG, "Accessibility service interrupted")
    }

    override fun onDestroy() {
        if (instanceRef?.get() == this) {
            instanceRef = null
        }
        if (isScreenOffReceiverRegistered) {
            runCatching { unregisterReceiver(screenOffReceiver) }
            isScreenOffReceiverRegistered = false
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ThinkFirstAccessibility"
        private var instanceRef: WeakReference<ThinkFirstAccessibilityService>? = null

        fun performHome(): Boolean {
            val service = instanceRef?.get()
            if (service != null) {
                return service.performGlobalAction(GLOBAL_ACTION_HOME)
            }
            return false
        }
    }
}