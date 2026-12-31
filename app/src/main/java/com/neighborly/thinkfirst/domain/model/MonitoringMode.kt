package com.neighborly.thinkfirst.domain.model

enum class MonitoringMode {
    NONE,
    LIGHT,
    STRICT,
}

object LightCooldownConfig {
    const val DEFAULT_COOLDOWN_SECONDS: Long = 15L * 60L

    val PRODUCTION_PRESETS_SECONDS: List<Long> = listOf(
        5L * 60L,
        10L * 60L,
        15L * 60L,
        30L * 60L,
        60L * 60L,
    )

    val DEBUG_PRESETS_SECONDS: List<Long> = listOf(30L) + PRODUCTION_PRESETS_SECONDS

    fun presetsForBuild(isDebuggable: Boolean): List<Long> {
        return if (isDebuggable) DEBUG_PRESETS_SECONDS else PRODUCTION_PRESETS_SECONDS
    }

    fun formatShort(seconds: Long): String = when {
        seconds < 60L -> "${seconds}s"
        seconds % 3600L == 0L -> "${seconds / 3600L}h"
        else -> "${seconds / 60L}m"
    }

    fun formatLong(seconds: Long): String = when {
        seconds < 60L -> if (seconds == 1L) "1 second" else "$seconds seconds"
        seconds % 3600L == 0L -> {
            val hours = seconds / 3600L
            if (hours == 1L) "1 hour" else "$hours hours"
        }

        else -> {
            val minutes = seconds / 60L
            if (minutes == 1L) "1 minute" else "$minutes minutes"
        }
    }
}
