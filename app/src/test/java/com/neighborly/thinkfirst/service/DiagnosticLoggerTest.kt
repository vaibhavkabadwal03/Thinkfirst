package com.neighborly.thinkfirst.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticLoggerTest {

    @Test
    fun anonymizePackage_isDeterministicAndHidesRawPackageName() {
        val whatsapp1 = DiagnosticLogger.anonymizePackage("com.whatsapp")
        val whatsapp2 = DiagnosticLogger.anonymizePackage("com.whatsapp")
        val amazon = DiagnosticLogger.anonymizePackage("in.amazon.mShop.android.shopping")

        assertEquals(whatsapp1, whatsapp2)
        assertNotEquals(whatsapp1, amazon)
        assertTrue(whatsapp1.startsWith("APP_"))
        assertEquals(10, whatsapp1.length)
        assertFalse(whatsapp1.contains("whatsapp", ignoreCase = true))
        assertFalse(amazon.contains("amazon", ignoreCase = true))
    }
}
