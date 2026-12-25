package com.juvenzhu.shortcutsidebar.shortcuts

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.util.LruCache
import com.juvenzhu.shortcutsidebar.util.PermissionHelper

data class InstalledAppInfo(
    val packageName: String,
    val label: String
)

object InstalledAppsProvider {

    private val iconCache = LruCache<String, Drawable>(120)

    fun loadLaunchableApps(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        val seen = HashSet<String>()
        val result = ArrayList<InstalledAppInfo>(resolved.size)
        for (info in resolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == context.packageName || !seen.add(pkg)) continue
            val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
            result.add(InstalledAppInfo(packageName = pkg, label = label))
        }
        return result.sortedBy { it.label.lowercase() }
    }

    fun getAppIcon(context: Context, packageName: String): Drawable? {
        iconCache.get(packageName)?.let { return it }
        return runCatching {
            context.packageManager.getApplicationIcon(packageName).also {
                iconCache.put(packageName, it)
            }
        }.getOrNull()
    }

    fun getRecentApps(context: Context, limit: Int): List<InstalledAppInfo> {
        if (limit <= 0 || !PermissionHelper.hasUsageStatsPermission(context)) return emptyList()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyList()
        val now = System.currentTimeMillis()
        val windowMs = 24L * 60L * 60L * 1000L
        val stats = runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - windowMs, now)
        }.getOrNull() ?: return emptyList()

        val pm = context.packageManager
        return stats
            .asSequence()
            .filter { it.lastTimeUsed > 0L && it.packageName != context.packageName }
            .sortedByDescending { it.lastTimeUsed }
            .map { it.packageName }
            .distinct()
            .mapNotNull { pkg ->
                if (pm.getLaunchIntentForPackage(pkg) == null) return@mapNotNull null
                val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: return@mapNotNull null
                val label = pm.getApplicationLabel(appInfo)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                InstalledAppInfo(packageName = pkg, label = label)
            }
            .take(limit)
            .toList()
    }

    /**
     * Detects the currently active foreground app package on-demand (zero background polling).
     * Uses UsageStats events if Usage Access is granted, or falls back to opt-in Accessibility.
     */
    fun getForegroundAppPackage(context: Context): String? {
        if (PermissionHelper.hasUsageStatsPermission(context)) {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            if (usm != null) {
                val now = System.currentTimeMillis()
                val events = runCatching { usm.queryEvents(now - 10L * 60L * 1000L, now) }.getOrNull()
                if (events != null) {
                    val event = android.app.usage.UsageEvents.Event()
                    var latestPkg: String? = null
                    var latestTime = 0L
                    while (events.hasNextEvent()) {
                        events.getNextEvent(event)
                        @Suppress("DEPRECATION")
                        val isForegroundEvent =
                            event.eventType == android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED ||
                                event.eventType == android.app.usage.UsageEvents.Event.MOVE_TO_FOREGROUND
                        if (isForegroundEvent &&
                            event.timeStamp >= latestTime &&
                            event.packageName != context.packageName &&
                            event.packageName != "com.android.systemui"
                        ) {
                            latestTime = event.timeStamp
                            latestPkg = event.packageName
                        }
                    }
                    if (!latestPkg.isNullOrBlank()) return latestPkg
                }
            }
        }
        return com.juvenzhu.shortcutsidebar.accessibility.SidebarAccessibilityService.lastForegroundPackage
    }
}
