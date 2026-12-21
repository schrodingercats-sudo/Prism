package com.example.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object TelemetryFormatter {

    fun formatBytes(bytes: Long, decimals: Int = 1): String {
        if (bytes < 0L) return "—"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        val tb = gb * 1024.0
        val pattern = "%.${decimals}f"
        return when {
            bytes >= tb -> String.format(Locale.US, "$pattern TB", bytes / tb)
            bytes >= gb -> String.format(Locale.US, "$pattern GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "$pattern MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatThroughput(bytesPerSec: Float): String {
        if (bytesPerSec < 0f || bytesPerSec.isNaN() || bytesPerSec.isInfinite()) return "—"
        val kb = 1024f
        val mb = kb * 1024f
        return when {
            bytesPerSec >= mb -> String.format(Locale.US, "%.2f MB/s", bytesPerSec / mb)
            bytesPerSec >= kb -> String.format(Locale.US, "%.1f KB/s", bytesPerSec / kb)
            else -> String.format(Locale.US, "%.0f B/s", bytesPerSec)
        }
    }

    fun formatPercent(percent: Float?, decimals: Int = 0): String {
        if (percent == null || percent.isNaN()) return "—"
        val clamped = percent.coerceIn(0f, 100f)
        return if (decimals == 0) {
            String.format(Locale.US, "%.0f%%", clamped)
        } else {
            String.format(Locale.US, "%.${decimals}f%%", clamped)
        }
    }

    fun formatTemperature(celsius: Float?): String {
        if (celsius == null || celsius.isNaN()) return "—"
        return String.format(Locale.US, "%.1f°C", celsius)
    }

    fun formatFrequencyKHz(khz: Long?): String {
        if (khz == null || khz <= 0L) return "—"
        return if (khz >= 1_000_000L) {
            String.format(Locale.US, "%.2f GHz", khz / 1_000_000.0)
        } else {
            String.format(Locale.US, "%.0f MHz", khz / 1_000.0)
        }
    }

    fun formatUptime(uptimeMillis: Long?): String {
        if (uptimeMillis == null || uptimeMillis < 0L) return "—"
        val totalSeconds = uptimeMillis / 1000L
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        return when {
            days > 0 -> "${days}d ${hours}h ${minutes}m"
            hours > 0 -> "${hours}h ${minutes}m"
            else -> "${minutes}m"
        }
    }

    fun formatDuration(durationMillis: Long): String {
        if (durationMillis <= 0L) return "<1m"
        val totalMinutes = durationMillis / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0 -> "${hours}h ${minutes}m"
            totalMinutes > 0 -> "${totalMinutes}m"
            else -> "${(durationMillis / 1000L).coerceAtLeast(1L)}s"
        }
    }

    fun formatRelativeAge(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        if (timestampMillis <= 0L) return "Never"
        val diffSec = ((nowMillis - timestampMillis) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 3 -> "Just now"
            diffSec < 60 -> "${diffSec}s ago"
            diffSec < 3600 -> "${diffSec / 60}m ago"
            diffSec < 86_400 -> "${diffSec / 3600}h ago"
            else -> "${diffSec / 86_400}d ago"
        }
    }

    fun formatClockTime(timestampMillis: Long): String {
        if (timestampMillis <= 0L) return "—"
        val formatter = SimpleDateFormat("HH:mm:ss", Locale.US)
        return formatter.format(Date(timestampMillis))
    }

    fun formatShortClock(timestampMillis: Long): String {
        if (timestampMillis <= 0L) return "—"
        val formatter = SimpleDateFormat("HH:mm", Locale.US)
        return formatter.format(Date(timestampMillis))
    }

    fun formatCurrentMa(ma: Float?): String {
        if (ma == null || ma.isNaN()) return "—"
        val sign = if (ma > 0f) "+" else if (ma < 0f) "-" else ""
        return String.format(Locale.US, "%s%.0f mA", sign, abs(ma))
    }

    fun formatWatts(watts: Float?): String {
        if (watts == null || watts.isNaN()) return "—"
        return String.format(Locale.US, "%.2f W", abs(watts))
    }

    fun formatVolts(volts: Float?): String {
        if (volts == null || volts.isNaN()) return "—"
        return String.format(Locale.US, "%.2f V", volts)
    }
}
