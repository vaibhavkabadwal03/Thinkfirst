package com.neighborly.thinkfirst.service

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class InterventionBypassTest {

    private var fakeClockMs = 10_000L

    @Before
    fun setUp() {
        InterventionBypass.resetForTesting()
        fakeClockMs = 10_000L
        InterventionBypass.clockProvider = { fakeClockMs }
    }

    @After
    fun tearDown() {
        InterventionBypass.resetForTesting()
    }

    @Test
    fun strictMode_clearsImmediatelyWhenLeavingAppOrScreenOff() {
        val pkg = "com.instagram.android"
        assertFalse(InterventionBypass.isSessionAllowed(pkg, isLight = false))

        InterventionBypass.allowSession(pkg, isLight = false)
        assertTrue(InterventionBypass.isSessionAllowed(pkg, isLight = false))

        InterventionBypass.clearSession()
        assertFalse(InterventionBypass.isSessionAllowed(pkg, isLight = false))

        InterventionBypass.allowSession(pkg, isLight = false)
        InterventionBypass.onScreenOff(pkg)
        assertFalse(InterventionBypass.isSessionAllowed(pkg, isLight = false))
    }

    @Test
    fun lightMode_staysAllowedWithinDefault15MinutesAndExpiresAfter() {
        val pkg = "in.amazon.mShop.android.shopping"
        val timeout = InterventionBypass.DEFAULT_LIGHT_INACTIVITY_TIMEOUT_MS
        InterventionBypass.allowSession(pkg, isLight = true)
        InterventionBypass.clearSession()

        fakeClockMs += timeout - 1_000L
        assertTrue(InterventionBypass.isSessionAllowed(pkg, isLight = true))

        fakeClockMs += 1_000L
        assertFalse(InterventionBypass.isSessionAllowed(pkg, isLight = true))
    }

    @Test
    fun lightMode_respectsUserConfiguredTimeoutChangesDynamically() {
        val pkg = "in.amazon.mShop.android.shopping"
        InterventionBypass.setLightInactivityTimeoutMs(30_000L)
        InterventionBypass.allowSession(pkg, isLight = true)
        InterventionBypass.clearSession()

        fakeClockMs += 29_000L
        assertTrue(InterventionBypass.isSessionAllowed(pkg, isLight = true))

        fakeClockMs += 1_000L
        assertFalse(InterventionBypass.isSessionAllowed(pkg, isLight = true))

        // Switch to 5 minutes and verify shorter/longer window works
        InterventionBypass.setLightInactivityTimeoutMs(5L * 60L * 1_000L)
        InterventionBypass.allowSession(pkg, isLight = true)
        InterventionBypass.clearSession()

        fakeClockMs += 4L * 60L * 1_000L
        assertTrue(InterventionBypass.isSessionAllowed(pkg, isLight = true))

        fakeClockMs += 60L * 1_000L
        assertFalse(InterventionBypass.isSessionAllowed(pkg, isLight = true))
    }

    @Test
    fun lightMode_touchActivityExtendsWindowFromLastUse() {
        val pkg = "in.amazon.mShop.android.shopping"
        val timeout = InterventionBypass.getLightInactivityTimeoutMs()
        val twoThirds = (timeout * 2L) / 3L
        val oneThird = timeout - twoThirds

        InterventionBypass.allowSession(pkg, isLight = true)

        fakeClockMs += twoThirds
        InterventionBypass.touchLightActivity(pkg)
        InterventionBypass.clearSession()

        fakeClockMs += twoThirds
        assertTrue(InterventionBypass.isSessionAllowed(pkg, isLight = true))

        fakeClockMs += oneThird
        assertFalse(InterventionBypass.isSessionAllowed(pkg, isLight = true))
    }

    @Test
    fun lightMode_switchingToStrictOrRevokingImmediatelyBlocksNextOpen() {
        val pkg = "com.google.android.youtube"
        InterventionBypass.allowSession(pkg, isLight = true)
        InterventionBypass.clearSession()
        assertTrue(InterventionBypass.isSessionAllowed(pkg, isLight = true))

        InterventionBypass.retainOnlyLightPackages(emptySet())
        assertFalse(InterventionBypass.isSessionAllowed(pkg, isLight = false))
        assertFalse(InterventionBypass.isSessionAllowed(pkg, isLight = true))

        InterventionBypass.allowSession(pkg, isLight = true)
        InterventionBypass.revokeForPackage(pkg)
        assertFalse(InterventionBypass.isSessionAllowed(pkg, isLight = true))
    }
}
