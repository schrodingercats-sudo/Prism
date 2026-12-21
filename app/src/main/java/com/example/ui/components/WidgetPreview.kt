package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DisplayMode
import com.example.model.SystemSnapshot
import com.example.model.TelemetryFormatter
import com.example.model.ThemeMode
import com.example.model.WidgetConfig
import com.example.model.WidgetMetricKey
import com.example.model.WidgetSizePreset
import com.example.ui.theme.PrismTextStyles
import com.example.ui.theme.resolvePrismColors

@Composable
fun WidgetPreview(
    config: WidgetConfig,
    snapshot: SystemSnapshot?,
    modifier: Modifier = Modifier
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (config.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
        ThemeMode.SYSTEM -> systemDark
    }
    val palette = resolvePrismColors(config.themeMode, systemDark)
        .withAccentPreset(config.accentPreset)

    val baseBg = config.customBackgroundColor?.let { Color(it) } ?: palette.cardBackground
    val cardAlpha = config.backgroundOpacity.coerceIn(0.45f, 1f)
    val corner = config.cornerRadiusDp.coerceIn(14, 32).dp

    val ramPct = snapshot?.memory?.utilizationPercent?.value
    val storagePct = snapshot?.storage?.utilizationPercent?.value
    val battPct = snapshot?.battery?.levelPercent?.value
    val battTemp = snapshot?.battery?.temperatureCelsius?.value
    val downBps = snapshot?.network?.downloadBytesPerSec?.value
    val upBps = snapshot?.network?.uploadBytesPerSec?.value
    val uptimeMs = snapshot?.deviceInfo?.uptimeMillis?.value
    val capturedAt = snapshot?.capturedAtMillis ?: 0L

    val maxPreviewWidth = when (config.sizePreset) {
        WidgetSizePreset.SMALL_2X2 -> 208.dp
        else -> 380.dp
    }

    val rimBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.44f else 0.85f),
            palette.cardBorder.copy(alpha = if (isDark) 0.35f else 0.55f)
        )
    )
    val glassBgBrush = Brush.linearGradient(
        colors = listOf(
            baseBg.copy(alpha = (cardAlpha * 0.96f).coerceIn(0f, 1f)),
            palette.memoryAccent.copy(alpha = if (isDark) 0.12f else 0.08f),
            baseBg.copy(alpha = (cardAlpha * 0.86f).coerceIn(0f, 1f))
        )
    )
    val tileSurfaceColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f)
    val tileBorder = BorderStroke(0.75.dp, if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f))

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = maxPreviewWidth)
                .fillMaxWidth(),
            shape = RoundedCornerShape(corner),
            color = Color.Transparent,
            border = BorderStroke(1.dp, rimBrush)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(glassBgBrush, RoundedCornerShape(corner))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Memory,
                                contentDescription = null,
                                tint = palette.memoryAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (config.sizePreset == WidgetSizePreset.SMALL_2X2) "Prism" else "System overview",
                                style = PrismTextStyles.metricLabel,
                                color = palette.primaryText,
                                maxLines = 1
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (config.showTimestamp && config.sizePreset != WidgetSizePreset.SMALL_2X2) {
                                Text(
                                    text = if (capturedAt > 0L) TelemetryFormatter.formatShortClock(capturedAt) else "—",
                                    style = PrismTextStyles.microMono,
                                    color = palette.mutedText
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .background(tileSurfaceColor, CircleShape)
                                    .clip(CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    tint = palette.secondaryText,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }

                    when (config.sizePreset) {
                        WidgetSizePreset.SMALL_2X2 -> {
                            val metrics = config.visibleMetrics.take(3)
                            metrics.forEach { key ->
                                val (label, value, frac, color) = resolveWidgetMetric(
                                    key, ramPct, storagePct, battPct, battTemp, downBps, uptimeMs, palette
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(label, style = PrismTextStyles.microMono, color = palette.secondaryText)
                                        Text(value, style = PrismTextStyles.legendValue, color = palette.primaryText)
                                    }
                                    if (frac != null) {
                                        SegmentedProgressBar(
                                            segments = listOf(BarSegment(label, frac, color)),
                                            barHeight = 4.dp,
                                            trackColor = palette.inactiveBlock
                                        )
                                    }
                                }
                            }
                        }

                        WidgetSizePreset.MEDIUM_4X2 -> {
                            val topMetrics = config.visibleMetrics.take(4)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                topMetrics.forEach { key ->
                                    val (label, value, frac, color) = resolveWidgetMetric(
                                        key, ramPct, storagePct, battPct, battTemp, downBps, uptimeMs, palette
                                    )
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        color = tileSurfaceColor,
                                        border = tileBorder
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(label, style = PrismTextStyles.microMono, color = palette.secondaryText, maxLines = 1)
                                            Text(value, style = PrismTextStyles.compactMetric, color = palette.primaryText, maxLines = 1)
                                            if (frac != null) {
                                                SegmentedProgressBar(
                                                    segments = listOf(BarSegment(label, frac, color)),
                                                    barHeight = 3.5.dp,
                                                    trackColor = palette.inactiveBlock
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            // Compact Memory Strip
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Memory strip", style = PrismTextStyles.microMono, color = palette.secondaryText)
                                    Text(
                                        text = snapshot?.memory?.availableBytes?.value?.let { "${TelemetryFormatter.formatBytes(it)} free" } ?: "—",
                                        style = PrismTextStyles.microMono,
                                        color = palette.memoryAccent
                                    )
                                }
                                val filled = snapshot?.memory?.filledCells(20) ?: 0
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    for (i in 0 until 20) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(8.dp)
                                                .background(
                                                    color = if (i < filled) palette.memoryAccent else palette.inactiveBlock,
                                                    shape = RoundedCornerShape(2.5.dp)
                                                )
                                        )
                                    }
                                }
                            }
                        }

                        WidgetSizePreset.LARGE_4X4, WidgetSizePreset.EXTENDED_4X5 -> {
                            val topMetrics = config.visibleMetrics.take(4)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                topMetrics.forEach { key ->
                                    val (label, value, frac, color) = resolveWidgetMetric(
                                        key, ramPct, storagePct, battPct, battTemp, downBps, uptimeMs, palette
                                    )
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        color = tileSurfaceColor,
                                        border = tileBorder
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(label, style = PrismTextStyles.microMono, color = palette.secondaryText, maxLines = 1)
                                            Text(
                                                value,
                                                style = PrismTextStyles.compactMetric,
                                                color = palette.primaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (frac != null) {
                                                SegmentedProgressBar(
                                                    segments = listOf(BarSegment(label, frac, color)),
                                                    barHeight = 3.5.dp,
                                                    trackColor = palette.inactiveBlock
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Memory Allocation Glass Tile
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = tileSurfaceColor,
                                border = tileBorder
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val cols = config.gridDensity.columns
                                    val rows = config.gridDensity.rows
                                    val filled = snapshot?.memory?.filledCells(cols * rows) ?: 0
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Memory allocation", style = PrismTextStyles.metricLabel, color = palette.primaryText)
                                        Text(
                                            text = "${TelemetryFormatter.formatBytes(snapshot?.memory?.usedBytes?.value ?: -1L)} of ${TelemetryFormatter.formatBytes(snapshot?.memory?.totalBytes?.value ?: -1L)}",
                                            style = PrismTextStyles.microMono,
                                            color = palette.secondaryText
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ResourceAllocationGrid(
                                            filledCells = filled,
                                            columns = cols,
                                            rows = rows,
                                            filledColor = palette.memoryAccent,
                                            inactiveColor = palette.inactiveBlock,
                                            warningThresholdFraction = snapshot?.memory?.warningThresholdFraction(),
                                            warningColor = palette.temperatureAccent,
                                            modifier = Modifier
                                                .weight(1.4f)
                                                .height(if (config.displayMode == DisplayMode.COMPACT) 64.dp else 84.dp)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            MiniLegendPreviewRow("Used", TelemetryFormatter.formatBytes(snapshot?.memory?.usedBytes?.value ?: -1L), palette.memoryAccent, palette.secondaryText, palette.primaryText)
                                            MiniLegendPreviewRow("Avail", TelemetryFormatter.formatBytes(snapshot?.memory?.availableBytes?.value ?: -1L), palette.inactiveBlock, palette.secondaryText, palette.primaryText)
                                            MiniLegendPreviewRow("State", snapshot?.memory?.pressure?.value?.label ?: "—", palette.batteryAccent, palette.secondaryText, palette.primaryText)
                                        }
                                    }
                                }
                            }

                            // Independent Storage & Battery bars
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Internal storage", style = PrismTextStyles.microMono, color = palette.secondaryText)
                                    Text(TelemetryFormatter.formatPercent(storagePct), style = PrismTextStyles.microMono, color = palette.primaryText)
                                }
                                SegmentedProgressBar(
                                    segments = listOf(BarSegment("Storage", (storagePct ?: 0f) / 100f, palette.storageAccent)),
                                    barHeight = 4.5.dp,
                                    trackColor = palette.inactiveBlock
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Battery", style = PrismTextStyles.microMono, color = palette.secondaryText)
                                    Text(
                                        text = "${battPct?.let { "$it%" } ?: "—"} · ${TelemetryFormatter.formatTemperature(battTemp)}",
                                        style = PrismTextStyles.microMono,
                                        color = palette.primaryText
                                    )
                                }
                                SegmentedProgressBar(
                                    segments = listOf(BarSegment("Battery", (battPct ?: 0) / 100f, palette.batteryAccent)),
                                    barHeight = 4.5.dp,
                                    trackColor = palette.inactiveBlock
                                )
                            }

                            if (config.sizePreset == WidgetSizePreset.EXTENDED_4X5) {
                                HorizontalDivider(color = palette.divider, thickness = 0.75.dp)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val netText = if (downBps != null && upBps != null) {
                                        "↓ ${TelemetryFormatter.formatThroughput(downBps)} · ↑ ${TelemetryFormatter.formatThroughput(upBps)}"
                                    } else {
                                        snapshot?.network?.connectionType?.value ?: "Network —"
                                    }
                                    Text(
                                        text = netText,
                                        style = PrismTextStyles.microMono,
                                        color = palette.networkAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Up ${TelemetryFormatter.formatUptime(uptimeMs)}",
                                        style = PrismTextStyles.microMono,
                                        color = palette.secondaryText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniLegendPreviewRow(
    label: String,
    value: String,
    dotColor: Color,
    labelColor: Color,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(dotColor, RoundedCornerShape(1.5.dp))
            )
            Text(label, style = PrismTextStyles.microMono, color = labelColor)
        }
        Text(value, style = PrismTextStyles.microMono, color = valueColor)
    }
}

private data class Quad(val label: String, val value: String, val frac: Float?, val color: Color)

private fun resolveWidgetMetric(
    key: WidgetMetricKey,
    ramPct: Float?,
    storagePct: Float?,
    battPct: Int?,
    battTemp: Float?,
    downBps: Float?,
    uptimeMs: Long?,
    palette: com.example.ui.theme.PrismColors
): Quad = when (key) {
    WidgetMetricKey.RAM -> Quad("RAM", TelemetryFormatter.formatPercent(ramPct), (ramPct ?: 0f) / 100f, palette.memoryAccent)
    WidgetMetricKey.STORAGE -> Quad("Storage", TelemetryFormatter.formatPercent(storagePct), (storagePct ?: 0f) / 100f, palette.storageAccent)
    WidgetMetricKey.BATTERY -> Quad("Battery", battPct?.let { "$it%" } ?: "—", (battPct ?: 0) / 100f, palette.batteryAccent)
    WidgetMetricKey.BATTERY_TEMP -> Quad("Temp", TelemetryFormatter.formatTemperature(battTemp), ((battTemp ?: 0f) / 60f).coerceIn(0f, 1f), palette.temperatureAccent)
    WidgetMetricKey.NETWORK -> Quad("Down", downBps?.let { TelemetryFormatter.formatThroughput(it) } ?: "—", null, palette.networkAccent)
    WidgetMetricKey.UPTIME -> Quad("Uptime", TelemetryFormatter.formatUptime(uptimeMs), null, palette.secondaryText)
}
