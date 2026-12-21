package com.example.monitor

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import com.example.model.BatteryChargeState
import com.example.model.BatterySnapshot
import com.example.model.MetricResult
import kotlin.math.abs

class BatteryMonitor(private val context: Context) {

    fun sample(): BatterySnapshot {
        val now = System.currentTimeMillis()
        val intentSource = "ACTION_BATTERY_CHANGED"
        val managerSource = "BatteryManager"

        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

        val levelRaw = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scaleRaw = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val levelPct = if (levelRaw >= 0 && scaleRaw > 0) {
            ((levelRaw * 100f) / scaleRaw.toFloat()).toInt().coerceIn(0, 100)
        } else {
            val propCap = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            if (propCap != null && propCap in 0..100) propCap else null
        }

        val statusRaw = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val chargeState = when (statusRaw) {
            BatteryManager.BATTERY_STATUS_CHARGING -> BatteryChargeState.CHARGING
            BatteryManager.BATTERY_STATUS_DISCHARGING -> BatteryChargeState.DISCHARGING
            BatteryManager.BATTERY_STATUS_FULL -> BatteryChargeState.FULL
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> BatteryChargeState.NOT_CHARGING
            else -> null
        }

        val pluggedRaw = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1) ?: -1
        val chargeSource = when {
            pluggedRaw == 0 -> "Battery"
            pluggedRaw == BatteryManager.BATTERY_PLUGGED_AC -> "AC adapter"
            pluggedRaw == BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            pluggedRaw == BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                pluggedRaw == BatteryManager.BATTERY_PLUGGED_DOCK -> "Dock"
            pluggedRaw > 0 -> "External power"
            else -> null
        }

        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val tempCelsius = if (tempTenths != Int.MIN_VALUE && tempTenths > -500 && tempTenths < 1500) {
            tempTenths / 10f
        } else {
            null
        }

        val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val voltageVolts = if (voltageMv > 0) {
            if (voltageMv > 100) voltageMv / 1000f else voltageMv.toFloat()
        } else {
            null
        }

        val currentMicroAmps = runCatching {
            batteryManager?.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        }.getOrNull()

        val currentMa: Float? = if (
            currentMicroAmps != null &&
            currentMicroAmps != Long.MIN_VALUE &&
            currentMicroAmps != Int.MIN_VALUE.toLong() &&
            currentMicroAmps != 0L
        ) {
            // Standard Android contract reports microamperes; convert to milliamperes.
            currentMicroAmps.toFloat() / 1000f
        } else {
            null
        }

        val estimatedWatts: Float? = if (voltageVolts != null && currentMa != null) {
            voltageVolts * (abs(currentMa) / 1000f)
        } else {
            null
        }

        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.takeIf { it.isNotBlank() }

        val healthRaw = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1) ?: -1
        val healthLabel = when (healthRaw) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over voltage"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            BatteryManager.BATTERY_HEALTH_UNKNOWN -> "Unknown"
            else -> null
        }

        val cycleCountResult = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val cycles = intent?.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1) ?: -1
            if (cycles >= 0) {
                MetricResult.available(cycles, "cycles", "BatteryManager.EXTRA_CYCLE_COUNT", now)
            } else {
                MetricResult.unavailable(
                    "BatteryManager.EXTRA_CYCLE_COUNT",
                    "Not exposed by this device's battery controller.",
                    now
                )
            }
        } else {
            MetricResult.unsupported(
                "BatteryManager.EXTRA_CYCLE_COUNT",
                "Official battery cycle count requires Android 14 (API 34)+.",
                now
            )
        }

        return BatterySnapshot(
            levelPercent = if (levelPct != null) {
                MetricResult.available(levelPct, "%", intentSource, now)
            } else {
                MetricResult.unavailable(intentSource, "Battery level unavailable.", now)
            },
            chargeState = if (chargeState != null) {
                MetricResult.available(chargeState, "", intentSource, now)
            } else {
                MetricResult.unavailable(intentSource, null, now)
            },
            chargeSource = if (chargeSource != null) {
                MetricResult.available(chargeSource, "", intentSource, now)
            } else {
                MetricResult.unavailable(intentSource, null, now)
            },
            temperatureCelsius = if (tempCelsius != null) {
                MetricResult.available(tempCelsius, "°C", "$intentSource (battery sensor)", now)
            } else {
                MetricResult.unavailable(intentSource, "Battery temperature sensor unavailable.", now)
            },
            voltageVolts = if (voltageVolts != null) {
                MetricResult.available(voltageVolts, "V", intentSource, now)
            } else {
                MetricResult.unavailable(intentSource, null, now)
            },
            currentMilliamps = if (currentMa != null) {
                MetricResult.available(currentMa, "mA", "$managerSource.CURRENT_NOW", now)
            } else {
                MetricResult.unavailable(
                    "$managerSource.CURRENT_NOW",
                    "Current flow sensor not supported on this device.",
                    now
                )
            },
            estimatedPowerWatts = if (estimatedWatts != null) {
                MetricResult.available(estimatedWatts, "W", "Derived (V × |I|)", now)
            } else {
                MetricResult.unavailable(
                    "Derived (V × |I|)",
                    "Requires both valid voltage and current flow readings.",
                    now
                )
            },
            technology = if (tech != null) {
                MetricResult.available(tech, "", intentSource, now)
            } else {
                MetricResult.unavailable(intentSource, null, now)
            },
            healthCondition = if (healthLabel != null) {
                MetricResult.available(
                    value = healthLabel,
                    unit = "",
                    source = intentSource,
                    timestampMillis = now,
                    detailMessage = "OS-reported condition (not remaining maximum wear capacity %)."
                )
            } else {
                MetricResult.unavailable(intentSource, null, now)
            },
            cycleCount = cycleCountResult
        )
    }
}
