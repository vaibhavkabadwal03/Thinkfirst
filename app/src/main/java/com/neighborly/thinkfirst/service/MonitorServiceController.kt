package com.neighborly.thinkfirst.service

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.neighborly.thinkfirst.feature.permissions.DevicePermissionHelper

object MonitorServiceController {

    private const val TAG = "ThinkFirstMonitorCtrl"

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
        val intent = Intent(appContext, AppMonitorService::class.java)
        runCatching {
            ContextCompat.startForegroundService(appContext, intent)
        }.onFailure { error ->
            Log.e(TAG, "Failed to start AppMonitorService", error)
        }
    }

    fun stop(context: Context) {
        val appContext = context.applicationContext
        runCatching {
            appContext.stopService(Intent(appContext, AppMonitorService::class.java))
        }
    }
}
