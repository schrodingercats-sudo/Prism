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
import com.example.model.DisplayMode
import com.example.model.SystemSnapshot
import com.example.model.TelemetryFormatter
import com.example.model.WidgetConfig
import com.example.model.WidgetMetricKey
import com.example.model.WidgetSizePreset
import com.example.ui.theme.resolvePrismColors
import kotlin.math.roundToInt

object PrismWidgetRenderer {

    const val EXTRA_TARGET_SECTION = "extra_target_section"

    fun resolveEffectivePreset(
        configuredPreset: WidgetSizePreset,
        widthDp: Int,
        heightDp: Int
    ): WidgetSizePreset {
        if (widthDp <= 0 || heightDp <= 0) return configuredPreset
        return when {
            widthDp < 200 -> WidgetSizePreset.SMALL_2X2
            heightDp < 185 -> WidgetSizePreset.MEDIUM_4X2
            heightDp < 290 -> WidgetSizePreset.LARGE_4X4
            else -> WidgetSizePreset.EXTENDED_4X5
        }
    }

    fun buildRemoteViews(
        context: Context,
        appWidgetId: Int,
        config: WidgetConfig,
        snapshot: SystemSnapshot,
        widthDp: Int = 0,
        heightDp: Int = 0
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_prism_root)
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val nightMode = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        val palette = resolvePrismColors(config.themeMode, nightMode).withAccentPreset(config.accentPreset)
        val baseFill = config.customBackgroundColor?.toInt() ?: palette.cardBackground.toArgb()
        val alphaByte = (config.backgroundOpacity.coerceIn(0.35f, 1f) * 255f).roundToInt().coerceIn(89, 255)
        val fillColorInt = Color.argb(alphaByte, Color.red(baseFill), Color.green(baseFill), Color.blue(baseFill))
        val borderColorInt = palette.cardBorder.toArgb()
        val primaryTextInt = palette.primaryText.toArgb()
        val secondaryTextInt = palette.secondaryText.toArgb()
        val mutedTextInt = palette.mutedText.toArgb()
        val inactiveInt = palette.inactiveBlock.toArgb()
        val memAccentInt = palette.memoryAccent.toArgb()
        val storageAccentInt = palette.storageAccent.toArgb()
        val netAccentInt = palette.networkAccent.toArgb()
        val battAccentInt = palette.batteryAccent.toArgb()
        val tempAccentInt = palette.temperatureAccent.toArgb()
        val warnAccentInt = palette.criticalWarning.toArgb()

        val effectivePreset = resolveEffectivePreset(config.sizePreset, widthDp, heightDp)
        val renderW = (if (widthDp > 0) widthDp else when (effectivePreset) {
            WidgetSizePreset.SMALL_2X2 -> 160
            else -> 320
        })
        val renderH = (if (heightDp > 0) heightDp else when (effectivePreset) {
            WidgetSizePreset.SMALL_2X2 -> 150
            WidgetSizePreset.MEDIUM_4X2 -> 140
            WidgetSizePreset.LARGE_4X4 -> 270
            WidgetSizePreset.EXTENDED_4X5 -> 340
        })

        // Render card background with exact corner radius, opacity & hairline border
        val bgBitmap = WidgetBitmapRenderer.renderCardBackground(
            widthPx = (renderW * density).roundToInt().coerceAtMost(900),
            heightPx = (renderH * density).roundToInt().coerceAtMost(960),
            cornerRadiusPx = config.cornerRadiusDp * density,
            fillColorInt = fillColorInt,
            borderColorInt = borderColorInt,
            borderWidthPx = 1f * density
        )
        views.setImageViewBitmap(R.id.widget_card_bg, bgBitmap)

        // Header text & colors
        views.setTextViewText(
            R.id.widget_title,
            if (effectivePreset == WidgetSizePreset.SMALL_2X2) "Prism" else context.getString(R.string.section_system_overview)
        )
        views.setTextColor(R.id.widget_title, primaryTextInt)

        if (config.showTimestamp) {
            views.setViewVisibility(R.id.widget_timestamp, View.VISIBLE)
            views.setTextViewText(R.id.widget_timestamp, TelemetryFormatter.formatShortClock(snapshot.capturedAtMillis))
            views.setTextColor(R.id.widget_timestamp, secondaryTextInt)
        } else {
            views.setViewVisibility(R.id.widget_timestamp, View.GONE)
        }

        // Click intents: root -> overview, sections -> deep link, refresh -> immediate broadcast
        views.setOnClickPendingIntent(
            R.id.widget_root_container,
            createDashboardPendingIntent(context, appWidgetId * 10 + 1, "overview")
        )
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
        views.setOnClickPendingIntent(
            R.id.widget_extended_section,
            createDashboardPendingIntent(context, appWidgetId * 10 + 5, "network")
        )
        views.setOnClickPendingIntent(
            R.id.widget_refresh_btn,
            createRefreshPendingIntent(context, appWidgetId)
        )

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

        // Reset section visibilities
        views.setViewVisibility(R.id.widget_small_stack, View.GONE)
        views.setViewVisibility(R.id.widget_overview_strip, View.GONE)
        views.setViewVisibility(R.id.widget_memory_section, View.GONE)
        views.setViewVisibility(R.id.widget_storage_battery_section, View.GONE)
        views.setViewVisibility(R.id.widget_extended_section, View.GONE)

        if (effectivePreset == WidgetSizePreset.SMALL_2X2) {
            views.setViewVisibility(R.id.widget_small_stack, View.VISIBLE)
            val m1 = config.visibleMetrics.getOrElse(0) { WidgetMetricKey.RAM }
            val m2 = config.visibleMetrics.getOrElse(1) { WidgetMetricKey.BATTERY }
            val m3 = config.visibleMetrics.getOrElse(2) { WidgetMetricKey.BATTERY_TEMP }

            bindSmallRow(views, m1, snapshot, R.id.widget_small_label_1, R.id.widget_small_val_1, R.id.widget_small_bar_1, secondaryTextInt, primaryTextInt, inactiveInt, memAccentInt, storageAccentInt, battColor, tempAccentInt, netAccentInt, density)
            bindSmallRow(views, m2, snapshot, R.id.widget_small_label_2, R.id.widget_small_val_2, R.id.widget_small_bar_2, secondaryTextInt, primaryTextInt, inactiveInt, memAccentInt, storageAccentInt, battColor, tempAccentInt, netAccentInt, density)
            val (l3, v3, _) = formatMetric(m3, snapshot)
            views.setTextViewText(R.id.widget_small_label_3, l3)
            views.setTextColor(R.id.widget_small_label_3, secondaryTextInt)
            views.setTextViewText(R.id.widget_small_val_3, v3)
            views.setTextColor(R.id.widget_small_val_3, primaryTextInt)
            return views
        }

        // Wide layouts: Medium 4x2, Large 4x4, Extended 4x5
        views.setViewVisibility(R.id.widget_overview_strip, View.VISIBLE)
        val topFour = listOf(
            config.visibleMetrics.getOrElse(0) { WidgetMetricKey.RAM },
            config.visibleMetrics.getOrElse(1) { WidgetMetricKey.STORAGE },
            config.visibleMetrics.getOrElse(2) { WidgetMetricKey.BATTERY },
            config.visibleMetrics.getOrElse(3) { WidgetMetricKey.BATTERY_TEMP }
        )

        val colPairs = listOf(
            R.id.widget_col_label_1 to R.id.widget_col_val_1,
            R.id.widget_col_label_2 to R.id.widget_col_val_2,
            R.id.widget_col_label_3 to R.id.widget_col_val_3,
            R.id.widget_col_label_4 to R.id.widget_col_val_4
        )
        colPairs.forEachIndexed { idx, (labelId, valId) ->
            val (label, value, _) = formatMetric(topFour[idx], snapshot)
            views.setTextViewText(labelId, label)
            views.setTextColor(labelId, secondaryTextInt)
            views.setTextViewText(valId, value)
            views.setTextColor(valId, primaryTextInt)
        }

        val overviewBar = WidgetBitmapRenderer.renderSegmentedBar(
            widthPx = (280 * density).roundToInt(),
            heightPx = (6 * density).roundToInt(),
            segments = listOf(
                WidgetBarSegment(((ramPct ?: 0f) / 100f) * 0.45f, memAccentInt),
                WidgetBarSegment(((storagePct ?: 0f) / 100f) * 0.35f, storageAccentInt),
                WidgetBarSegment(((battPct ?: 0) / 100f) * 0.20f, battColor)
            ),
            trackColorInt = inactiveInt,
            gapPx = 3f * density
        )
        views.setImageViewBitmap(R.id.widget_overview_bar, overviewBar)

        val ramUsedText = TelemetryFormatter.formatBytes(snapshot.memory.usedBytes.value ?: -1L)
        val diskUsedText = TelemetryFormatter.formatBytes(snapshot.storage.usedBytes.value ?: -1L)
        views.setTextViewText(
            R.id.widget_overview_legend,
            "■ RAM $ramUsedText   ■ Disk $diskUsedText   ■ Batt ${battPct?.let { "$it%" } ?: "—"}"
        )
        views.setTextColor(R.id.widget_overview_legend, secondaryTextInt)

        if (effectivePreset == WidgetSizePreset.MEDIUM_4X2) {
            return views
        }

        // Large 4x4 & Extended 4x5: Memory allocation grid + Storage & Battery footer
        views.setViewVisibility(R.id.widget_memory_section, View.VISIBLE)
        views.setTextColor(R.id.widget_memory_heading, primaryTextInt)
        views.setTextViewText(
            R.id.widget_memory_ratio,
            "$ramUsedText of ${TelemetryFormatter.formatBytes(snapshot.memory.totalBytes.value ?: -1L)}"
        )
        views.setTextColor(R.id.widget_memory_ratio, secondaryTextInt)

        val cols = if (config.displayMode == DisplayMode.COMPACT) 16 else config.gridDensity.columns
        val rows = if (config.displayMode == DisplayMode.COMPACT) 8 else config.gridDensity.rows
        val filled = snapshot.memory.filledCells(cols * rows)

        val gridBitmap = WidgetBitmapRenderer.renderMemoryGrid(
            widthPx = (196 * density).roundToInt(),
            heightPx = (92 * density).roundToInt(),
            columns = cols,
            rows = rows,
            filledCells = filled,
            filledColorInt = memAccentInt,
            inactiveColorInt = inactiveInt,
            warningThresholdFraction = snapshot.memory.warningThresholdFraction(),
            warningColorInt = tempAccentInt
        )
        views.setImageViewBitmap(R.id.widget_memory_grid, gridBitmap)

        views.setTextViewText(R.id.widget_legend_used, "■ Used  $ramUsedText")
        views.setTextColor(R.id.widget_legend_used, primaryTextInt)
        views.setTextViewText(
            R.id.widget_legend_avail,
            "□ Avail ${TelemetryFormatter.formatBytes(snapshot.memory.availableBytes.value ?: -1L)}"
        )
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

        // Storage & Battery rows
        views.setViewVisibility(R.id.widget_storage_battery_section, View.VISIBLE)
        views.setTextViewText(R.id.widget_storage_label, "Internal storage")
        views.setTextColor(R.id.widget_storage_label, secondaryTextInt)
        views.setTextViewText(
            R.id.widget_storage_value,
            "$diskUsedText / ${TelemetryFormatter.formatBytes(snapshot.storage.totalBytes.value ?: -1L)} (${TelemetryFormatter.formatPercent(storagePct)})"
        )
        views.setTextColor(R.id.widget_storage_value, primaryTextInt)
        views.setImageViewBitmap(
            R.id.widget_storage_bar,
            WidgetBitmapRenderer.renderSegmentedBar(
                widthPx = (280 * density).roundToInt(),
                heightPx = (5 * density).roundToInt(),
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
                widthPx = (280 * density).roundToInt(),
                heightPx = (5 * density).roundToInt(),
                segments = listOf(WidgetBarSegment((battPct ?: 0) / 100f, battColor)),
                trackColorInt = inactiveInt,
                gapPx = 0f
            )
        )

        // Extended 4x5: Network throughput + sample age + Uptime
        if (effectivePreset == WidgetSizePreset.EXTENDED_4X5) {
            views.setViewVisibility(R.id.widget_extended_section, View.VISIBLE)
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
            views.setTextColor(R.id.widget_uptime_summary, secondaryTextInt)

            val ageLabel = "Net sample collected at ${TelemetryFormatter.formatShortClock(snapshot.network.sampleTimestampMillis)} (${TelemetryFormatter.formatRelativeAge(snapshot.network.sampleTimestampMillis)})"
            views.setTextViewText(R.id.widget_network_age, ageLabel)
            views.setTextColor(R.id.widget_network_age, mutedTextInt)
        }

        return views
    }

    private fun bindSmallRow(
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
        val (label, value, frac) = formatMetric(key, snapshot)
        val color = when (key) {
            WidgetMetricKey.RAM -> memAccentInt
            WidgetMetricKey.STORAGE -> storageAccentInt
            WidgetMetricKey.BATTERY -> battColor
            WidgetMetricKey.BATTERY_TEMP -> tempAccentInt
            WidgetMetricKey.NETWORK -> netAccentInt
            WidgetMetricKey.UPTIME -> labelColor
        }
        views.setTextViewText(labelId, label)
        views.setTextColor(labelId, labelColor)
        views.setTextViewText(valId, value)
        views.setTextColor(valId, valueColor)
        views.setImageViewBitmap(
            barId,
            WidgetBitmapRenderer.renderSegmentedBar(
                widthPx = (140 * density).roundToInt(),
                heightPx = (5 * density).roundToInt(),
                segments = listOf(WidgetBarSegment(frac.coerceIn(0f, 1f), color)),
                trackColorInt = inactiveInt,
                gapPx = 0f
            )
        )
    }

    private fun formatMetric(key: WidgetMetricKey, snapshot: SystemSnapshot): Triple<String, String, Float> {
        return when (key) {
            WidgetMetricKey.RAM -> {
                val pct = snapshot.memory.utilizationPercent.value
                Triple("RAM", TelemetryFormatter.formatPercent(pct), (pct ?: 0f) / 100f)
            }
            WidgetMetricKey.STORAGE -> {
                val pct = snapshot.storage.utilizationPercent.value
                Triple("Storage", TelemetryFormatter.formatPercent(pct), (pct ?: 0f) / 100f)
            }
            WidgetMetricKey.BATTERY -> {
                val pct = snapshot.battery.levelPercent.value
                Triple("Battery", pct?.let { "$it%" } ?: "—", (pct ?: 0) / 100f)
            }
            WidgetMetricKey.BATTERY_TEMP -> {
                val temp = snapshot.battery.temperatureCelsius.value
                Triple("Batt Temp", TelemetryFormatter.formatTemperature(temp), ((temp ?: 0f) / 60f).coerceIn(0f, 1f))
            }
            WidgetMetricKey.NETWORK -> {
                val down = snapshot.network.downloadBytesPerSec.value
                val text = down?.let { TelemetryFormatter.formatThroughput(it) }
                    ?: snapshot.network.connectionType.value ?: "—"
                Triple("Net", text, if (snapshot.network.isConnected) 0.5f else 0f)
            }
            WidgetMetricKey.UPTIME -> {
                val up = snapshot.deviceInfo.uptimeMillis.value
                Triple("Uptime", TelemetryFormatter.formatUptime(up), 0.35f)
            }
        }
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
