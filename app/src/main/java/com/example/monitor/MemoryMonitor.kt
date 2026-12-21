package com.example.monitor

import android.app.ActivityManager
import android.content.Context
import com.example.model.MemoryPressure
import com.example.model.MemorySnapshot
import com.example.model.MetricResult

class MemoryMonitor(private val context: Context) {

    fun sample(): MemorySnapshot {
        val now = System.currentTimeMillis()
        val source = "ActivityManager.MemoryInfo"
        return try {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return unavailableSnapshot(source, now, "ActivityManager service unavailable.")

            val memInfo = ActivityManager.MemoryInfo()
            activityManager.getMemoryInfo(memInfo)

            val total = memInfo.totalMem
            val avail = memInfo.availMem.coerceIn(0L, total.coerceAtLeast(0L))

            if (total <= 0L) {
                return unavailableSnapshot(source, now, "Device reported non-positive total physical memory.")
            }

            val used = (total - avail).coerceAtLeast(0L)
            val pct = ((used.toDouble() / total.toDouble()) * 100.0).toFloat().coerceIn(0f, 100f)

            val thresholdResult = if (memInfo.threshold > 0L) {
                MetricResult.available(
                    value = memInfo.threshold,
                    unit = "B",
                    source = source,
                    timestampMillis = now
                )
            } else {
                MetricResult.unavailable(
                    source = source,
                    detailMessage = "Low-memory threshold not exposed by device.",
                    timestampMillis = now
                )
            }

            val pressure = when {
                memInfo.lowMemory -> MemoryPressure.LOW_MEMORY
                memInfo.threshold > 0L && avail <= memInfo.threshold * 1.25 -> MemoryPressure.HIGH
                pct >= 85f -> MemoryPressure.HIGH
                pct >= 70f -> MemoryPressure.ELEVATED
                else -> MemoryPressure.NORMAL
            }

            MemorySnapshot(
                totalBytes = MetricResult.available(total, "B", source, now),
                usedBytes = MetricResult.available(used, "B", source, now),
                availableBytes = MetricResult.available(
                    value = avail,
                    unit = "B",
                    source = source,
                    timestampMillis = now,
                    detailMessage = "Includes reclaimable kernel cache and buffers."
                ),
                utilizationPercent = MetricResult.available(pct, "%", source, now),
                thresholdBytes = thresholdResult,
                lowMemory = MetricResult.available(memInfo.lowMemory, "", source, now),
                pressure = MetricResult.available(pressure, "", source, now)
            )
        } catch (t: Throwable) {
            val errMsg = t.message ?: "Failed to query ActivityManager.MemoryInfo"
            MemorySnapshot(
                totalBytes = MetricResult.error(source, errMsg, now),
                usedBytes = MetricResult.error(source, errMsg, now),
                availableBytes = MetricResult.error(source, errMsg, now),
                utilizationPercent = MetricResult.error(source, errMsg, now),
                thresholdBytes = MetricResult.error(source, errMsg, now),
                lowMemory = MetricResult.error(source, errMsg, now),
                pressure = MetricResult.error(source, errMsg, now)
            )
        }
    }

    private fun unavailableSnapshot(source: String, now: Long, reason: String) = MemorySnapshot(
        totalBytes = MetricResult.unavailable(source, reason, now),
        usedBytes = MetricResult.unavailable(source, reason, now),
        availableBytes = MetricResult.unavailable(source, reason, now),
        utilizationPercent = MetricResult.unavailable(source, reason, now),
        thresholdBytes = MetricResult.unavailable(source, reason, now),
        lowMemory = MetricResult.unavailable(source, reason, now),
        pressure = MetricResult.unavailable(source, reason, now)
    )
}
