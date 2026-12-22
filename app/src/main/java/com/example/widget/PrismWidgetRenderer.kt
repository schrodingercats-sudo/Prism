package com.example.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.example.MainActivity
import com.example.R
import com.example.model.BatteryChargeState
import com.example.model.BatterySnapshot
import com.example.model.CpuSnapshot
import com.example.model.DeviceInfoSnapshot
import com.example.model.DisplayMode
import com.example.model.MemoryPressure
import com.example.model.MemorySnapshot
import com.example.model.MetricResult
import com.example.model.NetworkSnapshot
import com.example.model.StorageSnapshot
import com.example.model.SystemSnapshot
import com.example.model.TelemetryFormatter
import com.example.model.ThemeMode
import com.example.model.WidgetConfig
import com.example.model.WidgetMetricKey
import com.example.model.WidgetSizePreset
import com.example.ui.theme.resolvePrismColors
import kotlin.math.roundToInt

object PrismWidgetRenderer {

    const val EXTRA_TARGET_SECTION = "extra_target_section"

    /**
     * Resolves the layout preset while honoring the launcher's configured provider preset.
     * Generous hysteresis prevents OEM launcher padding (such as OxygenOS reporting
     * ~190-220dp height on a 4x2 widget) from falsely upgrading Medium into a cropped Large.
     */
    fun resolveEffectivePreset(
        configuredPreset: WidgetSizePreset,
        widthDp: Int,
        heightDp: Int
    ): WidgetSizePreset {
        if (widthDp <= 0 || heightDp <= 0) return configuredPreset

        // Narrow widths always use the compact 2x2 layout so text never truncates.
        if (widthDp < 185) return WidgetSizePreset.SMALL_2X2

        return when (configuredPreset) {
            WidgetSizePreset.SMALL_2X2 -> when {
                widthDp >= 240 && heightDp >= 250 -> WidgetSizePreset.LARGE_4X4
                widthDp >= 240 -> WidgetSizePreset.MEDIUM_4X2
                else -> WidgetSizePreset.SMALL_2X2
            }
            WidgetSizePreset.MEDIUM_4X2 -> when {
                heightDp >= 320 -> WidgetSizePreset.EXTENDED_4X5
                heightDp >= 250 -> WidgetSizePreset.LARGE_4X4
                else -> WidgetSizePreset.MEDIUM_4X2
            }
            WidgetSizePreset.LARGE_4X4 -> when {
                heightDp < 195 -> WidgetSizePreset.MEDIUM_4X2
                heightDp >= 320 -> WidgetSizePreset.EXTENDED_4X5
                else -> WidgetSizePreset.LARGE_4X4
            }
            WidgetSizePreset.EXTENDED_4X5 -> when {
                heightDp < 195 -> WidgetSizePreset.MEDIUM_4X2
                heightDp < 275 -> WidgetSizePreset.LARGE_4X4
                else -> WidgetSizePreset.EXTENDED_4X5
            }
        }
    }

    /**
     * Builds a realistic RemoteViews preview for Android 15+ AppWidgetManager.setWidgetPreview().
     * Static sample data is used ONLY inside picker previews, never inside installed widgets.
     */
    fun buildPreviewRemoteViews(
        context: Context,
        preset: WidgetSizePreset
    ): RemoteViews {
        val sampleConfig = WidgetConfig(
            appWidgetId = -1,
            sizePreset = preset,
            themeMode = ThemeMode.AMOLED,
            backgroundOpacity = 1.0f,
            cornerRadiusDp = 24,
            showTimestamp = true
        )
        return buildRemoteViews(
            context = context,
            appWidgetId = -1,
            config = sampleConfig,
            snapshot = buildSamplePreviewSnapshot(),
            widthDp = 0,
            heightDp = 0,
            isPickerPreview = true
        )
    }

    fun buildRemoteViews(
        context: Context,
        appWidgetId: Int,
        config: WidgetConfig,
        snapshot: SystemSnapshot,
        widthDp: Int = 0,
        heightDp: Int = 0,
        isPickerPreview: Boolean = false,
        dynamicColorEnabled: Boolean = true
    ): RemoteViews {
        val effectivePreset = if (isPickerPreview) {
            config.sizePreset
        } else {
            resolveEffectivePreset(config.sizePreset, widthDp, heightDp)
        }

        val layoutRes = when (effectivePreset) {
            WidgetSizePreset.SMALL_2X2 -> R.layout.widget_prism_small
            WidgetSizePreset.MEDIUM_4X2 -> R.layout.widget_prism_medium
            WidgetSizePreset.LARGE_4X4 -> R.layout.widget_prism_large
            WidgetSizePreset.EXTENDED_4X5 -> R.layout.widget_prism_extended
        }

        val views = RemoteViews(context.packageName, layoutRes)
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val nightMode = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val isDark = when (config.themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK, ThemeMode.AMOLED -> true
            ThemeMode.SYSTEM -> nightMode
        }

        val palette = resolvePrismColors(
            themeMode = config.themeMode,
            systemDark = nightMode,
            context = if (isPickerPreview) null else context,
            dynamicColor = !isPickerPreview && dynamicColorEnabled
        ).let { base ->
            if (config.accentPreset != com.example.model.AccentPreset.PRISM_DEFAULT) {
                base.withAccentPreset(config.accentPreset)
            } else {
                base
            }
        }
        val baseFill = config.customBackgroundColor?.toInt() ?: when (config.themeMode) {
            ThemeMode.AMOLED -> Color.BLACK
            ThemeMode.LIGHT -> Color.WHITE
            ThemeMode.DARK -> Color.rgb(13, 13, 13)
            ThemeMode.SYSTEM -> if (nightMode) Color.BLACK else Color.WHITE
        }
        val alphaByte = (config.backgroundOpacity.coerceIn(0.45f, 1f) * 255f).roundToInt().coerceIn(115, 255)
        val fillColorInt = Color.argb(alphaByte, Color.red(baseFill), Color.green(baseFill), Color.blue(baseFill))
        val borderColorInt = if (isDark) Color.rgb(44, 44, 44) else Color.rgb(220, 220, 220)

        val primaryTextInt = if (isDark) Color.rgb(245, 245, 245) else Color.rgb(17, 17, 17)
        val secondaryTextInt = if (isDark) Color.rgb(168, 168, 168) else Color.rgb(85, 85, 85)
        val mutedTextInt = if (isDark) Color.rgb(117, 117, 117) else Color.rgb(128, 128, 128)
        val inactiveInt = if (isDark) Color.rgb(42, 42, 42) else Color.rgb(226, 226, 226)

        val memAccentInt = palette.memoryAccent.toArgb()
        val storageAccentInt = palette.storageAccent.toArgb()
        val netAccentInt = palette.networkAccent.toArgb()
        val battAccentInt = palette.batteryAccent.toArgb()
        val tempAccentInt = palette.temperatureAccent.toArgb()
        val warnAccentInt = palette.criticalWarning.toArgb()

        val renderW = if (widthDp > 0) widthDp else when (effectivePreset) {
            WidgetSizePreset.SMALL_2X2 -> 170
            else -> 340
        }
        val renderH = if (heightDp > 0) heightDp else when (effectivePreset) {
            WidgetSizePreset.SMALL_2X2 -> 170
            WidgetSizePreset.MEDIUM_4X2 -> 150
            WidgetSizePreset.LARGE_4X4 -> 290
            WidgetSizePreset.EXTENDED_4X5 -> 350
        }

        val bgBitmap = WidgetBitmapRenderer.renderCardBackground(
            widthPx = (renderW * density).roundToInt().coerceAtMost(960),
            heightPx = (renderH * density).roundToInt().coerceAtMost(1020),
            cornerRadiusPx = config.cornerRadiusDp.coerceIn(14, 32) * density,
            fillColorInt = fillColorInt,
            borderColorInt = borderColorInt,
            borderWidthPx = 1.0f * density,
            isDark = isDark,
            accentColorInt = memAccentInt
        )
        views.setImageViewBitmap(R.id.widget_card_bg, bgBitmap)

        views.setTextColor(R.id.widget_title, primaryTextInt)

        if (!isPickerPreview) {
            views.setOnClickPendingIntent(
                R.id.widget_root_container,
                createDashboardPendingIntent(context, appWidgetId * 10 + 1, "overview")
            )
            views.setOnClickPendingIntent(
                R.id.widget_refresh_btn,
                createRefreshPendingIntent(context, appWidgetId)
            )
        }

        val ramPct = snapshot.memory.utilizationPercent.value
        val storagePct = snapshot.storage.utilizationPercent.value
        val battPct = snapshot.battery.levelPercent.value
        val battTemp = snapshot.battery.temperatureCelsius.value
        val chargeState = snapshot.battery.chargeState.value
        val battColor = when {
            chargeState == BatteryChargeState.CHARGING -> netAccentInt
            (battPct ?: 100) <= 15 -> warnAccentInt
            (battPct ?: 100) <= 30 -> tempAccentInt
            else -> battAccentInt
        }
        val ramUsedText = TelemetryFormatter.formatBytes(snapshot.memory.usedBytes.value ?: -1L)
        val ramTotalText = TelemetryFormatter.formatBytes(snapshot.memory.totalBytes.value ?: -1L)
        val ramAvailText = TelemetryFormatter.formatBytes(snapshot.memory.availableBytes.value ?: -1L)
        val diskUsedText = TelemetryFormatter.formatBytes(snapshot.storage.usedBytes.value ?: -1L)
        val diskTotalText = TelemetryFormatter.formatBytes(snapshot.storage.totalBytes.value ?: -1L)

        when (effectivePreset) {
            WidgetSizePreset.SMALL_2X2 -> {
                views.setTextViewText(R.id.widget_title, context.getString(R.string.app_name))
                val m1 = config.visibleMetrics.getOrElse(0) { WidgetMetricKey.RAM }
                val m2 = config.visibleMetrics.getOrElse(1) { WidgetMetricKey.BATTERY }
                val m3 = config.visibleMetrics.getOrElse(2) { WidgetMetricKey.BATTERY_TEMP }

                bindSmallMetricRow(views, m1, snapshot, R.id.widget_small_label_1, R.id.widget_small_val_1, R.id.widget_small_bar_1, secondaryTextInt, primaryTextInt, inactiveInt, memAccentInt, storageAccentInt, battColor, tempAccentInt, netAccentInt, density)
                bindSmallMetricRow(views, m2, snapshot, R.id.widget_small_label_2, R.id.widget_small_val_2, R.id.widget_small_bar_2, secondaryTextInt, primaryTextInt, inactiveInt, memAccentInt, storageAccentInt, battColor, tempAccentInt, netAccentInt, density)
                bindSmallMetricRow(views, m3, snapshot, R.id.widget_small_label_3, R.id.widget_small_val_3, R.id.widget_small_bar_3, secondaryTextInt, tempAccentInt, inactiveInt, memAccentInt, storageAccentInt, battColor, tempAccentInt, netAccentInt, density)

                val footerText = if (isPickerPreview) {
                    "$ramUsedText / $ramTotalText · Preview"
                } else {
                    val timePart = if (config.showTimestamp) " · ${TelemetryFormatter.formatShortClock(snapshot.capturedAtMillis)}" else ""
                    "$ramUsedText / $ramTotalText$timePart"
                }
                views.setTextViewText(R.id.widget_timestamp, footerText)
                views.setTextColor(R.id.widget_timestamp, mutedTextInt)
            }

            WidgetSizePreset.MEDIUM_4X2 -> {
                bindHeaderTimestamp(views, config, snapshot, secondaryTextInt, isPickerPreview)
                bindFourMetricTiles(views, config, snapshot, secondaryTextInt, primaryTextInt, mutedTextInt, inactiveInt, memAccentInt, storageAccentInt, battColor, tempAccentInt, netAccentInt, density)

                views.setTextViewText(R.id.widget_strip_label, "Memory strip")
                views.setTextColor(R.id.widget_strip_label, secondaryTextInt)
                views.setTextViewText(
                    R.id.widget_strip_value,
                    if (snapshot.memory.availableBytes.isAvailable) "$ramAvailText free" else "—"
                )
                views.setTextColor(R.id.widget_strip_value, memAccentInt)
                views.setImageViewBitmap(
                    R.id.widget_memory_strip,
                    WidgetBitmapRenderer.renderMiniMemoryStrip(
                        widthPx = (300 * density).roundToInt(),
                        heightPx = (10 * density).roundToInt(),
                        cells = 28,
                        filledCells = snapshot.memory.filledCells(28),
                        filledColorInt = memAccentInt,
                        inactiveColorInt = inactiveInt
                    )
                )
            }

            WidgetSizePreset.LARGE_4X4, WidgetSizePreset.EXTENDED_4X5 -> {
                bindHeaderTimestamp(views, config, snapshot, secondaryTextInt, isPickerPreview)
                bindFourMetricTiles(views, config, snapshot, secondaryTextInt, primaryTextInt, mutedTextInt, inactiveInt, memAccentInt, storageAccentInt, battColor, tempAccentInt, netAccentInt, density)

                if (!isPickerPreview) {
                    views.setOnClickPendingIntent(
                        R.id.widget_memory_section,
                        createDashboardPendingIntent(context, appWidgetId * 10 + 2, "memory")
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_storage_row,
                        createDashboardPendingIntent(context, appWidgetId * 10 + 3, "storage")
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_battery_row,
                        createDashboardPendingIntent(context, appWidgetId * 10 + 4, "battery")
                    )
                }

                // Memory allocation grid panel
                views.setTextColor(R.id.widget_memory_heading, primaryTextInt)
                views.setTextViewText(R.id.widget_memory_ratio, "$ramUsedText of $ramTotalText")
                views.setTextColor(R.id.widget_memory_ratio, secondaryTextInt)

                val cols = if (config.displayMode == DisplayMode.COMPACT) 16 else config.gridDensity.columns
                val rows = if (config.displayMode == DisplayMode.COMPACT) 8 else config.gridDensity.rows
                val filled = snapshot.memory.filledCells(cols * rows)

                views.setImageViewBitmap(
                    R.id.widget_memory_grid,
                    WidgetBitmapRenderer.renderMemoryGrid(
                        widthPx = (220 * density).roundToInt(),
                        heightPx = (104 * density).roundToInt(),
                        columns = cols,
                        rows = rows,
                        filledCells = filled,
                        filledColorInt = memAccentInt,
                        inactiveColorInt = inactiveInt,
                        warningThresholdFraction = snapshot.memory.warningThresholdFraction(),
                        warningColorInt = tempAccentInt
                    )
                )

                views.setTextViewText(R.id.widget_legend_used, "■ Used  $ramUsedText")
                views.setTextColor(R.id.widget_legend_used, memAccentInt)
                views.setTextViewText(R.id.widget_legend_avail, "□ Avail $ramAvailText")
                views.setTextColor(R.id.widget_legend_avail, secondaryTextInt)
                views.setTextViewText(
                    R.id.widget_legend_pressure,
                    "● ${snapshot.memory.pressure.value?.label ?: "—"} (${TelemetryFormatter.formatPercent(ramPct)})"
                )
                views.setTextColor(R.id.widget_legend_pressure, battAccentInt)
                val thresholdBytes = snapshot.memory.thresholdBytes.value
                views.setTextViewText(
                    R.id.widget_legend_threshold,
                    if (thresholdBytes != null) "Low < ${TelemetryFormatter.formatBytes(thresholdBytes)}" else ""
                )
                views.setTextColor(R.id.widget_legend_threshold, tempAccentInt)

                // Independent Storage & Battery bars
                views.setTextViewText(R.id.widget_storage_label, "Internal storage")
                views.setTextColor(R.id.widget_storage_label, secondaryTextInt)
                views.setTextViewText(
                    R.id.widget_storage_value,
                    "$diskUsedText / $diskTotalText (${TelemetryFormatter.formatPercent(storagePct)})"
                )
                views.setTextColor(R.id.widget_storage_value, primaryTextInt)
                views.setImageViewBitmap(
                    R.id.widget_storage_bar,
                    WidgetBitmapRenderer.renderSegmentedBar(
                        widthPx = (300 * density).roundToInt(),
                        heightPx = (6 * density).roundToInt(),
                        segments = listOf(WidgetBarSegment((storagePct ?: 0f) / 100f, storageAccentInt)),
                        trackColorInt = inactiveInt,
                        gapPx = 0f
                    )
                )

                views.setTextViewText(
                    R.id.widget_battery_label,
                    "Battery · ${chargeState?.label ?: "—"}"
                )
                views.setTextColor(R.id.widget_battery_label, secondaryTextInt)
                views.setTextViewText(
                    R.id.widget_battery_value,
                    "${battPct?.let { "$it%" } ?: "—"} · ${TelemetryFormatter.formatTemperature(battTemp)}"
                )
                views.setTextColor(R.id.widget_battery_value, primaryTextInt)
                views.setImageViewBitmap(
                    R.id.widget_battery_bar,
                    WidgetBitmapRenderer.renderSegmentedBar(
                        widthPx = (300 * density).roundToInt(),
                        heightPx = (6 * density).roundToInt(),
                        segments = listOf(WidgetBarSegment((battPct ?: 0) / 100f, battColor)),
                        trackColorInt = inactiveInt,
                        gapPx = 0f
                    )
                )

                if (effectivePreset == WidgetSizePreset.EXTENDED_4X5) {
                    if (!isPickerPreview) {
                        views.setOnClickPendingIntent(
                            R.id.widget_extended_section,
                            createDashboardPendingIntent(context, appWidgetId * 10 + 5, "network")
                        )
                    }
                    val down = snapshot.network.downloadBytesPerSec.value
                    val up = snapshot.network.uploadBytesPerSec.value
                    val conn = snapshot.network.connectionType.value ?: "Network"
                    val netSummary = if (down != null && up != null) {
                        "$conn  ↓ ${TelemetryFormatter.formatThroughput(down)}  ↑ ${TelemetryFormatter.formatThroughput(up)}"
                    } else {
                        "$conn  ·  RX ${TelemetryFormatter.formatBytes(snapshot.network.totalRxSinceBootBytes.value ?: -1L)}"
                    }
                    views.setTextViewText(R.id.widget_network_summary, netSummary)
                    views.setTextColor(R.id.widget_network_summary, netAccentInt)

                    views.setTextViewText(
                        R.id.widget_uptime_summary,
                        "Up ${TelemetryFormatter.formatUptime(snapshot.deviceInfo.uptimeMillis.value)}"
                    )
                    views.setTextColor(R.id.widget_uptime_summary, primaryTextInt)

                    val ageLabel = if (isPickerPreview) {
                        "Net sample collected at 09:41 (Preview)"
                    } else {
                        "Net sample collected at ${TelemetryFormatter.formatShortClock(snapshot.network.sampleTimestampMillis)} (${TelemetryFormatter.formatRelativeAge(snapshot.network.sampleTimestampMillis)})"
                    }
                    views.setTextViewText(R.id.widget_network_age, ageLabel)
                    views.setTextColor(R.id.widget_network_age, mutedTextInt)
                }
            }
        }

        return views
    }

    private fun bindHeaderTimestamp(
        views: RemoteViews,
        config: WidgetConfig,
        snapshot: SystemSnapshot,
        secondaryTextInt: Int,
        isPickerPreview: Boolean
    ) {
        if (config.showTimestamp) {
            views.setViewVisibility(R.id.widget_timestamp, View.VISIBLE)
            views.setTextViewText(
                R.id.widget_timestamp,
                if (isPickerPreview) "09:41" else TelemetryFormatter.formatShortClock(snapshot.capturedAtMillis)
            )
            views.setTextColor(R.id.widget_timestamp, secondaryTextInt)
        } else {
            views.setViewVisibility(R.id.widget_timestamp, View.GONE)
        }
    }

    private fun bindFourMetricTiles(
        views: RemoteViews,
        config: WidgetConfig,
        snapshot: SystemSnapshot,
        labelColor: Int,
        valueColor: Int,
        subColor: Int,
        inactiveInt: Int,
        memAccentInt: Int,
        storageAccentInt: Int,
        battColor: Int,
        tempAccentInt: Int,
        netAccentInt: Int,
        density: Float
    ) {
        val topFour = listOf(
            config.visibleMetrics.getOrElse(0) { WidgetMetricKey.RAM },
            config.visibleMetrics.getOrElse(1) { WidgetMetricKey.STORAGE },
            config.visibleMetrics.getOrElse(2) { WidgetMetricKey.BATTERY },
            config.visibleMetrics.getOrElse(3) { WidgetMetricKey.BATTERY_TEMP }
        )
        val tileIds = listOf(
            Triple(R.id.widget_col_label_1, R.id.widget_col_val_1, R.id.widget_col_bar_1) to R.id.widget_col_sub_1,
            Triple(R.id.widget_col_label_2, R.id.widget_col_val_2, R.id.widget_col_bar_2) to R.id.widget_col_sub_2,
            Triple(R.id.widget_col_label_3, R.id.widget_col_val_3, R.id.widget_col_bar_3) to R.id.widget_col_sub_3,
            Triple(R.id.widget_col_label_4, R.id.widget_col_val_4, R.id.widget_col_bar_4) to R.id.widget_col_sub_4
        )
        tileIds.forEachIndexed { idx, (ids, subId) ->
            val key = topFour[idx]
            val metric = formatMetricTile(key, snapshot)
            val color = when (key) {
                WidgetMetricKey.RAM -> memAccentInt
                WidgetMetricKey.STORAGE -> storageAccentInt
                WidgetMetricKey.BATTERY -> battColor
                WidgetMetricKey.BATTERY_TEMP -> tempAccentInt
                WidgetMetricKey.NETWORK -> netAccentInt
                WidgetMetricKey.UPTIME -> labelColor
            }
            views.setTextViewText(ids.first, metric.label)
            views.setTextColor(ids.first, labelColor)
            views.setTextViewText(ids.second, metric.value)
            views.setTextColor(ids.second, valueColor)
            views.setTextViewText(subId, metric.subtitle)
            views.setTextColor(subId, subColor)
            views.setImageViewBitmap(
                ids.third,
                WidgetBitmapRenderer.renderSegmentedBar(
                    widthPx = (96 * density).roundToInt(),
                    heightPx = (5 * density).roundToInt(),
                    segments = listOf(WidgetBarSegment(metric.fraction.coerceIn(0f, 1f), color)),
                    trackColorInt = inactiveInt,
                    gapPx = 0f
                )
            )
        }
    }

    private fun bindSmallMetricRow(
        views: RemoteViews,
        key: WidgetMetricKey,
        snapshot: SystemSnapshot,
        labelId: Int,
        valId: Int,
        barId: Int,
        labelColor: Int,
        valueColor: Int,
        inactiveInt: Int,
        memAccentInt: Int,
        storageAccentInt: Int,
        battColor: Int,
        tempAccentInt: Int,
        netAccentInt: Int,
        density: Float
    ) {
        val metric = formatMetricTile(key, snapshot)
        val color = when (key) {
            WidgetMetricKey.RAM -> memAccentInt
            WidgetMetricKey.STORAGE -> storageAccentInt
            WidgetMetricKey.BATTERY -> battColor
            WidgetMetricKey.BATTERY_TEMP -> tempAccentInt
            WidgetMetricKey.NETWORK -> netAccentInt
            WidgetMetricKey.UPTIME -> labelColor
        }
        views.setTextViewText(labelId, metric.label)
        views.setTextColor(labelId, labelColor)
        views.setTextViewText(valId, metric.value)
        views.setTextColor(valId, valueColor)
        views.setImageViewBitmap(
            barId,
            WidgetBitmapRenderer.renderSegmentedBar(
                widthPx = (160 * density).roundToInt(),
                heightPx = (5 * density).roundToInt(),
                segments = listOf(WidgetBarSegment(metric.fraction.coerceIn(0f, 1f), color)),
                trackColorInt = inactiveInt,
                gapPx = 0f
            )
        )
    }

    private data class MetricTileData(
        val label: String,
        val value: String,
        val subtitle: String,
        val fraction: Float
    )

    private fun formatMetricTile(key: WidgetMetricKey, snapshot: SystemSnapshot): MetricTileData {
        return when (key) {
            WidgetMetricKey.RAM -> {
                val pct = snapshot.memory.utilizationPercent.value
                val used = snapshot.memory.usedBytes.value?.let { TelemetryFormatter.formatBytes(it) } ?: "—"
                MetricTileData("RAM", TelemetryFormatter.formatPercent(pct), used, (pct ?: 0f) / 100f)
            }
            WidgetMetricKey.STORAGE -> {
                val pct = snapshot.storage.utilizationPercent.value
                val used = snapshot.storage.usedBytes.value?.let { TelemetryFormatter.formatBytes(it) } ?: "—"
                MetricTileData("Storage", TelemetryFormatter.formatPercent(pct), used, (pct ?: 0f) / 100f)
            }
            WidgetMetricKey.BATTERY -> {
                val pct = snapshot.battery.levelPercent.value
                val state = snapshot.battery.chargeState.value?.label ?: "—"
                MetricTileData("Battery", pct?.let { "$it%" } ?: "—", state, (pct ?: 0) / 100f)
            }
            WidgetMetricKey.BATTERY_TEMP -> {
                val temp = snapshot.battery.temperatureCelsius.value
                val sub = when {
                    temp == null -> "—"
                    temp >= 42f -> "Warm"
                    temp >= 37f -> "Moderate"
                    else -> "Optimal"
                }
                MetricTileData("Temp", TelemetryFormatter.formatTemperature(temp), sub, ((temp ?: 0f) / 60f).coerceIn(0f, 1f))
            }
            WidgetMetricKey.NETWORK -> {
                val down = snapshot.network.downloadBytesPerSec.value
                val text = down?.let { TelemetryFormatter.formatThroughput(it) }
                    ?: snapshot.network.connectionType.value ?: "—"
                MetricTileData("Net", text, snapshot.network.connectionType.value ?: "Offline", if (snapshot.network.isConnected) 0.55f else 0f)
            }
            WidgetMetricKey.UPTIME -> {
                val up = snapshot.deviceInfo.uptimeMillis.value
                MetricTileData("Uptime", TelemetryFormatter.formatUptime(up), "Active", 0.35f)
            }
        }
    }

    private fun buildSamplePreviewSnapshot(): SystemSnapshot {
        val now = System.currentTimeMillis()
        val gb = 1024L * 1024L * 1024L
        val mb = 1024L * 1024L
        return SystemSnapshot(
            capturedAtMillis = now,
            memory = MemorySnapshot(
                totalBytes = MetricResult.available(8 * gb, "B", "preview"),
                usedBytes = MetricResult.available((5.4 * gb).toLong(), "B", "preview"),
                availableBytes = MetricResult.available((2.6 * gb).toLong(), "B", "preview"),
                utilizationPercent = MetricResult.available(68f, "%", "preview"),
                thresholdBytes = MetricResult.available(432 * mb, "B", "preview"),
                lowMemory = MetricResult.available(false, "", "preview"),
                pressure = MetricResult.available(MemoryPressure.NORMAL, "", "preview")
            ),
            storage = StorageSnapshot(
                totalBytes = MetricResult.available(232 * gb, "B", "preview"),
                usedBytes = MetricResult.available(142 * gb, "B", "preview"),
                availableBytes = MetricResult.available(90 * gb, "B", "preview"),
                utilizationPercent = MetricResult.available(61f, "%", "preview"),
                categories = MetricResult.unavailable("preview")
            ),
            battery = BatterySnapshot(
                levelPercent = MetricResult.available(84, "%", "preview"),
                chargeState = MetricResult.available(BatteryChargeState.DISCHARGING, "", "preview"),
                chargeSource = MetricResult.available("Battery", "", "preview"),
                temperatureCelsius = MetricResult.available(33.2f, "°C", "preview"),
                voltageVolts = MetricResult.available(4.09f, "V", "preview"),
                currentMilliamps = MetricResult.unavailable("preview"),
                estimatedPowerWatts = MetricResult.unavailable("preview"),
                technology = MetricResult.available("Li-ion", "", "preview"),
                healthCondition = MetricResult.available("Good", "", "preview"),
                cycleCount = MetricResult.unavailable("preview")
            ),
            cpu = CpuSnapshot(
                architecture = MetricResult.available("aarch64", "", "preview"),
                supportedAbis = MetricResult.available(listOf("arm64-v8a"), "", "preview"),
                logicalCores = MetricResult.available(8, "", "preview"),
                socManufacturer = MetricResult.unavailable("preview"),
                socModel = MetricResult.unavailable("preview"),
                systemCpuUtilizationPercent = MetricResult.restricted("preview"),
                appProcessCpuPercent = MetricResult.available(4.2f, "%", "preview"),
                appElapsedCpuMillis = MetricResult.available(1_200L, "ms", "preview"),
                coreFrequencies = emptyList(),
                thermalStatus = MetricResult.available("None", "", "preview")
            ),
            network = NetworkSnapshot(
                connectionType = MetricResult.available("Wi-Fi", "", "preview"),
                isConnected = true,
                isMetered = MetricResult.available(false, "", "preview"),
                downloadBytesPerSec = MetricResult.available(4.2f * mb, "B/s", "preview"),
                uploadBytesPerSec = MetricResult.available(680f * 1024f, "B/s", "preview"),
                totalRxSinceBootBytes = MetricResult.available(12 * gb, "B", "preview"),
                totalTxSinceBootBytes = MetricResult.available(2 * gb, "B", "preview"),
                sampleTimestampMillis = now
            ),
            deviceInfo = DeviceInfoSnapshot(
                manufacturer = MetricResult.available("Prism", "", "preview"),
                model = MetricResult.available("Preview", "", "preview"),
                androidVersion = MetricResult.available("16", "", "preview"),
                apiLevel = MetricResult.available(36, "", "preview"),
                securityPatch = MetricResult.unavailable("preview"),
                processorSummary = MetricResult.available("aarch64 · 8 cores", "", "preview"),
                totalPhysicalRamBytes = MetricResult.available(8 * gb, "B", "preview"),
                displayResolution = MetricResult.unavailable("preview"),
                refreshRateHz = MetricResult.available(120f, "Hz", "preview"),
                uptimeMillis = MetricResult.available(((2 * 24 + 6) * 3600L) * 1000L, "ms", "preview"),
                thermalStatus = MetricResult.available("None", "", "preview")
            )
        )
    }

    private fun createDashboardPendingIntent(context: Context, requestCode: Int, section: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_TARGET_SECTION, section)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createRefreshPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
        val intent = Intent(context, LargeSystemWidgetProvider::class.java).apply {
            action = SystemWidgetProvider.ACTION_REFRESH_WIDGET
            putExtra(SystemWidgetProvider.EXTRA_WIDGET_ID, appWidgetId)
        }
        return PendingIntent.getBroadcast(
            context,
            appWidgetId + 50_000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
