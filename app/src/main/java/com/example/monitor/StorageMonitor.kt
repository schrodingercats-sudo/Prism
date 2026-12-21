package com.example.monitor

import android.app.usage.StorageStatsManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.os.storage.StorageManager
import com.example.model.MetricResult
import com.example.model.StorageCategoryBreakdown
import com.example.model.StorageSnapshot

class StorageMonitor(
    private val context: Context,
    private val usagePermissionChecker: () -> Boolean = { AppUsageMonitor.hasUsageAccess(context) }
) {

    fun sample(): StorageSnapshot {
        val now = System.currentTimeMillis()
        val source = "StatFs (/data)"
        return try {
            val statFs = StatFs(Environment.getDataDirectory().path)
            val total = statFs.totalBytes
            val avail = statFs.availableBytes.coerceIn(0L, total.coerceAtLeast(0L))
            if (total <= 0L) {
                return StorageSnapshot(
                    totalBytes = MetricResult.unavailable(source, "Storage capacity reported as 0.", now),
                    usedBytes = MetricResult.unavailable(source, null, now),
                    availableBytes = MetricResult.unavailable(source, null, now),
                    utilizationPercent = MetricResult.unavailable(source, null, now),
                    categories = MetricResult.unavailable("StorageStatsManager", null, now)
                )
            }
            val used = (total - avail).coerceAtLeast(0L)
            val pct = ((used.toDouble() / total.toDouble()) * 100.0).toFloat().coerceIn(0f, 100f)

            StorageSnapshot(
                totalBytes = MetricResult.available(total, "B", source, now),
                usedBytes = MetricResult.available(used, "B", source, now),
                availableBytes = MetricResult.available(avail, "B", source, now),
                utilizationPercent = MetricResult.available(pct, "%", source, now),
                categories = queryVerifiedCategories(used, now)
            )
        } catch (t: Throwable) {
            val err = t.message ?: "StatFs query failed."
            StorageSnapshot(
                totalBytes = MetricResult.error(source, err, now),
                usedBytes = MetricResult.error(source, err, now),
                availableBytes = MetricResult.error(source, err, now),
                utilizationPercent = MetricResult.error(source, err, now),
                categories = MetricResult.unavailable("StorageStatsManager", null, now)
            )
        }
    }

    private fun queryVerifiedCategories(totalUsedBytes: Long, now: Long): MetricResult<StorageCategoryBreakdown> {
        val source = "StorageStatsManager"
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return MetricResult.unsupported(source, "Category statistics require Android 8.0+.", now)
        }
        if (!usagePermissionChecker()) {
            return MetricResult.permissionDenied(
                source = source,
                detailMessage = "Grant optional Usage Access to view verified OS storage categories without broad file permissions.",
                timestampMillis = now
            )
        }
        return try {
            val statsManager = context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
                ?: return MetricResult.unavailable(source, "StorageStatsManager unavailable.", now)

            val externalStats = statsManager.queryExternalStatsForUser(
                StorageManager.UUID_DEFAULT,
                Process.myUserHandle()
            )
            val images = externalStats.imageBytes.coerceAtLeast(0L)
            val videos = externalStats.videoBytes.coerceAtLeast(0L)
            val audio = externalStats.audioBytes.coerceAtLeast(0L)
            val apps = externalStats.appBytes.coerceAtLeast(0L)
            val accounted = images + videos + audio + apps
            val other = (totalUsedBytes - accounted).coerceAtLeast(0L)

            MetricResult.available(
                value = StorageCategoryBreakdown(
                    appsBytes = apps,
                    imagesBytes = images,
                    videosBytes = videos,
                    audioBytes = audio,
                    documentsAndOtherBytes = other
                ),
                unit = "B",
                source = source,
                timestampMillis = now
            )
        } catch (_: SecurityException) {
            MetricResult.permissionDenied(
                source = source,
                detailMessage = "Usage Access required by Android for StorageStatsManager.",
                timestampMillis = now
            )
        } catch (_: Throwable) {
            MetricResult.unavailable(
                source = source,
                detailMessage = "Storage category breakdown not exposed on this device.",
                timestampMillis = now
            )
        }
    }
}
