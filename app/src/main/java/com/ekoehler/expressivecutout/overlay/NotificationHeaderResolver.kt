package com.ekoehler.expressivecutout.overlay

import android.content.Context
import com.ekoehler.expressivecutout.R

/**
 * Modular helper responsible for resolving and formatting notification header metadata
 * (the application name and elapsed relative timestamp) displayed across the island cutout.
 */
object NotificationHeaderResolver {

    /**
     * Resolves the user-facing display label for an application from [Context.getPackageManager].
     * Returns null if [packageName] is null/blank or if the package cannot be found.
     */
    fun resolveAppName(context: Context, packageName: String?): String? {
        if (packageName.isNullOrBlank()) {
            return null
        }
        return runCatching {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        }.getOrNull()
    }

    /**
     * Resolves the notification arrival timestamp. If [postTime] is greater than 0, it is preserved;
     * otherwise, [fallbackMs] (defaulting to current wall-clock time) is returned.
     */
    fun resolvePostTimeMs(postTime: Long, fallbackMs: Long = System.currentTimeMillis()): Long {
        return if (postTime > 0L) postTime else fallbackMs
    }

    /**
     * Formats an elapsed timestamp into a human-readable relative duration string
     * (e.g. "Now", "5s ago", "2m ago", "2h ago", "1d ago").
     */
    fun formatRelativeTime(postTimeMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val elapsedSeconds = ((nowMs - postTimeMs) / 1000L).coerceAtLeast(0L)
        return when {
            elapsedSeconds < 5L -> "Now"
            elapsedSeconds < 60L -> "${elapsedSeconds}s ago"
            elapsedSeconds < 3600L -> "${elapsedSeconds / 60L}m ago"
            elapsedSeconds < 86400L -> "${elapsedSeconds / 3600L}h ago"
            else -> "${elapsedSeconds / 86400L}d ago"
        }
    }

    /** Resource-backed counterpart used by the UI, including the selected app language. */
    fun formatLocalizedRelativeTime(
        context: Context,
        postTimeMs: Long,
        nowMs: Long = System.currentTimeMillis(),
    ): String {
        val seconds = ((nowMs - postTimeMs) / 1000L).coerceAtLeast(0L)
        return when {
            seconds < 5L -> context.getString(R.string.relative_time_now)
            seconds < 60L -> context.getString(R.string.relative_time_seconds, seconds)
            seconds < 3600L -> context.getString(R.string.relative_time_minutes, seconds / 60L)
            seconds < 86400L -> context.getString(R.string.relative_time_hours, seconds / 3600L)
            else -> context.getString(R.string.relative_time_days, seconds / 86400L)
        }
    }

    /**
     * Combines the resolved app name and relative timestamp according to visibility preferences.
     * When both are active, they are joined with " • ".
     */
    fun formatHeader(
        appName: String?,
        relativeTime: String?,
        showAppName: Boolean,
        showTimestamp: Boolean,
    ): String? {
        val showApp = showAppName && !appName.isNullOrBlank()
        val showTime = showTimestamp && !relativeTime.isNullOrBlank()
        return when {
            showApp && showTime -> "$appName • $relativeTime"
            showApp -> appName
            showTime -> relativeTime
            else -> null
        }
    }

    /**
     * Convenience function to resolve relative timestamp and format the notification header text.
     */
    fun resolveHeader(
        appName: String?,
        postTimeMs: Long?,
        showAppName: Boolean,
        showTimestamp: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ): String? {
        val relativeTime = postTimeMs?.let { formatRelativeTime(it, nowMs) }
        return formatHeader(
            appName = appName,
            relativeTime = relativeTime,
            showAppName = showAppName,
            showTimestamp = showTimestamp,
        )
    }
}
