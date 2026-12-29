package com.neighborly.thinkfirst.service

object InterventionBypass {

    @Volatile
    private var activeSessionPackage: String? = null

    fun allowSession(packageName: String) {
        activeSessionPackage = packageName
    }

    fun isSessionAllowed(packageName: String): Boolean {
        return activeSessionPackage == packageName
    }

    fun clearSession() {
        activeSessionPackage = null
    }
}
