package com.neighborly.thinkfirst.service

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.neighborly.thinkfirst.domain.model.LightCooldownConfig
import com.neighborly.thinkfirst.domain.model.MonitoringMode
import com.neighborly.thinkfirst.feature.permissions.DevicePermissionHelper
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.PrintWriter
import java.io.StringWriter
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Privacy-first local rolling diagnostic logger.
 *
 * - Keeps 2 rotating files (max 512 KB each) inside private `filesDir/logs/`.
 * - Never logs raw third-party package names: monitored apps are converted to
 *   deterministic anonymous tags (`APP_XXXXXX`), and non-monitored apps are logged
 *   only as `UNMONITORED_APP` / `LAUNCHER` / `THINKFIRST`.
 * - Captures uncaught crashes before delegating to Android's default handler.
 * - Compresses `device_info.txt` + rolling logs into a single `.zip` for manual email export.
 */
object DiagnosticLogger {

    private const val TAG = "ThinkFirstDiag"
    private const val LOG_DIR_NAME = "logs"
    private const val EXPORT_DIR_NAME = "exports"
    private const val PRIMARY_LOG_FILE = "thinkfirst_events.log"
    private const val BACKUP_LOG_FILE = "thinkfirst_events.log.1"
    private const val MAX_LOG_FILE_BYTES = 512L * 1024L

    private val writerExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "thinkfirst-diag-logger").apply { isDaemon = true }
    }

    @Volatile
    private var logDir: File? = null

    @Volatile
    private var isCrashHandlerInstalled: Boolean = false

    fun init(context: Context) {
        val appContext = context.applicationContext
        val dir = File(appContext.filesDir, LOG_DIR_NAME).apply { mkdirs() }
        logDir = dir
        installCrashHandler()
        i(TAG, "Process started (sdk=${Build.VERSION.SDK_INT}, model=${Build.MANUFACTURER} ${Build.MODEL})")
    }

    fun i(tag: String, message: String) {
        enqueueWrite("I", tag, message, null)
    }

    fun w(tag: String, message: String, throwable: Throwable? = null) {
        enqueueWrite("W", tag, message, throwable)
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        enqueueWrite("E", tag, message, throwable)
    }

    /**
     * Converts a monitored package name into a stable anonymous identifier (`APP_XXXXXX`)
     * so timelines are traceable without ever exposing which apps a user installed.
     */
    fun anonymizePackage(packageName: String): String {
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(packageName.toByteArray(Charsets.UTF_8))
            val hex = buildString(6) {
                for (i in 0 until 3) {
                    append(String.format(Locale.US, "%02X", digest[i]))
                }
            }
            "APP_$hex"
        }.getOrDefault("APP_UNKNOWN")
    }

    fun exportCompressedLogs(
        context: Context,
        monitoredModes: Map<String, MonitoringMode>,
        lightCooldownSeconds: Long,
    ): File {
        val appContext = context.applicationContext
        if (logDir == null) {
            init(appContext)
        }

        i(TAG, "User initiated compressed diagnostic log export.")
        flushPendingWrites()

        val exportsDir = File(appContext.cacheDir, EXPORT_DIR_NAME).apply { mkdirs() }
        // Clean previous temporary zip exports so cache does not accumulate.
        exportsDir.listFiles()?.forEach { oldFile ->
            runCatching { oldFile.delete() }
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val zipFile = File(exportsDir, "thinkfirst_logs_$timestamp.zip")
        val deviceSnapshot = buildDeviceInfoSnapshot(
            context = appContext,
            monitoredModes = monitoredModes,
            lightCooldownSeconds = lightCooldownSeconds,
        )

        ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zipOut ->
            zipOut.putNextEntry(ZipEntry("device_info.txt"))
            zipOut.write(deviceSnapshot.toByteArray(Charsets.UTF_8))
            zipOut.closeEntry()

            val currentLogDir = logDir
            if (currentLogDir != null) {
                listOf(BACKUP_LOG_FILE, PRIMARY_LOG_FILE).forEach { fileName ->
                    val file = File(currentLogDir, fileName)
                    if (file.exists() && file.length() > 0L) {
                        zipOut.putNextEntry(ZipEntry(fileName))
                        file.inputStream().use { input -> input.copyTo(zipOut) }
                        zipOut.closeEntry()
                    }
                }
            }
        }

        return zipFile
    }

    internal fun buildDeviceInfoSnapshot(
        context: Context,
        monitoredModes: Map<String, MonitoringMode>,
        lightCooldownSeconds: Long,
    ): String {
        val packageInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
        }.getOrNull()

        val versionName = packageInfo?.versionName ?: "unknown"
        val versionCode = if (packageInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            }
        } else {
            -1L
        }
        val isDebuggable =
            (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

        val strictCount = monitoredModes.values.count { it == MonitoringMode.STRICT }
        val lightCount = monitoredModes.values.count { it == MonitoringMode.LIGHT }
        val generatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date())

        return buildString {
            appendLine("=== ThinkFirst Diagnostic Snapshot ===")
            appendLine("Generated: $generatedAt")
            appendLine()
            appendLine("[App]")
            appendLine("Package: ${context.packageName}")
            appendLine("Version: $versionName ($versionCode)")
            appendLine("BuildType: ${if (isDebuggable) "debug" else "release"}")
            appendLine()
            appendLine("[Device & OS]")
            appendLine("Manufacturer: ${Build.MANUFACTURER}")
            appendLine("Brand: ${Build.BRAND}")
            appendLine("Model: ${Build.MODEL}")
            appendLine("Device: ${Build.DEVICE}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("OS Display: ${Build.DISPLAY}")
            appendLine("Fingerprint: ${Build.FINGERPRINT}")
            appendLine()
            appendLine("[Monitoring & Permissions]")
            appendLine("UsageAccessGranted: ${DevicePermissionHelper.hasUsageStatsPermission(context)}")
            appendLine("OverlayGranted: ${DevicePermissionHelper.hasOverlayPermission(context)}")
            appendLine("NotificationsEnabled: ${DevicePermissionHelper.hasNotificationPermission(context)}")
            appendLine("IgnoringBatteryOptimizations: ${DevicePermissionHelper.isIgnoringBatteryOptimizations(context)}")
            appendLine("AggressiveBatteryOem: ${DevicePermissionHelper.isAggressiveBatteryOem()}")
            appendLine("RequiresAutostartSetting: ${DevicePermissionHelper.requiresAutostartSetting()}")
            appendLine("MonitorServiceRunning: ${AppMonitorService.isRunning.value}")
            appendLine("MonitoredAppsTotal: ${monitoredModes.size} (Strict=$strictCount, Light=$lightCount)")
            appendLine("LightCooldown: ${LightCooldownConfig.formatLong(lightCooldownSeconds)} (${lightCooldownSeconds}s)")
            appendLine()
            appendLine("[Recent OS Process Exit Reasons (ApplicationExitInfo)]")
            appendLine(ProcessExitLogger.formatRecentExitsForExport(context))
        }
    }

    private fun enqueueWrite(level: String, tag: String, message: String, throwable: Throwable?) {
        val dir = logDir ?: return
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
        val line = formatLine(timestamp, level, tag, message, throwable)
        runCatching {
            writerExecutor.execute {
                writeLineInternal(dir, line)
            }
        }
    }

    private fun writeLineInternal(dir: File, line: String) {
        runCatching {
            val primary = File(dir, PRIMARY_LOG_FILE)
            if (primary.exists() && primary.length() >= MAX_LOG_FILE_BYTES) {
                val backup = File(dir, BACKUP_LOG_FILE)
                if (backup.exists()) backup.delete()
                primary.renameTo(backup)
            }
            FileOutputStream(primary, true).use { fos ->
                fos.write(line.toByteArray(Charsets.UTF_8))
            }
        }.onFailure { error ->
            Log.w(TAG, "Failed writing diagnostic log line", error)
        }
    }

    private fun flushPendingWrites() {
        runCatching {
            writerExecutor.submit {}.get(2L, TimeUnit.SECONDS)
        }
    }

    private fun installCrashHandler() {
        if (isCrashHandlerInstalled) return
        isCrashHandlerInstalled = true
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val dir = logDir
            if (dir != null) {
                val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
                val crashLine = formatLine(
                    timestamp = timestamp,
                    level = "E",
                    tag = "UncaughtCrash",
                    message = "FATAL crash on thread '${thread.name}'",
                    throwable = throwable,
                )
                writeLineInternal(dir, crashLine)
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    private fun formatLine(
        timestamp: String,
        level: String,
        tag: String,
        message: String,
        throwable: Throwable?,
    ): String {
        val sb = StringBuilder()
        sb.append(timestamp)
            .append(' ')
            .append(level)
            .append('/')
            .append(tag)
            .append(": ")
            .append(message)
            .append('\n')
        if (throwable != null) {
            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            sb.append(sw.toString())
            if (!sb.endsWith("\n")) {
                sb.append('\n')
            }
        }
        return sb.toString()
    }
}
