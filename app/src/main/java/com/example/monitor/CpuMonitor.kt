package com.example.monitor

import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import com.example.model.CpuCoreFrequency
import com.example.model.CpuSnapshot
import com.example.model.MetricResult
import java.io.File

class CpuMonitor(private val context: Context) {

    @Volatile
    private var lastSystemTotal: Long? = null

    @Volatile
    private var lastSystemIdle: Long? = null

    @Volatile
    private var lastAppCpuMillis: Long? = null

    @Volatile
    private var lastWallClockMillis: Long? = null

    fun sample(): CpuSnapshot {
        val now = System.currentTimeMillis()
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val arch = System.getProperty("os.arch")?.takeIf { it.isNotBlank() }
        val abis = Build.SUPPORTED_ABIS?.toList().orEmpty()

        val socManufacturer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val value = Build.SOC_MANUFACTURER
            if (value.isNotBlank() && value != Build.UNKNOWN) {
                MetricResult.available(value, "", "Build.SOC_MANUFACTURER", now)
            } else {
                MetricResult.unavailable("Build.SOC_MANUFACTURER", "Not reported by device firmware.", now)
            }
        } else {
            MetricResult.unsupported("Build.SOC_MANUFACTURER", "Requires Android 12 (API 31) or later.", now)
        }

        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val value = Build.SOC_MODEL
            if (value.isNotBlank() && value != Build.UNKNOWN) {
                MetricResult.available(value, "", "Build.SOC_MODEL", now)
            } else {
                MetricResult.unavailable("Build.SOC_MODEL", "Not reported by device firmware.", now)
            }
        } else {
            val fallbackHardware = Build.HARDWARE?.takeIf { it.isNotBlank() && it != Build.UNKNOWN }
            if (fallbackHardware != null) {
                MetricResult.available(fallbackHardware, "", "Build.HARDWARE", now)
            } else {
                MetricResult.unavailable("Build.HARDWARE", "SoC model unavailable on this API level.", now)
            }
        }

        val coreFrequencies = (0 until cores).map { index -> readCoreFrequency(index, now) }
        val systemCpuPercent = readSystemCpuUtilization(now)
        val appElapsedCpu = Process.getElapsedCpuTime()
        val appCpuPercent = computeAppCpuUtilization(appElapsedCpu, cores, now)
        val (thermalResult, severity) = readThermalStatus(now)

        return CpuSnapshot(
            architecture = if (arch != null) {
                MetricResult.available(arch, "", "System.getProperty(os.arch)", now)
            } else {
                MetricResult.unavailable("System.getProperty(os.arch)", null, now)
            },
            supportedAbis = if (abis.isNotEmpty()) {
                MetricResult.available(abis, "", "Build.SUPPORTED_ABIS", now)
            } else {
                MetricResult.unavailable("Build.SUPPORTED_ABIS", null, now)
            },
            logicalCores = MetricResult.available(cores, "cores", "Runtime.availableProcessors", now),
            socManufacturer = socManufacturer,
            socModel = socModel,
            systemCpuUtilizationPercent = systemCpuPercent,
            appProcessCpuPercent = appCpuPercent,
            appElapsedCpuMillis = MetricResult.available(appElapsedCpu, "ms", "Process.getElapsedCpuTime", now),
            coreFrequencies = coreFrequencies,
            thermalStatus = thermalResult,
            thermalSeverity = severity
        )
    }

    private fun readCoreFrequency(coreIndex: Int, now: Long): CpuCoreFrequency {
        val basePath = "/sys/devices/system/cpu/cpu$coreIndex/cpufreq"
        val cur = readSysfsLong("$basePath/scaling_cur_freq", "sysfs cpufreq", now)
        val max = readSysfsLong("$basePath/cpuinfo_max_freq", "sysfs cpufreq", now)
        val min = readSysfsLong("$basePath/cpuinfo_min_freq", "sysfs cpufreq", now)
        return CpuCoreFrequency(
            coreIndex = coreIndex,
            currentKHz = cur,
            maxKHz = max,
            minKHz = min
        )
    }

    private fun readSysfsLong(path: String, source: String, now: Long): MetricResult<Long> {
        val file = File(path)
        return try {
            if (!file.exists()) {
                MetricResult.unavailable(source, "Not exposed on this kernel.", now)
            } else if (!file.canRead()) {
                MetricResult.restricted(source, "Access restricted by Android SELinux.", now)
            } else {
                val parsed = file.readText().trim().toLongOrNull()
                if (parsed != null && parsed > 0L) {
                    MetricResult.available(parsed, "kHz", source, now)
                } else {
                    MetricResult.unavailable(source, "Empty or non-numeric sysfs entry.", now)
                }
            }
        } catch (_: SecurityException) {
            MetricResult.restricted(source, "Access restricted by Android SELinux.", now)
        } catch (_: Throwable) {
            MetricResult.restricted(source, "Restricted by Android.", now)
        }
    }

    private fun readSystemCpuUtilization(now: Long): MetricResult<Float> {
        val source = "/proc/stat"
        return try {
            val file = File("/proc/stat")
            if (!file.exists() || !file.canRead()) {
                return MetricResult.restricted(
                    source = source,
                    detailMessage = "System-wide CPU utilization (/proc/stat) is restricted by Android 8+ SELinux policy.",
                    timestampMillis = now
                )
            }
            val firstLine = file.bufferedReader().use { it.readLine() }
                ?: return MetricResult.restricted(source, "Restricted by Android.", now)
            val parts = firstLine.trim().split(Regex("\\s+"))
            if (parts.size < 5 || parts[0] != "cpu") {
                return MetricResult.unavailable(source, "Unexpected /proc/stat format.", now)
            }
            val numbers = parts.drop(1).mapNotNull { it.toLongOrNull() }
            if (numbers.size < 4) {
                return MetricResult.unavailable(source, "Insufficient /proc/stat fields.", now)
            }
            val idle = numbers[3] + (numbers.getOrNull(4) ?: 0L)
            val total = numbers.sum()

            val prevTotal = lastSystemTotal
            val prevIdle = lastSystemIdle
            lastSystemTotal = total
            lastSystemIdle = idle

            if (prevTotal == null || prevIdle == null) {
                return MetricResult.loading(source)
            }
            val deltaTotal = total - prevTotal
            val deltaIdle = idle - prevIdle
            if (deltaTotal <= 0L) {
                return MetricResult.unavailable(source, "Zero elapsed CPU jiffies.", now)
            }
            val usagePct = (((deltaTotal - deltaIdle).toDouble() / deltaTotal.toDouble()) * 100.0)
                .toFloat()
                .coerceIn(0f, 100f)
            MetricResult.available(usagePct, "%", source, now)
        } catch (_: Throwable) {
            MetricResult.restricted(
                source = source,
                detailMessage = "System-wide CPU utilization (/proc/stat) is restricted by Android 8+ SELinux policy.",
                timestampMillis = now
            )
        }
    }

    private fun computeAppCpuUtilization(appCpuMs: Long, cores: Int, now: Long): MetricResult<Float> {
        val source = "Process.getElapsedCpuTime (Prism app only)"
        val wallNow = SystemClock.elapsedRealtime()
        val prevAppCpu = lastAppCpuMillis
        val prevWall = lastWallClockMillis
        lastAppCpuMillis = appCpuMs
        lastWallClockMillis = wallNow

        if (prevAppCpu == null || prevWall == null) {
            return MetricResult.loading(source)
        }
        val deltaWall = wallNow - prevWall
        val deltaCpu = appCpuMs - prevAppCpu
        if (deltaWall < 200L || deltaCpu < 0L) {
            return MetricResult.unavailable(source, "Awaiting sampling interval.", now)
        }
        val pct = ((deltaCpu.toDouble() / (deltaWall.toDouble() * cores.toDouble())) * 100.0)
            .toFloat()
            .coerceIn(0f, 100f)
        return MetricResult.available(pct, "%", source, now)
    }

    fun readThermalStatus(now: Long = System.currentTimeMillis()): Pair<MetricResult<String>, Int> {
        val source = "PowerManager.currentThermalStatus"
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return MetricResult.unsupported<String>(source, "Requires Android 10 (API 29) or later.", now) to 0
        }
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                ?: return MetricResult.unavailable<String>(source, "PowerManager unavailable.", now) to 0
            val code = pm.currentThermalStatus
            val label = when (code) {
                PowerManager.THERMAL_STATUS_NONE -> "Nominal"
                PowerManager.THERMAL_STATUS_LIGHT -> "Light"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
                PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
                PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
                else -> "Unknown ($code)"
            }
            MetricResult.available(label, "", source, now) to code
        } catch (t: Throwable) {
            MetricResult.error<String>(source, t.message, now) to 0
        }
    }
}
