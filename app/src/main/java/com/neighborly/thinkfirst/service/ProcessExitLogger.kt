package com.neighborly.thinkfirst.service

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Queries and formats Android's historical process termination reasons
 * (`ApplicationExitInfo`, API 30+) so background kills (LMK, OEM battery killer,
 * crash, ANR) are recorded with exact OS metadata.
 */
object ProcessExitLogger {

    private const val TAG = "ThinkFirstExitLog"
    private const val STARTUP_LOG_LIMIT = 3
    private const val EXPORT_LOG_LIMIT = 10

    fun logRecentExits(context: Context) {
        val lines = collectExitLines(context, STARTUP_LOG_LIMIT)
        if (lines.isEmpty()) {
            Log.d(TAG, "No previous process exit reasons recorded.")
            return
        }
        lines.forEach { line ->
            Log.i(TAG, line)
            DiagnosticLogger.i(TAG, line)
        }
    }

    fun formatRecentExitsForExport(context: Context): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return "ApplicationExitInfo unavailable (requires Android 11+ / API 30+)."
        }
        val lines = collectExitLines(context, EXPORT_LOG_LIMIT)
        return if (lines.isEmpty()) {
            "No historical process exits recorded."
        } else {
            lines.joinToString(separator = "\n")
        }
    }

    private fun collectExitLines(context: Context, maxEntries: Int): List<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return emptyList()

        return runCatching {
            val activityManager =
                context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                    ?: return emptyList()
            val reasons = activityManager.getHistoricalProcessExitReasons(
                context.packageName,
                0,
                maxEntries,
            )
            val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            reasons.mapIndexed { index, info ->
                val timestamp = formatter.format(Date(info.timestamp))
                "Exit #$index at $timestamp: reason=${reasonToString(info.reason)} " +
                    "status=${info.status} importance=${info.importance} " +
                    "pss=${info.pss}KB rss=${info.rss}KB desc=${info.description.orEmpty()}"
            }
        }.onFailure { error ->
            Log.w(TAG, "Unable to query historical process exit reasons", error)
        }.getOrDefault(emptyList())
    }

    private fun reasonToString(reason: Int): String = when (reason) {
        ApplicationExitInfo.REASON_ANR -> "ANR"
        ApplicationExitInfo.REASON_CRASH -> "CRASH"
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "CRASH_NATIVE"
        ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "DEPENDENCY_DIED"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "EXCESSIVE_RESOURCE_USAGE"
        ApplicationExitInfo.REASON_EXIT_SELF -> "EXIT_SELF"
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "INITIALIZATION_FAILURE"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "LOW_MEMORY"
        ApplicationExitInfo.REASON_OTHER -> "OTHER"
        ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "PERMISSION_CHANGE"
        ApplicationExitInfo.REASON_SIGNALED -> "SIGNALED"
        ApplicationExitInfo.REASON_USER_REQUESTED -> "USER_REQUESTED"
        ApplicationExitInfo.REASON_USER_STOPPED -> "USER_STOPPED"
        else -> "CODE_$reason"
    }
}
