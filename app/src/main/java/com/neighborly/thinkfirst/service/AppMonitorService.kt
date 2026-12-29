package com.neighborly.thinkfirst.service

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.neighborly.thinkfirst.MainActivity
import com.neighborly.thinkfirst.R
import com.neighborly.thinkfirst.domain.usecase.ObserveSelectedAppsUseCase
import com.neighborly.thinkfirst.feature.permissions.DevicePermissionHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AppMonitorService : Service() {

    @Inject
    lateinit var observeSelectedApps: ObserveSelectedAppsUseCase

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var usageStatsManager: UsageStatsManager
    private lateinit var powerManager: PowerManager
    private lateinit var keyguardManager: KeyguardManager
    private lateinit var notificationManager: NotificationManager
    private lateinit var overlayController: InterventionOverlayController

    private var selectedPackages: Set<String> = emptySet()
    private var currentForegroundPackage: String? = null
    private var lastQueriedEventTime: Long = 0L
    private var pollingJob: Job? = null
    private var cachedLauncherPackage: String? = null
    private var isScreenReceiverRegistered = false

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    Log.d(TAG, "Screen off: pausing monitor and clearing active session.")
                    stopPolling()
                    overlayController.dismiss()
                    InterventionBypass.clearSession()
                    currentForegroundPackage = null
                }

                Intent.ACTION_SCREEN_ON,
                Intent.ACTION_USER_PRESENT,
                -> {
                    Log.d(TAG, "Screen active (${intent.action}): resuming monitor.")
                    // Look back briefly to catch the app resuming behind keyguard.
                    lastQueriedEventTime = System.currentTimeMillis() - UNLOCK_LOOKBACK_MS
                    startPollingIfInteractive()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        overlayController = InterventionOverlayController(
            context = applicationContext,
            onSystemDismissed = { packageName, isRecents ->
                handleOverlaySystemDismissed(packageName, isRecents)
            },
        )

        cachedLauncherPackage = resolveDefaultLauncher()
        createNotificationChannel()
        promoteToForeground(selectedPackages.size)
        _isRunning.value = true

        registerScreenReceiver()
        observeSelectedPackages()

        lastQueriedEventTime = System.currentTimeMillis() - INITIAL_LOOKBACK_MS
        startPollingIfInteractive()
        Log.d(TAG, "AppMonitorService created and monitoring started")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!DevicePermissionHelper.hasAllRequiredPermissions(this)) {
            Log.w(TAG, "Required permissions missing; stopping AppMonitorService")
            stopSelf()
            return START_NOT_STICKY
        }
        promoteToForeground(selectedPackages.size)
        startPollingIfInteractive()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        _isRunning.value = false
        stopPolling()
        overlayController.destroy()
        if (isScreenReceiverRegistered) {
            runCatching { unregisterReceiver(screenStateReceiver) }
            isScreenReceiverRegistered = false
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun observeSelectedPackages() {
        serviceScope.launch {
            observeSelectedApps()
                .distinctUntilChanged()
                .collectLatest { packages ->
                    selectedPackages = packages
                    Log.d(TAG, "Selected packages updated: $packages")
                    updateNotification(packages.size)
                }
        }
    }

    private fun registerScreenReceiver() {
        if (isScreenReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(
            this,
            screenStateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        isScreenReceiverRegistered = true
    }

    private fun startPollingIfInteractive() {
        if (!powerManager.isInteractive) return
        if (pollingJob?.isActive == true) return

        pollingJob = serviceScope.launch {
            while (isActive) {
                if (powerManager.isInteractive && !keyguardManager.isKeyguardLocked) {
                    pollForegroundApp()
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    private fun handleOverlaySystemDismissed(packageName: String, isRecents: Boolean) {
        InterventionBypass.clearSession()
        currentForegroundPackage = null
        Log.d(TAG, "Overlay dismissed by system navigation (pkg=$packageName, isRecents=$isRecents)")
    }

    private fun pollForegroundApp() {
        if (!DevicePermissionHelper.hasUsageStatsPermission(this)) {
            Log.w(TAG, "Usage stats permission revoked; stopping service")
            overlayController.dismiss()
            stopSelf()
            return
        }

        val now = System.currentTimeMillis()
        val queryStart = maxOf(lastQueriedEventTime, now - MAX_EVENT_LOOKBACK_MS)
        if (queryStart >= now) return

        val usageEvents = runCatching {
            usageStatsManager.queryEvents(queryStart, now)
        }.getOrNull() ?: return

        val shieldClassName = InterventionShieldActivity::class.java.name
        val event = UsageEvents.Event()
        var latestResumedPackage: String? = null
        var latestEventTime = lastQueriedEventTime

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            if (isForegroundResumeEvent(event.eventType)) {
                val pkg = event.packageName
                if (!pkg.isNullOrBlank()) {
                    if (event.timeStamp >= latestEventTime) {
                        latestEventTime = event.timeStamp + 1L
                    }
                    // Ignore our own dark backing shield Activity so it never dismisses
                    // the active intervention overlay.
                    if (pkg == applicationContext.packageName && event.className == shieldClassName) {
                        continue
                    }
                    latestResumedPackage = pkg
                }
            }
        }

        if (latestEventTime > lastQueriedEventTime) {
            lastQueriedEventTime = latestEventTime
        }

        val detectedPackage = latestResumedPackage ?: return
        handleForegroundPackage(detectedPackage)
    }

    private fun handleForegroundPackage(packageName: String) {
        if (packageName == applicationContext.packageName) {
            InterventionBypass.clearSession()
            if (overlayController.isShowing()) {
                overlayController.dismiss()
            }
            currentForegroundPackage = packageName
            return
        }

        if (isIgnoredSystemPackage(packageName)) {
            return
        }

        if (packageName in selectedPackages) {
            if (InterventionBypass.isSessionAllowed(packageName)) {
                currentForegroundPackage = packageName
                return
            }

            if (!overlayController.isShowingFor(packageName)) {
                currentForegroundPackage = packageName
                val appName = resolveAppLabel(packageName)
                Log.d(TAG, "SELECTED APP DETECTED: $packageName -> showing overlay ($appName)")
                overlayController.show(packageName = packageName, appName = appName)
            } else {
                // Restricted app transitioned to another internal Activity (e.g. splash -> main)
                // while our overlay is active: keep the dark shield behind the overlay without
                // restarting the countdown.
                overlayController.ensureShieldOnTop()
            }
        } else {
            if (currentForegroundPackage != packageName) {
                Log.d(TAG, "APP NOT SELECTED: $packageName (clearing session)")
            }
            InterventionBypass.clearSession()
            if (overlayController.isShowing()) {
                overlayController.dismiss()
            }
            currentForegroundPackage = packageName
        }
    }

    private fun isForegroundResumeEvent(eventType: Int): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            eventType == UsageEvents.Event.ACTIVITY_RESUMED
        } else {
            @Suppress("DEPRECATION")
            eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
        }
    }

    private fun isIgnoredSystemPackage(packageName: String): Boolean {
        if (isLauncherPackage(packageName)) {
            return false
        }
        if (
            packageName == "com.android.systemui" ||
            packageName.contains("inputmethod", ignoreCase = true) ||
            packageName.contains("permissioncontroller", ignoreCase = true)
        ) {
            return true
        }
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        return launchIntent == null
    }

    private fun isLauncherPackage(packageName: String): Boolean {
        val defaultLauncher = cachedLauncherPackage ?: resolveDefaultLauncher().also {
            cachedLauncherPackage = it
        }
        return packageName == defaultLauncher ||
            packageName.contains("launcher", ignoreCase = true)
    }

    private fun resolveDefaultLauncher(): String? {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        return packageManager.resolveActivity(homeIntent, 0)?.activityInfo?.packageName
    }

    private fun resolveAppLabel(packageName: String): String {
        return runCatching {
            packageManager
                .getApplicationInfo(packageName, 0)
                .loadLabel(packageManager)
                .toString()
        }.getOrDefault(packageName)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.monitor_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.monitor_channel_desc)
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(selectedCount: Int): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val contentText = if (selectedCount > 0) {
            getString(R.string.monitor_notif_text_count, selectedCount)
        } else {
            getString(R.string.monitor_notif_text_empty)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_app_icon)
            .setContentTitle(getString(R.string.monitor_notif_title))
            .setContentText(contentText)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun promoteToForeground(selectedCount: Int) {
        val notification = buildNotification(selectedCount)
        val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, foregroundType)
    }

    private fun updateNotification(selectedCount: Int) {
        runCatching {
            notificationManager.notify(NOTIFICATION_ID, buildNotification(selectedCount))
        }
    }

    companion object {
        private const val TAG = "ThinkFirstMonitor"
        private const val CHANNEL_ID = "thinkfirst_monitor_channel"
        private const val NOTIFICATION_ID = 1001
        private const val POLL_INTERVAL_MS = 300L
        private const val INITIAL_LOOKBACK_MS = 3_000L
        private const val UNLOCK_LOOKBACK_MS = 5_000L
        private const val MAX_EVENT_LOOKBACK_MS = 10_000L

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()
    }
}
