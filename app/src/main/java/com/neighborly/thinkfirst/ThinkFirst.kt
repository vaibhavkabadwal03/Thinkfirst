package com.neighborly.thinkfirst

import android.app.Application
import com.neighborly.thinkfirst.service.DiagnosticLogger
import com.neighborly.thinkfirst.service.ProcessExitLogger
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class ThinkFirst : Application() {

    override fun onCreate() {
        super.onCreate()
        DiagnosticLogger.init(this)
        ProcessExitLogger.logRecentExits(this)
    }
}
