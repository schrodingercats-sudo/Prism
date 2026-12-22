package com.example.model

import org.json.JSONArray
import org.json.JSONObject

enum class ThemeMode(val label: String) {
    DARK("Black"),
    AMOLED("AMOLED Black"),
    LIGHT("White"),
    SYSTEM("System")
}

enum class WidgetSizePreset(
    val label: String,
    val gridTag: String,
    val defaultGridCols: Int,
    val defaultGridRows: Int
) {
    SMALL_2X2("Small", "2×2", 10, 5),
    MEDIUM_4X2("Medium", "4×2", 16, 4),
    LARGE_4X4("Large", "4×4", 20, 10),
    EXTENDED_4X5("Extended", "4×5", 20, 10)
}

enum class GridDensity(val label: String, val columns: Int, val rows: Int) {
    COMPACT("Compact (12×6)", 12, 6),
    STANDARD("Standard (20×10)", 20, 10),
    DENSE("Dense (24×10)", 24, 10)
}

enum class DisplayMode(val label: String) {
    COMPACT("Compact"),
    DETAILED("Detailed")
}

enum class WidgetMetricKey(val label: String, val shortLabel: String) {
    RAM("RAM usage", "RAM"),
    STORAGE("Storage", "Storage"),
    BATTERY("Battery", "Battery"),
    BATTERY_TEMP("Battery temp", "Temp"),
    NETWORK("Network", "Net"),
    UPTIME("Uptime", "Uptime")
}

enum class AccentPreset(
    val label: String,
    val memoryHex: Long,
    val storageHex: Long,
    val networkHex: Long,
    val batteryHex: Long,
    val tempHex: Long
) {
    PRISM_DEFAULT(
        label = "Neutral",
        memoryHex = 0xFFD4D8E0,
        storageHex = 0xFF9EA5B4,
        networkHex = 0xFF6BC9B8,
        batteryHex = 0xFF81C784,
        tempHex = 0xFFF2AC63
    ),
    COOL_SLATE(
        label = "Cool Slate",
        memoryHex = 0xFF60A5FA,
        storageHex = 0xFF8E9AAF,
        networkHex = 0xFF34D399,
        batteryHex = 0xFF4ADE80,
        tempHex = 0xFFFBBF24
    ),
    MONOCHROME_INK(
        label = "Monochrome",
        memoryHex = 0xFFD4D4D8,
        storageHex = 0xFFA1A1AA,
        networkHex = 0xFFE4E4E7,
        batteryHex = 0xFF8BCB88,
        tempHex = 0xFFF2AC63
    ),
    AMBER_STUDIO(
        label = "Amber Studio",
        memoryHex = 0xFFF2AC63,
        storageHex = 0xFFE88D67,
        networkHex = 0xFF5DD6C0,
        batteryHex = 0xFF8BCB88,
        tempHex = 0xFFF07878
    )
}

data class WidgetConfig(
    val appWidgetId: Int,
    val sizePreset: WidgetSizePreset = WidgetSizePreset.LARGE_4X4,
    val visibleMetrics: List<WidgetMetricKey> = listOf(
        WidgetMetricKey.RAM,
        WidgetMetricKey.STORAGE,
        WidgetMetricKey.BATTERY,
        WidgetMetricKey.BATTERY_TEMP,
        WidgetMetricKey.NETWORK,
        WidgetMetricKey.UPTIME
    ),
    val themeMode: ThemeMode = ThemeMode.DARK,
    val customBackgroundColor: Long? = null,
    val backgroundOpacity: Float = 1.0f,
    val accentPreset: AccentPreset = AccentPreset.PRISM_DEFAULT,
    val cornerRadiusDp: Int = 22,
    val gridDensity: GridDensity = GridDensity.STANDARD,
    val displayMode: DisplayMode = DisplayMode.DETAILED,
    val showTimestamp: Boolean = true,
    val updateIntervalMinutes: Int = 15
) {
    fun toJson(): String {
        val obj = JSONObject()
        obj.put("appWidgetId", appWidgetId)
        obj.put("sizePreset", sizePreset.name)
        val arr = JSONArray()
        visibleMetrics.forEach { arr.put(it.name) }
        obj.put("visibleMetrics", arr)
        obj.put("themeMode", themeMode.name)
        if (customBackgroundColor != null) {
            obj.put("customBackgroundColor", customBackgroundColor)
        }
        obj.put("backgroundOpacity", backgroundOpacity.toDouble())
        obj.put("accentPreset", accentPreset.name)
        obj.put("cornerRadiusDp", cornerRadiusDp)
        obj.put("gridDensity", gridDensity.name)
        obj.put("displayMode", displayMode.name)
        obj.put("showTimestamp", showTimestamp)
        obj.put("updateIntervalMinutes", updateIntervalMinutes)
        return obj.toString()
    }

    companion object {
        fun fromJson(json: String, fallbackWidgetId: Int): WidgetConfig {
            return runCatching {
                val obj = JSONObject(json)
                val metricsJson = obj.optJSONArray("visibleMetrics")
                val metrics = mutableListOf<WidgetMetricKey>()
                if (metricsJson != null) {
                    for (i in 0 until metricsJson.length()) {
                        runCatching { WidgetMetricKey.valueOf(metricsJson.getString(i)) }
                            .getOrNull()
                            ?.let { metrics.add(it) }
                    }
                }
                WidgetConfig(
                    appWidgetId = obj.optInt("appWidgetId", fallbackWidgetId),
                    sizePreset = runCatching {
                        WidgetSizePreset.valueOf(obj.optString("sizePreset", WidgetSizePreset.LARGE_4X4.name))
                    }.getOrDefault(WidgetSizePreset.LARGE_4X4),
                    visibleMetrics = metrics.ifEmpty {
                        listOf(
                            WidgetMetricKey.RAM,
                            WidgetMetricKey.STORAGE,
                            WidgetMetricKey.BATTERY,
                            WidgetMetricKey.BATTERY_TEMP,
                            WidgetMetricKey.NETWORK,
                            WidgetMetricKey.UPTIME
                        )
                    },
                    themeMode = runCatching {
                        ThemeMode.valueOf(obj.optString("themeMode", ThemeMode.DARK.name))
                    }.getOrDefault(ThemeMode.DARK),
                    customBackgroundColor = if (obj.has("customBackgroundColor")) {
                        obj.getLong("customBackgroundColor")
                    } else {
                        null
                    },
                    backgroundOpacity = obj.optDouble("backgroundOpacity", 1.0).toFloat().coerceIn(0.35f, 1.0f),
                    accentPreset = runCatching {
                        AccentPreset.valueOf(obj.optString("accentPreset", AccentPreset.PRISM_DEFAULT.name))
                    }.getOrDefault(AccentPreset.PRISM_DEFAULT),
                    cornerRadiusDp = obj.optInt("cornerRadiusDp", 22).coerceIn(8, 28),
                    gridDensity = runCatching {
                        GridDensity.valueOf(obj.optString("gridDensity", GridDensity.STANDARD.name))
                    }.getOrDefault(GridDensity.STANDARD),
                    displayMode = runCatching {
                        DisplayMode.valueOf(obj.optString("displayMode", DisplayMode.DETAILED.name))
                    }.getOrDefault(DisplayMode.DETAILED),
                    showTimestamp = obj.optBoolean("showTimestamp", true),
                    updateIntervalMinutes = obj.optInt("updateIntervalMinutes", 15)
                )
            }.getOrDefault(WidgetConfig(appWidgetId = fallbackWidgetId))
        }
    }
}

enum class GlassIntensity(val label: String) {
    SUBTLE("Subtle"),
    BALANCED("Balanced"),
    BOLD("Bold")
}

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = true,
    val dashboardSamplingSeconds: Int = 2,
    val glassIntensity: GlassIntensity = GlassIntensity.BOLD,
    val reducedMotion: Boolean = false,
    val hapticFeedback: Boolean = true,
    val defaultWidgetConfig: WidgetConfig = WidgetConfig(appWidgetId = 0)
)
