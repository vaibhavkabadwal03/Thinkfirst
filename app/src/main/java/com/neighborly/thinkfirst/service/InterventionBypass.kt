package com.neighborly.thinkfirst.service

import android.os.SystemClock
import com.neighborly.thinkfirst.domain.model.LightCooldownConfig
import java.util.concurrent.ConcurrentHashMap

/**
 * Tracks approved sessions for both monitoring modes:
 * - **Strict:** allowed only until the user leaves the app or turns off the screen.
 * - **Light:** allowed until the user-selected inactivity duration (default 15 minutes)
 *   has elapsed since the user last used the app.
 */
object InterventionBypass {

    const val DEFAULT_LIGHT_INACTIVITY_TIMEOUT_MS: Long =
        LightCooldownConfig.DEFAULT_COOLDOWN_SECONDS * 1_000L

    @Volatile
    private var lightInactivityTimeoutMs: Long = DEFAULT_LIGHT_INACTIVITY_TIMEOUT_MS

    @Volatile
    private var activeStrictSessionPackage: String? = null

    private val lightLastUsedAtMs = ConcurrentHashMap<String, Long>()

    @Volatile
    internal var clockProvider: () -> Long = { SystemClock.elapsedRealtime() }

    fun setLightInactivityTimeoutMs(timeoutMs: Long) {
        lightInactivityTimeoutMs = timeoutMs.coerceAtLeast(1_000L)
    }

    fun getLightInactivityTimeoutMs(): Long = lightInactivityTimeoutMs

    fun allowSession(packageName: String, isLight: Boolean = false) {
        activeStrictSessionPackage = packageName
        if (isLight) {
            lightLastUsedAtMs[packageName] = clockProvider()
        } else {
            lightLastUsedAtMs.remove(packageName)
        }
    }

    fun isSessionAllowed(packageName: String, isLight: Boolean = false): Boolean {
        if (activeStrictSessionPackage == packageName) {
            if (isLight) {
                lightLastUsedAtMs[packageName] = clockProvider()
            }
            return true
        }
        if (!isLight) {
            return false
        }
        val lastUsedAt = lightLastUsedAtMs[packageName] ?: return false
        val elapsed = clockProvider() - lastUsedAt
        if (elapsed in 0 until lightInactivityTimeoutMs) {
            return true
        }
        lightLastUsedAtMs.remove(packageName)
        return false
    }

    /**
     * Refreshes the last-used timestamp for an already-approved Light app (e.g. while
     * the user is actively using it or at the moment they leave it or turn off the screen).
     */
    fun touchLightActivity(packageName: String) {
        if (lightLastUsedAtMs.containsKey(packageName)) {
            lightLastUsedAtMs[packageName] = clockProvider()
        }
    }

    /**
     * Clears the active Strict foreground session (preserves active Light cooldown timers).
     */
    fun clearSession() {
        activeStrictSessionPackage = null
    }

    fun onScreenOff(currentForegroundPackage: String?) {
        if (currentForegroundPackage != null) {
            touchLightActivity(currentForegroundPackage)
        }
        activeStrictSessionPackage = null
    }

    fun retainOnlyLightPackages(lightPackages: Set<String>) {
        val iterator = lightLastUsedAtMs.keys.iterator()
        while (iterator.hasNext()) {
            val pkg = iterator.next()
            if (pkg !in lightPackages) {
                iterator.remove()
            }
        }
    }

    fun revokeForPackage(packageName: String) {
        if (activeStrictSessionPackage == packageName) {
            activeStrictSessionPackage = null
        }
        lightLastUsedAtMs.remove(packageName)
    }

    internal fun resetForTesting() {
        activeStrictSessionPackage = null
        lightLastUsedAtMs.clear()
        lightInactivityTimeoutMs = DEFAULT_LIGHT_INACTIVITY_TIMEOUT_MS
        clockProvider = { SystemClock.elapsedRealtime() }
    }
}
