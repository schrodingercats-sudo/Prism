package com.example.monitor

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import com.example.model.AppUsageEntry
import com.example.model.AppUsageSnapshot
import com.example.model.AppUsageSortOrder
import com.example.model.MetricResult
import java.util.Calendar

class AppUsageMonitor(private val context: Context) {

    fun sample(sortOrder: AppUsageSortOrder = AppUsageSortOrder.RECENTLY_USED): AppUsageSnapshot {
        val now = System.currentTimeMillis()
        val ownPss = queryOwnProcessPssKb(now)
        val granted = hasUsageAccess(context)
        if (!granted) {
            return AppUsageSnapshot(
                hasUsagePermission = false,
                entries = MetricResult.permissionDenied(
                    source = "UsageStatsManager",
                    detailMessage = "Enable Usage Access in Android Settings to inspect historical app usage.",
                    timestampMillis = now
                ),
                ownProcessPssKb = ownPss
            )
        }

        val source = "UsageStatsManager"
        return try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return AppUsageSnapshot(
                    hasUsagePermission = true,
                    entries = MetricResult.unavailable(source, "UsageStatsManager service unavailable.", now),
                    ownProcessPssKb = ownPss
                )

            val startOfDay = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDay, now).orEmpty()

            // Count foreground resume events today where supported
            val launchCounts = mutableMapOf<String, Int>()
            runCatching {
                val events = usm.queryEvents(startOfDay, now)
                val event = UsageEvents.Event()
                while (events != null && events.hasNextEvent()) {
                    events.getNextEvent(event)
                    val isResume = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                    } else {
                        @Suppress("DEPRECATION")
                        event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                    }
                    if (isResume && event.packageName != null) {
                        launchCounts[event.packageName] = (launchCounts[event.packageName] ?: 0) + 1
                    }
                }
            }

            // Aggregate per package
            val merged = mutableMapOf<String, Pair<Long, Long>>() // package -> (lastUsed, totalFg)
            stats.forEach { s ->
                val pkg = s.packageName ?: return@forEach
                val fg = s.totalTimeInForeground
                val last = s.lastTimeUsed
                if (fg > 0L || last > startOfDay) {
                    val prev = merged[pkg]
                    if (prev == null) {
                        merged[pkg] = last to fg
                    } else {
                        merged[pkg] = maxOf(prev.first, last) to (prev.second + fg)
                    }
                }
            }

            val pm = context.packageManager
            val items = merged.map { (pkg, pair) ->
                val appLabel = runCatching {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString()
                }.getOrDefault(pkg)

                val icon = runCatching { pm.getApplicationIcon(pkg) }.getOrNull()

                AppUsageEntry(
                    packageName = pkg,
                    appName = appLabel,
                    icon = icon,
                    lastTimeUsedMillis = pair.first,
                    foregroundDurationMillis = pair.second,
                    launchCountToday = launchCounts[pkg]
                )
            }

            val sorted = sortEntries(items, sortOrder)
            AppUsageSnapshot(
                hasUsagePermission = true,
                entries = MetricResult.available(sorted, "apps", source, now),
                ownProcessPssKb = ownPss
            )
        } catch (_: SecurityException) {
            AppUsageSnapshot(
                hasUsagePermission = false,
                entries = MetricResult.permissionDenied(source, "Usage Access was revoked.", now),
                ownProcessPssKb = ownPss
            )
        } catch (t: Throwable) {
            AppUsageSnapshot(
                hasUsagePermission = true,
                entries = MetricResult.error(source, t.message ?: "Failed to query UsageStatsManager.", now),
                ownProcessPssKb = ownPss
            )
        }
    }

    private fun queryOwnProcessPssKb(now: Long): MetricResult<Int> {
        val source = "ActivityManager.getProcessMemoryInfo (Prism)"
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return MetricResult.unavailable(source, null, now)
            val memInfos = am.getProcessMemoryInfo(intArrayOf(Process.myPid()))
            val pss = memInfos.firstOrNull()?.totalPss ?: return MetricResult.unavailable(source, null, now)
            MetricResult.available(pss, "KB", source, now)
        } catch (t: Throwable) {
            MetricResult.unavailable(source, t.message, now)
        }
    }

    companion object {
        fun sortEntries(entries: List<AppUsageEntry>, order: AppUsageSortOrder): List<AppUsageEntry> {
            return when (order) {
                AppUsageSortOrder.RECENTLY_USED -> entries.sortedByDescending { it.lastTimeUsedMillis }
                AppUsageSortOrder.MOST_USED_TODAY -> entries.sortedWith(
                    compareByDescending<AppUsageEntry> { it.launchCountToday ?: -1 }
                        .thenByDescending { it.foregroundDurationMillis }
                )
                AppUsageSortOrder.LONGEST_FOREGROUND -> entries.sortedByDescending { it.foregroundDurationMillis }
                AppUsageSortOrder.APP_NAME -> entries.sortedBy { it.appName.lowercase() }
            }
        }

        fun hasUsageAccess(context: Context): Boolean {
            return runCatching {
                val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
                    ?: return false
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    appOps.unsafeCheckOpNoThrow(
                        AppOpsManager.OPSTR_GET_USAGE_STATS,
                        Process.myUid(),
                        context.packageName
                    )
                } else {
                    @Suppress("DEPRECATION")
                    appOps.checkOpNoThrow(
                        AppOpsManager.OPSTR_GET_USAGE_STATS,
                        Process.myUid(),
                        context.packageName
                    )
                }
                if (mode == AppOpsManager.MODE_DEFAULT) {
                    context.checkCallingOrSelfPermission(android.Manifest.permission.PACKAGE_USAGE_STATS) ==
                        PackageManager.PERMISSION_GRANTED
                } else {
                    mode == AppOpsManager.MODE_ALLOWED
                }
            }.getOrDefault(false)
        }
    }
}
