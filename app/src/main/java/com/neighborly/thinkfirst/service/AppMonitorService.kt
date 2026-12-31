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
import com.neighborly.thinkfirst.domain.model.MonitoringMode
import com.neighborly.thinkfirst.domain.usecase.ObserveAppMonitoringModesUseCase
import com.neighborly.thinkfirst.domain.usecase.ObserveLightCooldownSecondsUseCase
import com.neighborly.thinkfirst.feature.permissions.DevicePermissionHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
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
    lateinit var observeAppMonitoringModes: ObserveAppMonitoringModesUseCase

    @Inject
    lateinit var observeLightCooldownSeconds: ObserveLightCooldownSecondsUseCase

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var usageStatsManager: UsageStatsManager
    private lateinit var powerManager: PowerManager
    private lateinit var keyguardManager: KeyguardManager
    private lateinit var notificationManager: NotificationManager
    private lateinit var overlayController: InterventionOverlayController

    private var monitoredModes: Map<String, MonitoringMode> = emptyMap()
    private var currentForegroundPackage: String? = null
    private var lastQueriedEventTime: Long = 0L
    private var pollingJob: Job? = null
    private var cachedLauncherPackage: String? = null
    private var isScreenReceiverRegistered = false

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    Log.d(TAG, "Screen off: pausing monitor and updating active sessions.")
                    DiagnosticLogger.i(TAG, "SCREEN_OFF: pausing poll loop.")
                    stopPolling()
                    overlayController.dismiss()
                    InterventionBypass.onScreenOff(currentForegroundPackage)
                    currentForegroundPackage = null
                }

                Intent.ACTION_SCREEN_ON,
                Intent.ACTION_USER_PRESENT,
                -> {
                    Log.d(TAG, "Screen active (${intent.action}): resuming monitor.")
                    DiagnosticLogger.i(TAG, "SCREEN_ACTIVE (${intent.action?.substringAfterLast('.')}): resuming poll loop.")
                    lastQueriedEventTime = System.currentTimeMillis() - UNLOCK_LOOKBACK_MS
                    startPollingIfInteractive()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        usageStatsManager = getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager
        powerManager = getSystemService(POWER_SERVICE) as PowerManager
        keyguardManager = getSystemService(KEYGUARD_SERVICE) as KeyguardManager
        notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        overlayController = InterventionOverlayController(
            context = applicationContext,
            onSystemDismissed = { packageName, isRecents ->
                handleOverlaySystemDismissed(packageName, isRecents)
            },
        )

        cachedLauncherPackage = resolveDefaultLauncher()
        createNotificationChannel()
        promoteToForeground(monitoredModes.size)
        _isRunning.value = true

        registerScreenReceiver()
        observeMonitoredModes()
        observeLightCooldown()
        MonitorServiceController.scheduleWatchdog(applicationContext)

        lastQueriedEventTime = System.currentTimeMillis() - INITIAL_LOOKBACK_MS
        startPollingIfInteractive()
        Log.d(TAG, "AppMonitorService created and monitoring started")
        DiagnosticLogger.i(
            TAG,
            "Service onCreate (batteryUnrestricted=${DevicePermissionHelper.isIgnoringBatteryOptimizations(this)}, " +
                "notifEnabled=${DevicePermissionHelper.hasNotificationPermission(this)})",
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!DevicePermissionHelper.hasAllRequiredPermissions(this)) {
            Log.w(TAG, "Required permissions missing; stopping AppMonitorService")
            DiagnosticLogger.w(TAG, "onStartCommand: permissions missing -> stopping service.")
            MonitorServiceController.cancelWatchdog(applicationContext)
            stopSelf()
            return START_NOT_STICKY
        }

        if (intent?.action == ACTION_ENSURE_POLLING) {
            val wasPolling = pollingJob?.isActive == true
            startPollingIfInteractive()
            if (!wasPolling && pollingJob?.isActive == true) {
                DiagnosticLogger.w(TAG, "ACTION_ENSURE_POLLING revived a stalled poll loop.")
            }
            return START_STICKY
        }

        promoteToForeground(monitoredModes.size)
        startPollingIfInteractive()
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        val removedClass = rootIntent?.component?.className
        if (removedClass == InterventionShieldActivity::class.java.name) {
            // Expected when the dark backing shield finishes after an intervention;
            // no watchdog recovery needed.
            return
        }
        if (DevicePermissionHelper.hasAllRequiredPermissions(this)) {
            Log.i(TAG, "Task removed; scheduling immediate monitor recovery.")
            DiagnosticLogger.w(TAG, "onTaskRemoved -> scheduling immediate watchdog recovery.")
            MonitorServiceController.scheduleImmediateRecovery(applicationContext)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        DiagnosticLogger.w(TAG, "Service onDestroy.")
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

    private fun observeMonitoredModes() {
        serviceScope.launch {
            observeAppMonitoringModes()
                .distinctUntilChanged()
                .collectLatest { modes ->
                    monitoredModes = modes
                    val lightPackages = modes
                        .filterValues { it == MonitoringMode.LIGHT }
                        .keys
                    InterventionBypass.retainOnlyLightPackages(lightPackages)

                    val strictCount = modes.values.count { it == MonitoringMode.STRICT }
                    Log.d(TAG, "Monitored app modes updated: count=${modes.size}, light=${lightPackages.size}")
                    DiagnosticLogger.i(TAG, "Config updated: monitored=${modes.size} (strict=$strictCount, light=${lightPackages.size})")
                    updateNotification(modes.size)

                    if (modes.isEmpty()) {
                        if (overlayController.isShowing()) {
                            overlayController.dismiss()
                        }
                        stopPolling()
                    } else {
                        startPollingIfInteractive()
                    }
                }
        }
    }

    private fun observeLightCooldown() {
        serviceScope.launch {
            observeLightCooldownSeconds()
                .distinctUntilChanged()
                .collectLatest { seconds ->
                    val timeoutMs = seconds * 1_000L
                    InterventionBypass.setLightInactivityTimeoutMs(timeoutMs)
                    Log.d(TAG, "Light mode inactivity timeout updated: ${seconds}s")
                    DiagnosticLogger.i(TAG, "Light cooldown updated: ${seconds}s")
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
            ContextCompat.RECEIVER_EXPORTED,
        )
        isScreenReceiverRegistered = true
    }

    private fun startPollingIfInteractive() {
        if (!powerManager.isInteractive) return
        if (monitoredModes.isEmpty()) return
        if (pollingJob?.isActive == true) return

        pollingJob = serviceScope.launch {
            while (isActive) {
                if (powerManager.isInteractive && !keyguardManager.isKeyguardLocked && monitoredModes.isNotEmpty()) {
                    runCatching {
                        pollForegroundApp()
                    }.onFailure { error ->
                        if (error is CancellationException) throw error
                        Log.e(TAG, "Transient error during poll tick; continuing.", error)
                        DiagnosticLogger.e(TAG, "Transient pollForegroundApp error", error)
                    }
                }
                delay(computeNextPollDelayMs())
            }
        }
    }

    private fun computeNextPollDelayMs(): Long {
        val currentPkg = currentForegroundPackage
        if (currentPkg != null) {
            val mode = monitoredModes[currentPkg]
            if (mode != null && mode != MonitoringMode.NONE) {
                val isLight = mode == MonitoringMode.LIGHT
                if (InterventionBypass.isSessionAllowed(currentPkg, isLight = isLight)) {
                    if (isLight) {
                        InterventionBypass.touchLightActivity(currentPkg)
                    }
                    return ACTIVE_SESSION_POLL_INTERVAL_MS
                }
            }
        }
        return IDLE_POLL_INTERVAL_MS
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
            DiagnosticLogger.w(TAG, "Usage Access permission revoked -> stopping service.")
            overlayController.dismiss()
            MonitorServiceController.cancelWatchdog(applicationContext)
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
        val previousPackage = currentForegroundPackage

        if (packageName == applicationContext.packageName) {
            recordLeaveIfLight(previousPackage, packageName)
            InterventionBypass.clearSession()
            if (overlayController.isShowing()) {
                overlayController.dismiss()
            }
            if (previousPackage != packageName) {
                DiagnosticLogger.i(TAG, "FG=THINKFIRST")
            }
            currentForegroundPackage = packageName
            return
        }

        if (isIgnoredSystemPackage(packageName)) {
            return
        }

        if (previousPackage != packageName) {
            recordLeaveIfLight(previousPackage, packageName)
        }

        val mode = monitoredModes[packageName] ?: MonitoringMode.NONE
        if (mode != MonitoringMode.NONE) {
            val isLight = mode == MonitoringMode.LIGHT
            val anonId = DiagnosticLogger.anonymizePackage(packageName)
            if (InterventionBypass.isSessionAllowed(packageName, isLight = isLight)) {
                if (previousPackage != packageName) {
                    DiagnosticLogger.i(TAG, "FG=$anonId (mode=$mode, allowed=true)")
                }
                if (isLight) {
                    // Refresh activity timestamp when returning within the cooldown window
                    InterventionBypass.allowSession(packageName, isLight = true)
                }
                currentForegroundPackage = packageName
                return
            }

            if (!overlayController.isShowingFor(packageName)) {
                currentForegroundPackage = packageName
                val appName = resolveAppLabel(packageName)
                Log.d(TAG, "MONITORED APP ($mode): $packageName -> showing overlay ($appName)")
                DiagnosticLogger.i(TAG, "FG=$anonId (mode=$mode, allowed=false -> showing overlay)")
                overlayController.show(
                    packageName = packageName,
                    appName = appName,
                    isLightMode = isLight,
                )
            } else {
                // Restricted app transitioned to another internal Activity (e.g. splash -> main)
                // while our overlay is active: keep the dark shield behind the overlay without
                // restarting the countdown.
                overlayController.ensureShieldOnTop()
            }
        } else {
            if (currentForegroundPackage != packageName) {
                Log.d(TAG, "APP NOT MONITORED: $packageName (clearing strict session)")
                val label = if (isLauncherPackage(packageName)) "LAUNCHER" else "UNMONITORED_APP"
                DiagnosticLogger.i(TAG, "FG=$label")
            }
            InterventionBypass.clearSession()
            if (overlayController.isShowing()) {
                overlayController.dismiss()
            }
            currentForegroundPackage = packageName
        }
    }

    private fun recordLeaveIfLight(previousPackage: String?, newPackage: String) {
        if (previousPackage != null && previousPackage != newPackage) {
            if (monitoredModes[previousPackage] == MonitoringMode.LIGHT) {
                InterventionBypass.touchLightActivity(previousPackage)
            }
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
        private const val IDLE_POLL_INTERVAL_MS = 450L
        private const val ACTIVE_SESSION_POLL_INTERVAL_MS = 1_500L
        private const val INITIAL_LOOKBACK_MS = 3_000L
        private const val UNLOCK_LOOKBACK_MS = 5_000L
        private const val MAX_EVENT_LOOKBACK_MS = 10_000L

        const val ACTION_ENSURE_POLLING = "com.neighborly.thinkfirst.action.ENSURE_POLLING"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()
    }
}
