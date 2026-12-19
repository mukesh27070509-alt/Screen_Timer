package com.example.glassscreentime

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Process
import android.provider.Settings
import java.util.Calendar

data class AppUsageItem(
    val packageName: String,
    val appName: String,
    val minutesUsed: Long,
    val limitMinutes: Long // 0 means no limit
)

object UsageTracker {
    private const val PREFS_NAME = "screentime_prefs"
    private const val KEY_TOTAL_LIMIT_HOURS = "total_limit_hours"

    fun hasUsagePermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun requestUsagePermission(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(intent)
    }

    fun getTotalLimitHours(context: Context): Float {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getFloat(KEY_TOTAL_LIMIT_HOURS, 4f) // Default 4 hours
    }

    fun setTotalLimitHours(context: Context, hours: Float) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putFloat(KEY_TOTAL_LIMIT_HOURS, hours).apply()
    }

    fun getAppLimitMinutes(context: Context, packageName: String): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong("limit_$packageName", 0L)
    }

    fun setAppLimitMinutes(context: Context, packageName: String, minutes: Long) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putLong("limit_$packageName", minutes).apply()
    }

    fun getTodayUsage(context: Context): List<AppUsageItem> {
        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val pm = context.packageManager

        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        val startTime = calendar.timeInMillis
        val endTime = System.currentTimeMillis()

        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY, startTime, endTime
        ) ?: return emptyList()

        val aggregated = mutableMapOf<String, Long>()
        for (stat in stats) {
            if (stat.totalTimeInForeground > 0) {
                aggregated[stat.packageName] =
                    (aggregated[stat.packageName] ?: 0L) + stat.totalTimeInForeground
            }
        }

        return aggregated.mapNotNull { (pkg, timeMs) ->
            try {
                val appInfo: ApplicationInfo = pm.getApplicationInfo(pkg, 0)
                val label = pm.getApplicationLabel(appInfo).toString()
                val minutes = timeMs / 60000L
                if (minutes > 0 && pkg != context.packageName) {
                    AppUsageItem(
                        packageName = pkg,
                        appName = label,
                        minutesUsed = minutes,
                        limitMinutes = getAppLimitMinutes(context, pkg)
                    )
                } else null
            } catch (e: Exception) {
                null
            }
        }.sortedByDescending { it.minutesUsed }
    }
}
