package com.neighborly.thinkfirst.service

import android.os.SystemClock

object InterventionBypass {

    private const val OPEN_HANDOFF_MS = 2000L

    @Volatile
    private var activeSessionPackage: String? = null

    @Volatile
    private var allowSessionTimestamp: Long = 0L

    @Volatile
    private var isAwaitingAllowedAppEntry: Boolean = false

    @Volatile
    private var needsForegroundReset: Boolean = false

    @Volatile
    var isInterventionVisible: Boolean = false

    fun allowSession(packageName: String) {
        activeSessionPackage = packageName
        allowSessionTimestamp = SystemClock.uptimeMillis()
        isAwaitingAllowedAppEntry = true
        needsForegroundReset = false
    }

    fun isSessionAllowed(packageName: String): Boolean {
        return activeSessionPackage == packageName
    }

    fun markAllowedAppEntered() {
        isAwaitingAllowedAppEntry = false
    }

    fun isWithinOpenHandoff(): Boolean {
        return (activeSessionPackage != null) &&
            isAwaitingAllowedAppEntry &&
            ((SystemClock.uptimeMillis() - allowSessionTimestamp) < OPEN_HANDOFF_MS)
    }

    fun clearSession() {
        activeSessionPackage = null
        allowSessionTimestamp = 0L
        isAwaitingAllowedAppEntry = false
    }

    fun markForegroundResetNeeded() {
        needsForegroundReset = true
    }

    fun consumeForegroundReset(): Boolean {
        val shouldReset = needsForegroundReset
        needsForegroundReset = false
        return shouldReset
    }
}