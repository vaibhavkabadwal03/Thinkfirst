package com.neighborly.thinkfirst.service

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.neighborly.thinkfirst.feature.permissions.DevicePermissionHelper
import java.util.concurrent.TimeUnit

object MonitorServiceController {

    private const val TAG = "ThinkFirstMonitorCtrl"
    private const val WATCHDOG_INTERVAL_MINUTES = 15L
    private const val TASK_REMOVED_RECOVERY_DELAY_SECONDS = 3L

    fun syncMonitoringState(context: Context) {
        val appContext = context.applicationContext
        if (DevicePermissionHelper.hasAllRequiredPermissions(appContext)) {
            start(appContext)
        } else {
            stop(appContext)
        }
    }

    fun start(context: Context) {
        val appContext = context.applicationContext
        if (!DevicePermissionHelper.hasAllRequiredPermissions(appContext)) return
        scheduleWatchdog(appContext)
        val intent = Intent(appContext, AppMonitorService::class.java)
        runCatching {
            ContextCompat.startForegroundService(appContext, intent)
        }.onFailure { error ->
            Log.e(TAG, "Failed to start AppMonitorService", error)
        }
    }

    fun ensurePolling(context: Context) {
        val appContext = context.applicationContext
        if (!DevicePermissionHelper.hasAllRequiredPermissions(appContext)) return
        val intent = Intent(appContext, AppMonitorService::class.java).apply {
            action = AppMonitorService.ACTION_ENSURE_POLLING
        }
        runCatching {
            appContext.startService(intent)
        }.onFailure {
            start(appContext)
        }
    }

    fun stop(context: Context) {
        val appContext = context.applicationContext
        cancelWatchdog(appContext)
        runCatching {
            appContext.stopService(Intent(appContext, AppMonitorService::class.java))
        }
    }

    fun scheduleWatchdog(context: Context) {
        val appContext = context.applicationContext
        val request = PeriodicWorkRequestBuilder<MonitorWatchdogWorker>(
            WATCHDOG_INTERVAL_MINUTES,
            TimeUnit.MINUTES,
        ).build()

        runCatching {
            WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                MonitorWatchdogWorker.PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }.onFailure { error ->
            Log.w(TAG, "Failed to schedule periodic watchdog", error)
        }
    }

    fun scheduleImmediateRecovery(context: Context) {
        val appContext = context.applicationContext
        if (!DevicePermissionHelper.hasAllRequiredPermissions(appContext)) return
        val request = OneTimeWorkRequestBuilder<MonitorWatchdogWorker>()
            .setInitialDelay(TASK_REMOVED_RECOVERY_DELAY_SECONDS, TimeUnit.SECONDS)
            .build()

        runCatching {
            WorkManager.getInstance(appContext).enqueueUniqueWork(
                MonitorWatchdogWorker.IMMEDIATE_RECOVERY_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }.onFailure { error ->
            Log.w(TAG, "Failed to schedule immediate recovery", error)
        }
    }

    fun cancelWatchdog(context: Context) {
        val appContext = context.applicationContext
        runCatching {
            val workManager = WorkManager.getInstance(appContext)
            workManager.cancelUniqueWork(MonitorWatchdogWorker.PERIODIC_WORK_NAME)
            workManager.cancelUniqueWork(MonitorWatchdogWorker.IMMEDIATE_RECOVERY_WORK_NAME)
        }
    }
}
