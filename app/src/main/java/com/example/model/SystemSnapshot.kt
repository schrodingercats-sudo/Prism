package com.example.model

import android.graphics.drawable.Drawable

enum class MemoryPressure(val label: String) {
    NORMAL("Normal"),
    ELEVATED("Elevated"),
    HIGH("High"),
    LOW_MEMORY("Low memory")
}

data class MemorySnapshot(
    val totalBytes: MetricResult<Long>,
    val usedBytes: MetricResult<Long>,
    val availableBytes: MetricResult<Long>,
    val utilizationPercent: MetricResult<Float>,
    val thresholdBytes: MetricResult<Long>,
    val lowMemory: MetricResult<Boolean>,
    val pressure: MetricResult<MemoryPressure>
) {
    /**
     * Computes exact filled cell count out of [totalCells] strictly from measured usage.
     */
    fun filledCells(totalCells: Int): Int {
        val pct = utilizationPercent.value ?: return 0
        return ((pct.coerceIn(0f, 100f) / 100f) * totalCells).toInt().coerceIn(0, totalCells)
    }

    /**
     * Returns the fraction [0f..1f] where Android's low-memory threshold triggers (used threshold = total - threshold).
     */
    fun warningThresholdFraction(): Float? {
        val total = totalBytes.value ?: return null
        val threshold = thresholdBytes.value ?: return null
        if (total <= 0L || threshold <= 0L || threshold >= total) return null
        return ((total - threshold).toFloat() / total.toFloat()).coerceIn(0.05f, 0.98f)
    }
}

data class CpuCoreFrequency(
    val coreIndex: Int,
    val currentKHz: MetricResult<Long>,
    val maxKHz: MetricResult<Long>,
    val minKHz: MetricResult<Long>
) {
    val frequencyRatio: Float?
        get() {
            val cur = currentKHz.value ?: return null
            val max = maxKHz.value ?: return null
            if (max <= 0L) return null
            return (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
        }
}

data class CpuSnapshot(
    val architecture: MetricResult<String>,
    val supportedAbis: MetricResult<List<String>>,
    val logicalCores: MetricResult<Int>,
    val socManufacturer: MetricResult<String>,
    val socModel: MetricResult<String>,
    val systemCpuUtilizationPercent: MetricResult<Float>,
    val appProcessCpuPercent: MetricResult<Float>,
    val appElapsedCpuMillis: MetricResult<Long>,
    val coreFrequencies: List<CpuCoreFrequency>,
    val thermalStatus: MetricResult<String>,
    val thermalSeverity: Int = 0
)

data class StorageCategoryBreakdown(
    val appsBytes: Long?,
    val imagesBytes: Long?,
    val videosBytes: Long?,
    val audioBytes: Long?,
    val documentsAndOtherBytes: Long?
)

data class StorageSnapshot(
    val totalBytes: MetricResult<Long>,
    val usedBytes: MetricResult<Long>,
    val availableBytes: MetricResult<Long>,
    val utilizationPercent: MetricResult<Float>,
    val categories: MetricResult<StorageCategoryBreakdown>
)

enum class BatteryChargeState(val label: String) {
    CHARGING("Charging"),
    DISCHARGING("Discharging"),
    FULL("Full"),
    NOT_CHARGING("Not charging"),
    UNKNOWN("Unknown")
}

data class BatterySnapshot(
    val levelPercent: MetricResult<Int>,
    val chargeState: MetricResult<BatteryChargeState>,
    val chargeSource: MetricResult<String>,
    val temperatureCelsius: MetricResult<Float>,
    val voltageVolts: MetricResult<Float>,
    val currentMilliamps: MetricResult<Float>,
    val estimatedPowerWatts: MetricResult<Float>,
    val technology: MetricResult<String>,
    val healthCondition: MetricResult<String>,
    val cycleCount: MetricResult<Int>
)

data class NetworkSamplePoint(
    val timestampMillis: Long,
    val downloadBytesPerSec: Float,
    val uploadBytesPerSec: Float
)

data class NetworkSnapshot(
    val connectionType: MetricResult<String>,
    val isConnected: Boolean,
    val isMetered: MetricResult<Boolean>,
    val downloadBytesPerSec: MetricResult<Float>,
    val uploadBytesPerSec: MetricResult<Float>,
    val totalRxSinceBootBytes: MetricResult<Long>,
    val totalTxSinceBootBytes: MetricResult<Long>,
    val sampleTimestampMillis: Long,
    val history: List<NetworkSamplePoint> = emptyList()
)

data class DeviceInfoSnapshot(
    val manufacturer: MetricResult<String>,
    val model: MetricResult<String>,
    val androidVersion: MetricResult<String>,
    val apiLevel: MetricResult<Int>,
    val securityPatch: MetricResult<String>,
    val processorSummary: MetricResult<String>,
    val totalPhysicalRamBytes: MetricResult<Long>,
    val displayResolution: MetricResult<String>,
    val refreshRateHz: MetricResult<Float>,
    val uptimeMillis: MetricResult<Long>,
    val thermalStatus: MetricResult<String>
)

enum class AppUsageSortOrder(val label: String) {
    RECENTLY_USED("Recently used"),
    MOST_USED_TODAY("Most used today"),
    LONGEST_FOREGROUND("Longest foreground"),
    APP_NAME("App name")
}

data class AppUsageEntry(
    val packageName: String,
    val appName: String,
    val icon: Drawable?,
    val lastTimeUsedMillis: Long,
    val foregroundDurationMillis: Long,
    val launchCountToday: Int?
)

data class AppUsageSnapshot(
    val hasUsagePermission: Boolean,
    val entries: MetricResult<List<AppUsageEntry>>,
    val ownProcessPssKb: MetricResult<Int>
)

data class SystemSnapshot(
    val memory: MemorySnapshot,
    val cpu: CpuSnapshot,
    val storage: StorageSnapshot,
    val battery: BatterySnapshot,
    val network: NetworkSnapshot,
    val deviceInfo: DeviceInfoSnapshot,
    val capturedAtMillis: Long = System.currentTimeMillis()
)
