package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.R
import com.example.data.local.MonitoringSampleEntity
import com.example.model.AppUsageEntry
import com.example.model.AppUsageSnapshot
import com.example.model.AppUsageSortOrder
import com.example.model.MetricStatus
import com.example.model.TelemetryFormatter
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillChip
import com.example.ui.components.KeyValueRow
import com.example.ui.components.MiniSparkline
import com.example.ui.components.StatusIndicator
import com.example.ui.theme.PrismTextStyles
import com.example.ui.theme.PrismTheme
import java.util.Locale

@Composable
fun ActivityScreen(
    appUsage: AppUsageSnapshot?,
    sortOrder: AppUsageSortOrder,
    historySamples: List<MonitoringSampleEntity>,
    onSortChange: (AppUsageSortOrder) -> Unit,
    onRefreshUsage: () -> Unit,
    onClearHistory: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    bottomContentPadding: Dp = 108.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = PrismTheme.colors

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomContentPadding
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "activity_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.section_app_activity),
                            style = PrismTextStyles.pageHeading,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Historical usage & local Room telemetry",
                            style = PrismTextStyles.supporting,
                            color = colors.secondaryText
                        )
                    }
                    GlassButton(
                        text = stringResource(R.string.action_refresh),
                        icon = Icons.Outlined.Refresh,
                        onClick = onRefreshUsage,
                        modifier = Modifier.testTag("activity_refresh_button")
                    )
                }
            }

            item(key = "own_process_card") {
                GlassCard(
                    title = "Accessible process info",
                    icon = Icons.Outlined.Lock,
                    iconTint = colors.temperatureAccent,
                    trailingContent = {
                        StatusIndicator(
                            label = "Android scoped",
                            status = MetricStatus.RESTRICTED_BY_ANDROID
                        )
                    }
                ) {
                    val ownPssMb = appUsage?.ownProcessPssKb?.value?.let {
                        String.format(Locale.US, "%.1f MB PSS", it / 1024f)
                    } ?: "Unavailable"
                    KeyValueRow("Prism process memory", ownPssMb)
                    KeyValueRow("Other apps RAM / CPU", "Restricted by Android", valueColor = colors.temperatureAccent)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Android restricts unprivileged apps from inspecting other applications' live RAM, CPU usage, or background services. Prism never simulates process telemetry or offers misleading task killers.",
                        style = PrismTextStyles.supporting,
                        color = colors.mutedText
                    )
                }
            }

            item(key = "usage_stats_card") {
                GlassCard(
                    title = "Historical app usage (today)",
                    icon = Icons.Outlined.Apps,
                    iconTint = colors.memoryAccent,
                    trailingText = if (appUsage?.hasUsagePermission == true) {
                        "${appUsage.entries.value?.size ?: 0} apps"
                    } else {
                        "Optional"
                    },
                    modifier = Modifier.testTag("app_usage_card")
                ) {
                    if (appUsage?.hasUsagePermission != true) {
                        Text(
                            text = stringResource(R.string.usage_access_rationale),
                            style = PrismTextStyles.supporting,
                            color = colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        GlassButton(
                            text = stringResource(R.string.action_enable_usage_access),
                            icon = Icons.Outlined.Lock,
                            accentTint = colors.memoryAccent,
                            onClick = {
                                val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(intent) }
                            },
                            modifier = Modifier.testTag("enable_usage_access_button")
                        )
                    } else {
                        Text(
                            text = "Recorded via UsageStatsManager today. Entries reflect historical foreground usage, not currently running processes.",
                            style = PrismTextStyles.supporting,
                            color = colors.mutedText
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(AppUsageSortOrder.entries) { order ->
                                GlassPillChip(
                                    label = order.label,
                                    selected = order == sortOrder,
                                    onClick = { onSortChange(order) },
                                    modifier = Modifier.testTag("sort_${order.name.lowercase()}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val entries = appUsage.entries.value.orEmpty()
                        if (entries.isEmpty()) {
                            Text(
                                text = "No foreground app usage recorded yet today.",
                                style = PrismTextStyles.supporting,
                                color = colors.mutedText
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                entries.take(25).forEachIndexed { idx, entry ->
                                    AppUsageRow(entry = entry)
                                    if (idx < minOf(entries.lastIndex, 24)) {
                                        HorizontalDivider(
                                            color = colors.glassSpecular.copy(alpha = if (colors.isDark) 0.08f else 0.40f),
                                            thickness = 0.8.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "history_card") {
                MonitoringHistoryCard(
                    samples = historySamples,
                    onClearHistory = onClearHistory
                )
            }
        }
    }
}

@Composable
private fun AppUsageRow(entry: AppUsageEntry) {
    val colors = PrismTheme.colors
    val iconBitmap = remember(entry.packageName) {
        runCatching { entry.icon?.toBitmap(width = 72, height = 72)?.asImageBitmap() }.getOrNull()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = "${entry.appName} icon",
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.secondarySurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Apps,
                    contentDescription = null,
                    tint = colors.secondaryText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.appName,
                style = PrismTextStyles.metricLabel,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entry.packageName,
                style = PrismTextStyles.microMono,
                color = colors.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = TelemetryFormatter.formatDuration(entry.foregroundDurationMillis),
                style = PrismTextStyles.legendValue,
                color = colors.primaryText
            )
            val freqPart = entry.launchCountToday?.let { "${it}× · " } ?: ""
            Text(
                text = "$freqPart${TelemetryFormatter.formatRelativeAge(entry.lastTimeUsedMillis)}",
                style = PrismTextStyles.microMono,
                color = colors.secondaryText
            )
        }
    }
}

@Composable
private fun MonitoringHistoryCard(
    samples: List<MonitoringSampleEntity>,
    onClearHistory: () -> Unit
) {
    val colors = PrismTheme.colors
    val chronological = remember(samples) { samples.reversed() }

    GlassCard(
        title = stringResource(R.string.section_monitoring_history),
        icon = Icons.Outlined.History,
        iconTint = colors.networkAccent,
        trailingText = "${samples.size} samples",
        modifier = Modifier.testTag("monitoring_history_card")
    ) {
        if (samples.isEmpty()) {
            Text(
                text = "Snapshots captured while monitoring or refreshing widgets will appear here and persist locally across sessions.",
                style = PrismTextStyles.supporting,
                color = colors.mutedText
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("RAM trend (%)", style = PrismTextStyles.supporting, color = colors.secondaryText)
                    Spacer(modifier = Modifier.height(6.dp))
                    MiniSparkline(
                        values = chronological.mapNotNull { it.ramPercent },
                        lineColor = colors.memoryAccent,
                        emptyLabel = "Need 2+ samples"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Battery trend (%)", style = PrismTextStyles.supporting, color = colors.secondaryText)
                    Spacer(modifier = Modifier.height(6.dp))
                    MiniSparkline(
                        values = chronological.mapNotNull { it.batteryPercent?.toFloat() },
                        lineColor = colors.batteryAccent,
                        emptyLabel = "Need 2+ samples"
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                samples.take(8).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${TelemetryFormatter.formatClockTime(row.timestampMillis)} · ${row.origin}",
                            style = PrismTextStyles.microMono,
                            color = colors.secondaryText
                        )
                        Text(
                            text = "RAM ${TelemetryFormatter.formatPercent(row.ramPercent)} · Batt ${row.batteryPercent?.let { "$it%" } ?: "—"} · ${TelemetryFormatter.formatTemperature(row.batteryTempCelsius)}",
                            style = PrismTextStyles.microMono,
                            color = colors.primaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            GlassButton(
                text = stringResource(R.string.action_clear_history),
                icon = Icons.Outlined.DeleteOutline,
                onClick = onClearHistory,
                modifier = Modifier.testTag("clear_history_button")
            )
        }
    }
}
