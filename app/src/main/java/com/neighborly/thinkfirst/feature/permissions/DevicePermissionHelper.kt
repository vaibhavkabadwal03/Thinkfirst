package com.neighborly.thinkfirst.feature.permissions

import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import com.neighborly.thinkfirst.service.ThinkFirstAccessibilityService

object DevicePermissionHelper {

    private const val EXTRA_FRAGMENT_ARG_KEY = ":settings:fragment_args_key"
    private const val EXTRA_SHOW_FRAGMENT_ARGS = ":settings:show_fragment_args"
    private const val OP_BACKGROUND_START_ACTIVITY = 10021

    private val TRUSTED_STORE_INSTALLERS = setOf(
        "com.android.vending",
        "com.xiaomi.mipicks",
        "com.sec.android.app.samsungapps",
        "com.amazon.venezia",
    )

    fun isXiaomiOrHyperOs(): Boolean {
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val brand = Build.BRAND.orEmpty()
        val isXiaomiBrand = manufacturer.equals("Xiaomi", ignoreCase = true) ||
            brand.equals("Xiaomi", ignoreCase = true) ||
            brand.equals("Redmi", ignoreCase = true) ||
            brand.equals("POCO", ignoreCase = true)

        return isXiaomiBrand ||
            getSystemProperty("ro.mi.os.version.name").isNotBlank() ||
            getSystemProperty("ro.miui.ui.version.name").isNotBlank()
    }

    fun isHyperOs(): Boolean {
        return getSystemProperty("ro.mi.os.version.name").isNotBlank() ||
            (isXiaomiOrHyperOs() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    }

    /**
     * Android 13+ blocks Accessibility toggles for sideloaded APKs until the user
     * taps "Allow restricted settings" in App Info.
     */
    fun isSideloadedRestricted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return false
        }
        val installerPackage = runCatching {
            context.packageManager
                .getInstallSourceInfo(context.packageName)
                .installingPackageName
        }.getOrNull()

        return installerPackage.isNullOrBlank() || installerPackage !in TRUSTED_STORE_INSTALLERS
    }

    /**
     * On Xiaomi HyperOS / MIUI, launching InterventionActivity from the Accessibility Service
     * can be blocked unless "Display pop-up windows while running in the background" is enabled.
     * Returns true on non-Xiaomi devices or if the check is unavailable.
     */
    fun canStartBackgroundActivityOnXiaomi(context: Context): Boolean {
        if (!isXiaomiOrHyperOs()) return true

        return runCatching {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
                ?: return true
            val checkOpNoThrow = AppOpsManager::class.java.getMethod(
                "checkOpNoThrow",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                String::class.java,
            )
            val result = checkOpNoThrow.invoke(
                appOps,
                OP_BACKGROUND_START_ACTIVITY,
                Process.myUid(),
                context.packageName,
            ) as? Int
            result == AppOpsManager.MODE_ALLOWED
        }.getOrDefault(true)
    }

    fun buildAccessibilitySettingsIntent(context: Context): Intent {
        val componentName = ComponentName(
            context,
            ThinkFirstAccessibilityService::class.java,
        ).flattenToString()

        val args = Bundle().apply {
            putString(EXTRA_FRAGMENT_ARG_KEY, componentName)
        }

        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            putExtra(EXTRA_FRAGMENT_ARG_KEY, componentName)
            putExtra(EXTRA_SHOW_FRAGMENT_ARGS, args)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun openAccessibilitySettings(context: Context) {
        val highlightedIntent = buildAccessibilitySettingsIntent(context)
        val launched = runCatching {
            context.startActivity(highlightedIntent)
        }.isSuccess

        if (!launched) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }

    fun openAppInfoSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openXiaomiBackgroundPopupSettings(context: Context) {
        val miuiPermIntent = Intent("miui.intent.action.APP_PERM_EDITOR").apply {
            putExtra("extra_pkgname", context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(miuiPermIntent)
        }.isSuccess

        if (!launched) {
            openAppInfoSettings(context)
        }
    }

    private fun getSystemProperty(key: String): String {
        return runCatching {
            val systemProperties = Class.forName("android.os.SystemProperties")
            val getMethod = systemProperties.getMethod("get", String::class.java, String::class.java)
            (getMethod.invoke(null, key, "") as? String).orEmpty()
        }.getOrDefault("")
    }
}
