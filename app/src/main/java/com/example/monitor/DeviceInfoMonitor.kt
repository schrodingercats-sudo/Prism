package com.example.monitor

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.Display
import com.example.model.DeviceInfoSnapshot
import com.example.model.MetricResult

class DeviceInfoMonitor(
    private val context: Context,
    private val cpuMonitor: CpuMonitor
) {

    fun sample(): DeviceInfoSnapshot {
        val now = System.currentTimeMillis()
        val manufacturer = Build.MANUFACTURER?.replaceFirstChar { it.uppercase() }?.takeIf { it.isNotBlank() }
        val model = Build.MODEL?.takeIf { it.isNotBlank() }
        val release = Build.VERSION.RELEASE?.takeIf { it.isNotBlank() }
        val patch = Build.VERSION.SECURITY_PATCH?.takeIf { it.isNotBlank() }

        val socLabel = buildString {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mfg = Build.SOC_MANUFACTURER.takeIf { it.isNotBlank() && it != Build.UNKNOWN }
                val mdl = Build.SOC_MODEL.takeIf { it.isNotBlank() && it != Build.UNKNOWN }
                if (mfg != null) append(mfg).append(" ")
                if (mdl != null) append(mdl)
            }
            if (isEmpty()) {
                val hw = Build.HARDWARE?.takeIf { it.isNotBlank() && it != Build.UNKNOWN }
                if (hw != null) append(hw)
            }
            val cores = Runtime.getRuntime().availableProcessors()
            if (isNotEmpty()) append(" · ")
            append("$cores cores")
        }

        val totalRam = runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val info = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(info)
            info.totalMem.takeIf { it > 0L }
        }.getOrNull()

        val (resolutionResult, refreshResult) = inspectDisplay(now)
        val (thermalResult, _) = cpuMonitor.readThermalStatus(now)

        return DeviceInfoSnapshot(
            manufacturer = if (manufacturer != null) {
                MetricResult.available(manufacturer, "", "Build.MANUFACTURER", now)
            } else {
                MetricResult.unavailable("Build.MANUFACTURER", null, now)
            },
            model = if (model != null) {
                MetricResult.available(model, "", "Build.MODEL", now)
            } else {
                MetricResult.unavailable("Build.MODEL", null, now)
            },
            androidVersion = if (release != null) {
                MetricResult.available("Android $release", "", "Build.VERSION.RELEASE", now)
            } else {
                MetricResult.unavailable("Build.VERSION.RELEASE", null, now)
            },
            apiLevel = MetricResult.available(Build.VERSION.SDK_INT, "API", "Build.VERSION.SDK_INT", now),
            securityPatch = if (patch != null) {
                MetricResult.available(patch, "", "Build.VERSION.SECURITY_PATCH", now)
            } else {
                MetricResult.unavailable("Build.VERSION.SECURITY_PATCH", null, now)
            },
            processorSummary = MetricResult.available(socLabel, "", "Build / Runtime", now),
            totalPhysicalRamBytes = if (totalRam != null) {
                MetricResult.available(totalRam, "B", "ActivityManager.MemoryInfo", now)
            } else {
                MetricResult.unavailable("ActivityManager.MemoryInfo", null, now)
            },
            displayResolution = resolutionResult,
            refreshRateHz = refreshResult,
            uptimeMillis = MetricResult.available(
                SystemClock.elapsedRealtime(),
                "ms",
                "SystemClock.elapsedRealtime",
                now
            ),
            thermalStatus = thermalResult
        )
    }

    private fun inspectDisplay(now: Long): Pair<MetricResult<String>, MetricResult<Float>> {
        val source = "DisplayManager"
        return try {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            if (display != null) {
                val mode = display.mode
                val resolution = "${mode.physicalWidth} × ${mode.physicalHeight}"
                val hz = mode.refreshRate.takeIf { it > 0f }
                val resMetric = MetricResult.available(resolution, "px", "$source.Display.Mode", now)
                val hzMetric = if (hz != null) {
                    MetricResult.available(hz, "Hz", "$source.Display.Mode", now)
                } else {
                    MetricResult.unavailable(source, "Refresh rate not reported.", now)
                }
                resMetric to hzMetric
            } else {
                val metrics: DisplayMetrics = context.resources.displayMetrics
                val res = "${metrics.widthPixels} × ${metrics.heightPixels}"
                MetricResult.available(res, "px", "Resources.displayMetrics", now) to
                    MetricResult.unavailable(source, "Display refresh rate unavailable.", now)
            }
        } catch (_: Throwable) {
            val metrics = context.resources.displayMetrics
            MetricResult.available("${metrics.widthPixels} × ${metrics.heightPixels}", "px", "Resources.displayMetrics", now) to
                MetricResult.unavailable(source, "Display refresh rate unavailable.", now)
        }
    }
}
