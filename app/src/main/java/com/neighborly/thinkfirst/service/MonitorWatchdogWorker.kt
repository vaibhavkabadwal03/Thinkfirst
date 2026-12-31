package com.neighborly.thinkfirst.service

import android.content.Context
import android.os.PowerManager
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.neighborly.thinkfirst.feature.permissions.DevicePermissionHelper

/**
 * Lightweight self-healing watchdog that ensures [AppMonitorService] stays alive
 * and actively polling if the OS or an OEM memory/battery manager ever kills or
 * freezes it in the background.
 */
class MonitorWatchdogWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        if (!DevicePermissionHelper.hasAllRequiredPermissions(context)) {
            Log.d(TAG, "Required permissions missing; cancelling monitoring watchdog.")
            DiagnosticLogger.w(TAG, "Watchdog tick: permissions missing; cancelling watchdog.")
            MonitorServiceController.cancelWatchdog(context)
            return Result.success()
        }

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isInteractive = powerManager?.isInteractive == true

        if (!AppMonitorService.isRunning.value) {
            Log.i(TAG, "AppMonitorService not running; reviving via watchdog.")
            DiagnosticLogger.w(TAG, "Watchdog tick: service NOT running (interactive=$isInteractive) -> reviving.")
            MonitorServiceController.start(context)
        } else {
            DiagnosticLogger.i(TAG, "Watchdog tick: service alive (interactive=$isInteractive).")
            if (isInteractive) {
                MonitorServiceController.ensurePolling(context)
            }
        }

        return Result.success()
    }

    companion object {
        private const val TAG = "ThinkFirstWatchdog"
        const val PERIODIC_WORK_NAME = "thinkfirst_monitor_watchdog"
        const val IMMEDIATE_RECOVERY_WORK_NAME = "thinkfirst_monitor_immediate_recovery"
    }
}
