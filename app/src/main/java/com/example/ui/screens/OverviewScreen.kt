package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.DeveloperBoard
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BatteryChargeState
import com.example.model.BatterySnapshot
import com.example.model.CpuSnapshot
import com.example.model.DeviceInfoSnapshot
import com.example.model.MemoryPressure
import com.example.model.MemorySnapshot
import com.example.model.NetworkSnapshot
import com.example.model.StorageSnapshot
import com.example.model.SystemSnapshot
import com.example.model.TelemetryFormatter
import com.example.ui.components.AnimatedMetricValue
import com.example.ui.components.AnimatedProgressBar
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LegendEntry
import com.example.ui.components.MetricLegend
import com.example.ui.components.MiniSparkline
import com.example.ui.components.ResourceAllocationGrid
import com.example.ui.components.StatusIndicator
import com.example.ui.theme.PrismTextStyles
import com.example.ui.theme.PrismTheme
import java.util.Locale

@Composable
fun OverviewScreen(
    snapshot: SystemSnapshot?,
    isRefreshing: Boolean,
    focusedSection: String?,
    onRefresh: () -> Unit,
    onSectionFocusedHandled: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    bottomContentPadding: androidx.compose.ui.unit.Dp = 108.dp,
    modifier: Modifier = Modifier
) {
    val colors = PrismTheme.colors

    LaunchedEffect(focusedSection) {
        val targetIndex = when (focusedSection) {
            "overview" -> 1
            "memory" -> 2
            "cpu" -> 3
            "storage" -> 4
            "battery" -> 5
            "network" -> 6
            "device" -> 7
            else -> null
        }
        if (targetIndex != null) {
            listState.animateScrollToItem(targetIndex)
            onSectionFocusedHandled()
        }
    }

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
            item(key = "header") {
                OverviewHeader(snapshot = snapshot, isRefreshing = isRefreshing)
            }

            item(key = "system_overview") {
                SystemOverviewCard(snapshot = snapshot)
            }

            item(key = "memory_card") {
                MemoryMonitoringCard(
                    memory = snapshot?.memory,
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh
                )
            }

            item(key = "cpu_card") {
                CpuMonitoringCard(cpu = snapshot?.cpu)
            }

            item(key = "storage_card") {
                StorageMonitoringCard(storage = snapshot?.storage)
            }

            item(key = "battery_card") {
                BatteryMonitoringCard(battery = snapshot?.battery)
            }

            item(key = "network_card") {
                NetworkMonitoringCard(network = snapshot?.network)
            }

            item(key = "device_info_card") {
                DeviceInfoCard(deviceInfo = snapshot?.deviceInfo)
            }
        }
    }
}

@Composable
private fun OverviewHeader(snapshot: SystemSnapshot?, isRefreshing: Boolean) {
    val colors = PrismTheme.colors
    val reducedMotion = PrismTheme.motion.reducedMotion

    val pulseAlpha = if (reducedMotion) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "live_pulse")
        val a by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "live_dot_alpha"
        )
        a
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = stringResource(R.string.app_name),
                style = PrismTextStyles.pageHeading,
                color = colors.primaryText
            )
            Text(
                text = if (snapshot != null) {
                    "Updated ${TelemetryFormatter.formatClockTime(snapshot.capturedAtMillis)}"
                } else {
                    stringResource(R.string.state_loading)
                },
                style = PrismTextStyles.supporting,
                color = colors.secondaryText
            )
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(colors.glassBaseTint.copy(alpha = PrismTheme.glass.surfaceAlpha + 0.10f))
                .border(
                    1.dp,
                    colors.glassSpecular.copy(alpha = PrismTheme.glass.borderTopAlpha * 0.55f),
                    RoundedCornerShape(999.dp)
                )
                .padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .graphicsLayer { alpha = pulseAlpha }
                    .clip(CircleShape)
                    .background(if (isRefreshing) colors.memoryAccent else colors.batteryAccent)
            )
            Text(
                text = if (isRefreshing) "Refreshing" else "Local · Live",
                style = PrismTextStyles.microMono,
                color = colors.primaryText
            )
        }
    }
}

@Composable
private fun SystemOverviewCard(snapshot: SystemSnapshot?) {
    val colors = PrismTheme.colors
    val ramPct = snapshot?.memory?.utilizationPercent?.value
    val storagePct = snapshot?.storage?.utilizationPercent?.value
    val batteryPct = snapshot?.battery?.levelPercent?.value
    val battTemp = snapshot?.battery?.temperatureCelsius?.value
    val updatedLabel = snapshot?.capturedAtMillis?.let { TelemetryFormatter.formatRelativeAge(it) } ?: "Sampling…"

    val battColor = when {
        snapshot?.battery?.chargeState?.value == BatteryChargeState.CHARGING -> colors.networkAccent
        (batteryPct ?: 100) <= 15 -> colors.criticalWarning
        (batteryPct ?: 100) <= 30 -> colors.temperatureAccent
        else -> colors.batteryAccent
    }
    val tempFraction = ((battTemp ?: 0f) / 60f).coerceIn(0f, 1f)
    val tempColor = when {
        (battTemp ?: 0f) >= 42f -> colors.criticalWarning
        (battTemp ?: 0f) >= 36f -> colors.temperatureAccent
        else -> colors.temperatureAccent.copy(alpha = 0.90f)
    }

    GlassCard(
        title = stringResource(R.string.section_system_overview),
        icon = Icons.Outlined.MonitorHeart,
        iconTint = colors.temperatureAccent,
        trailingText = updatedLabel,
        modifier = Modifier.testTag("system_overview_card")
    ) {
        // 2x2 balanced grid of independent metrics — NO unrelated stacked percentage bar!
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OverviewMetricTile(
                    label = "RAM",
                    value = TelemetryFormatter.formatPercent(ramPct),
                    subtext = TelemetryFormatter.formatBytes(snapshot?.memory?.usedBytes?.value ?: -1L),
                    fraction = (ramPct ?: 0f) / 100f,
                    accent = colors.memoryAccent,
                    modifier = Modifier.weight(1f)
                )
                OverviewMetricTile(
                    label = "Storage",
                    value = TelemetryFormatter.formatPercent(storagePct),
                    subtext = TelemetryFormatter.formatBytes(snapshot?.storage?.usedBytes?.value ?: -1L),
                    fraction = (storagePct ?: 0f) / 100f,
                    accent = colors.storageAccent,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OverviewMetricTile(
                    label = "Battery",
                    value = batteryPct?.let { "$it%" } ?: "—",
                    subtext = snapshot?.battery?.chargeState?.value?.label ?: "—",
                    fraction = (batteryPct ?: 0) / 100f,
                    accent = battColor,
                    modifier = Modifier.weight(1f)
                )
                OverviewMetricTile(
                    label = "Battery temp",
                    value = TelemetryFormatter.formatTemperature(battTemp),
                    subtext = "Sensor reading",
                    fraction = tempFraction,
                    accent = tempColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun OverviewMetricTile(
    label: String,
    value: String,
    subtext: String,
    fraction: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = PrismTheme.colors
    val glass = PrismTheme.glass
    val tileShape = RoundedCornerShape(glass.innerCornerRadius)

    Column(
        modifier = modifier
            .clip(tileShape)
            .background(colors.glassSpecular.copy(alpha = if (colors.isDark) 0.045f else 0.42f))
            .border(
                0.8.dp,
                colors.glassSpecular.copy(alpha = if (colors.isDark) 0.12f else 0.55f),
                tileShape
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = PrismTextStyles.metricLabel,
                color = colors.secondaryText,
                maxLines = 1
            )
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        AnimatedMetricValue(
            text = value,
            style = PrismTextStyles.primaryMetric,
            color = colors.primaryText
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtext,
            style = PrismTextStyles.microMono,
            color = colors.mutedText,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(7.dp))
        AnimatedProgressBar(
            fraction = fraction,
            color = accent,
            height = 4.5.dp,
            labelForAccessibility = label
        )
    }
}

@Composable
private fun MemoryMonitoringCard(
    memory: MemorySnapshot?,
    isRefreshing: Boolean,
    onRefresh: () -> Unit
) {
    val colors = PrismTheme.colors
    val reducedMotion = PrismTheme.motion.reducedMotion

    val usedStr = TelemetryFormatter.formatBytes(memory?.usedBytes?.value ?: -1L)
    val totalStr = TelemetryFormatter.formatBytes(memory?.totalBytes?.value ?: -1L)
    val availStr = TelemetryFormatter.formatBytes(memory?.availableBytes?.value ?: -1L)
    val pctStr = TelemetryFormatter.formatPercent(memory?.utilizationPercent?.value, decimals = 1)
    val pressure = memory?.pressure?.value
    val thresholdBytes = memory?.thresholdBytes?.value
    val warningFraction = memory?.warningThresholdFraction()
    val filledCells = memory?.filledCells(200) ?: 0

    val pressureColor = when (pressure) {
        MemoryPressure.NORMAL -> colors.batteryAccent
        MemoryPressure.ELEVATED -> colors.temperatureAccent
        MemoryPressure.HIGH, MemoryPressure.LOW_MEMORY -> colors.criticalWarning
        null -> colors.mutedText
    }

    val refreshRotation = if (isRefreshing && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "refresh_spin")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 750, easing = LinearEasing)
            ),
            label = "refresh_angle"
        )
        angle
    } else {
        0f
    }

    GlassCard(
        title = stringResource(R.string.section_memory),
        icon = Icons.Outlined.Memory,
        iconTint = colors.memoryAccent,
        trailingText = "$usedStr of $totalStr",
        modifier = Modifier.testTag("memory_monitoring_card")
    ) {
        val legendEntries = listOf(
            LegendEntry("Used", usedStr, colors.memoryAccent),
            LegendEntry("Available", availStr, colors.inactiveBlock, outlinedOnly = true),
            LegendEntry("Utilization", pctStr, colors.primaryText),
            LegendEntry("Pressure", pressure?.label ?: "—", pressureColor)
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val sideBySide = maxWidth >= 340.dp
            if (sideBySide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ResourceAllocationGrid(
                        filledCells = filledCells,
                        columns = 20,
                        rows = 10,
                        filledColor = colors.memoryAccent,
                        inactiveColor = colors.inactiveBlock,
                        warningThresholdFraction = warningFraction,
                        warningColor = colors.temperatureAccent,
                        modifier = Modifier
                            .weight(1.38f)
                            .height(114.dp)
                            .testTag("memory_allocation_grid")
                    )
                    MetricLegend(
                        entries = legendEntries,
                        horizontal = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ResourceAllocationGrid(
                        filledCells = filledCells,
                        columns = 20,
                        rows = 10,
                        filledColor = colors.memoryAccent,
                        inactiveColor = colors.inactiveBlock,
                        warningThresholdFraction = warningFraction,
                        warningColor = colors.temperatureAccent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(116.dp)
                            .testTag("memory_allocation_grid")
                    )
                    MetricLegend(entries = legendEntries, horizontal = false)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = colors.temperatureAccent,
                    modifier = Modifier.size(14.dp)
                )
                val thresholdText = if (thresholdBytes != null) {
                    "Low-memory threshold at ${TelemetryFormatter.formatBytes(thresholdBytes)} avail"
                } else {
                    "Android low-memory threshold unavailable"
                }
                Text(
                    text = thresholdText,
                    style = PrismTextStyles.supporting,
                    color = colors.secondaryText
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            GlassButton(
                text = if (isRefreshing) "Updating" else stringResource(R.string.action_refresh),
                icon = Icons.Outlined.Refresh,
                iconRotationDeg = refreshRotation,
                onClick = onRefresh,
                modifier = Modifier.testTag("memory_refresh_button")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.memory_reclaimable_note),
            style = PrismTextStyles.supporting,
            color = colors.mutedText
        )
    }
}

@Composable
private fun CpuMonitoringCard(cpu: CpuSnapshot?) {
    val colors = PrismTheme.colors
    var expandedCores by remember { mutableStateOf(false) }

    val thermalLabel = cpu?.thermalStatus?.value ?: cpu?.thermalStatus?.statusLabel ?: "—"
    val thermalColor = when {
        (cpu?.thermalSeverity ?: 0) >= 3 -> colors.criticalWarning
        (cpu?.thermalSeverity ?: 0) >= 1 -> colors.temperatureAccent
        else -> colors.batteryAccent
    }

    GlassCard(
        title = stringResource(R.string.section_cpu),
        icon = Icons.Outlined.DeveloperBoard,
        iconTint = colors.temperatureAccent,
        trailingContent = {
            StatusIndicator(
                label = "Thermal: $thermalLabel",
                overrideColor = thermalColor
            )
        },
        modifier = Modifier.testTag("cpu_monitoring_card")
    ) {
        val socText = listOfNotNull(cpu?.socManufacturer?.value, cpu?.socModel?.value)
            .joinToString(" ")
            .ifBlank { cpu?.socModel?.statusLabel ?: "Unavailable" }

        KeyValueRow("SoC", socText)
        KeyValueRow("Architecture", cpu?.architecture?.value ?: cpu?.architecture?.statusLabel ?: "—")
        KeyValueRow("Logical cores", cpu?.logicalCores?.value?.toString() ?: "—")
        KeyValueRow("Supported ABIs", cpu?.supportedAbis?.value?.joinToString(", ") ?: "—")

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = colors.glassSpecular.copy(alpha = if (colors.isDark) 0.10f else 0.45f),
            thickness = 0.8.dp
        )

        val sysCpu = cpu?.systemCpuUtilizationPercent
        KeyValueRow(
            label = "System-wide CPU",
            value = sysCpu?.value?.let { TelemetryFormatter.formatPercent(it, 1) }
                ?: sysCpu?.statusLabel
                ?: "Restricted by Android",
            valueColor = if (sysCpu?.isAvailable == true) colors.primaryText else colors.temperatureAccent
        )

        val appCpu = cpu?.appProcessCpuPercent
        KeyValueRow(
            label = "Prism process CPU",
            value = appCpu?.value?.let { TelemetryFormatter.formatPercent(it, 1) }
                ?: appCpu?.statusLabel
                ?: "Sampling…"
        )

        val readableCores = cpu?.coreFrequencies.orEmpty().filter { it.currentKHz.isAvailable }
        if (readableCores.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Per-core clock frequencies",
                style = PrismTextStyles.metricLabel,
                color = colors.secondaryText
            )
            Spacer(modifier = Modifier.height(8.dp))

            val displayedCores = if (expandedCores) readableCores else readableCores.take(4)
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                displayedCores.forEach { core ->
                    val ratio = core.frequencyRatio ?: 0.5f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "CPU${core.coreIndex}",
                            style = PrismTextStyles.microMono,
                            color = colors.secondaryText,
                            modifier = Modifier.width(38.dp)
                        )
                        AnimatedProgressBar(
                            fraction = ratio,
                            color = colors.memoryAccent,
                            height = 5.dp,
                            labelForAccessibility = "CPU core ${core.coreIndex}",
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = TelemetryFormatter.formatFrequencyKHz(core.currentKHz.value),
                            style = PrismTextStyles.legendValue,
                            color = colors.primaryText,
                            modifier = Modifier.width(66.dp)
                        )
                    }
                }
            }

            if (readableCores.size > 4) {
                Spacer(modifier = Modifier.height(8.dp))
                ExpandToggleRow(
                    expanded = expandedCores,
                    collapsedLabel = "Show all ${readableCores.size} cores",
                    expandedLabel = "Show fewer cores",
                    onToggle = { expandedCores = !expandedCores }
                )
            }
        } else {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Per-core sysfs frequency scaling & /proc/stat are restricted by Android SELinux on this device. Prism reports only verified OS metrics.",
                style = PrismTextStyles.supporting,
                color = colors.mutedText
            )
        }
    }
}

@Composable
private fun StorageMonitoringCard(storage: StorageSnapshot?) {
    val colors = PrismTheme.colors
    var expandedCategories by remember { mutableStateOf(false) }
    val used = storage?.usedBytes?.value
    val total = storage?.totalBytes?.value
    val avail = storage?.availableBytes?.value
    val pct = storage?.utilizationPercent?.value
    val categories = storage?.categories?.value

    GlassCard(
        title = stringResource(R.string.section_storage),
        icon = Icons.Outlined.Storage,
        iconTint = colors.storageAccent,
        trailingText = TelemetryFormatter.formatPercent(pct, 1),
        modifier = Modifier.testTag("storage_monitoring_card")
    ) {
        AnimatedProgressBar(
            fraction = (pct ?: 0f) / 100f,
            color = colors.storageAccent,
            height = 7.dp,
            labelForAccessibility = "Internal storage used"
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            SimpleStatColumn("Used", TelemetryFormatter.formatBytes(used ?: -1L), Modifier.weight(1f))
            SimpleStatColumn("Available", TelemetryFormatter.formatBytes(avail ?: -1L), Modifier.weight(1f))
            SimpleStatColumn("Total", TelemetryFormatter.formatBytes(total ?: -1L), Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (categories != null) {
            ExpandToggleRow(
                expanded = expandedCategories,
                collapsedLabel = "Show category breakdown",
                expandedLabel = "Hide category breakdown",
                onToggle = { expandedCategories = !expandedCategories }
            )
            AnimatedVisibility(
                visible = expandedCategories,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    MetricLegend(
                        entries = listOfNotNull(
                            categories.appsBytes?.let { LegendEntry("Applications", TelemetryFormatter.formatBytes(it), colors.memoryAccent) },
                            categories.imagesBytes?.let { LegendEntry("Images", TelemetryFormatter.formatBytes(it), colors.storageAccent) },
                            categories.videosBytes?.let { LegendEntry("Videos", TelemetryFormatter.formatBytes(it), colors.temperatureAccent) },
                            categories.audioBytes?.let { LegendEntry("Audio", TelemetryFormatter.formatBytes(it), colors.networkAccent) },
                            categories.documentsAndOtherBytes?.let { LegendEntry("Documents & Other", TelemetryFormatter.formatBytes(it), colors.secondaryText) }
                        )
                    )
                }
            }
        } else {
            Text(
                text = storage?.categories?.detailMessage
                    ?: "Showing verified accessible internal volume capacity via StatFs.",
                style = PrismTextStyles.supporting,
                color = colors.mutedText
            )
        }
    }
}

@Composable
private fun BatteryMonitoringCard(battery: BatterySnapshot?) {
    val colors = PrismTheme.colors
    var expandedDetails by remember { mutableStateOf(false) }

    val level = battery?.levelPercent?.value
    val chargeState = battery?.chargeState?.value
    val barColor = when {
        chargeState == BatteryChargeState.CHARGING -> colors.networkAccent
        (level ?: 100) <= 15 -> colors.criticalWarning
        (level ?: 100) <= 30 -> colors.temperatureAccent
        else -> colors.batteryAccent
    }

    GlassCard(
        title = stringResource(R.string.section_battery),
        icon = if (chargeState == BatteryChargeState.CHARGING) {
            Icons.Outlined.BatteryChargingFull
        } else {
            Icons.Outlined.BatteryStd
        },
        iconTint = barColor,
        trailingText = "${chargeState?.label ?: "—"} · ${battery?.chargeSource?.value ?: "—"}",
        modifier = Modifier.testTag("battery_monitoring_card")
    ) {
        AnimatedProgressBar(
            fraction = (level ?: 0) / 100f,
            color = barColor,
            height = 7.dp,
            labelForAccessibility = "Battery charge"
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            SimpleStatColumn("Charge", level?.let { "$it%" } ?: "—", Modifier.weight(1f), valueColor = barColor)
            SimpleStatColumn("Battery temp", TelemetryFormatter.formatTemperature(battery?.temperatureCelsius?.value), Modifier.weight(1f))
            SimpleStatColumn("Voltage", TelemetryFormatter.formatVolts(battery?.voltageVolts?.value), Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(8.dp))
        ExpandToggleRow(
            expanded = expandedDetails,
            collapsedLabel = "Show electrical & health details",
            expandedLabel = "Hide electrical & health details",
            onToggle = { expandedDetails = !expandedDetails }
        )

        AnimatedVisibility(
            visible = expandedDetails,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                KeyValueRow(
                    "Current flow",
                    battery?.currentMilliamps?.value?.let { TelemetryFormatter.formatCurrentMa(it) }
                        ?: battery?.currentMilliamps?.statusLabel ?: "Unavailable"
                )
                KeyValueRow(
                    "Estimated power",
                    battery?.estimatedPowerWatts?.value?.let { TelemetryFormatter.formatWatts(it) }
                        ?: battery?.estimatedPowerWatts?.statusLabel ?: "Unavailable"
                )
                KeyValueRow("Technology", battery?.technology?.value ?: "Unavailable")
                KeyValueRow("Battery condition (OS)", battery?.healthCondition?.value ?: "Unavailable")
                KeyValueRow(
                    "Cycle count",
                    battery?.cycleCount?.value?.toString()
                        ?: battery?.cycleCount?.statusLabel ?: "Unavailable"
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Temperature comes from the battery thermistor. OS condition reflects controller status, not remaining wear capacity %.",
                    style = PrismTextStyles.supporting,
                    color = colors.mutedText
                )
            }
        }
    }
}

@Composable
private fun NetworkMonitoringCard(network: NetworkSnapshot?) {
    val colors = PrismTheme.colors
    val connLabel = network?.connectionType?.value ?: network?.connectionType?.statusLabel ?: "—"
    val meteredSuffix = when (network?.isMetered?.value) {
        true -> " · Metered"
        false -> " · Unmetered"
        null -> ""
    }

    GlassCard(
        title = stringResource(R.string.section_network),
        icon = Icons.Outlined.NetworkCheck,
        iconTint = colors.networkAccent,
        trailingText = "$connLabel$meteredSuffix",
        modifier = Modifier.testTag("network_monitoring_card")
    ) {
        val downResult = network?.downloadBytesPerSec
        val upResult = network?.uploadBytesPerSec

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SimpleStatColumn(
                    label = "Download",
                    value = downResult?.value?.let { TelemetryFormatter.formatThroughput(it) }
                        ?: downResult?.statusLabel ?: "—",
                    valueColor = colors.networkAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                MiniSparkline(
                    values = network?.history?.map { it.downloadBytesPerSec }.orEmpty(),
                    lineColor = colors.networkAccent,
                    emptyLabel = "Awaiting delta…"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                SimpleStatColumn(
                    label = "Upload",
                    value = upResult?.value?.let { TelemetryFormatter.formatThroughput(it) }
                        ?: upResult?.statusLabel ?: "—",
                    valueColor = colors.storageAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                MiniSparkline(
                    values = network?.history?.map { it.uploadBytesPerSec }.orEmpty(),
                    lineColor = colors.storageAccent,
                    emptyLabel = "Awaiting delta…"
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 10.dp),
            color = colors.glassSpecular.copy(alpha = if (colors.isDark) 0.10f else 0.45f),
            thickness = 0.8.dp
        )

        KeyValueRow(
            "Received since boot",
            network?.totalRxSinceBootBytes?.value?.let { TelemetryFormatter.formatBytes(it) }
                ?: network?.totalRxSinceBootBytes?.statusLabel ?: "Unsupported"
        )
        KeyValueRow(
            "Transmitted since boot",
            network?.totalTxSinceBootBytes?.value?.let { TelemetryFormatter.formatBytes(it) }
                ?: network?.totalTxSinceBootBytes?.statusLabel ?: "Unsupported"
        )
        KeyValueRow(
            "Sample age",
            network?.sampleTimestampMillis?.let { TelemetryFormatter.formatRelativeAge(it) } ?: "—"
        )
    }
}

@Composable
private fun DeviceInfoCard(deviceInfo: DeviceInfoSnapshot?) {
    val colors = PrismTheme.colors
    var expanded by remember { mutableStateOf(false) }

    GlassCard(
        title = stringResource(R.string.section_device_info),
        icon = Icons.Outlined.PhoneAndroid,
        iconTint = colors.secondaryText,
        trailingText = deviceInfo?.androidVersion?.value ?: "",
        modifier = Modifier.testTag("device_info_card")
    ) {
        KeyValueRow(
            "Device",
            listOfNotNull(deviceInfo?.manufacturer?.value, deviceInfo?.model?.value)
                .joinToString(" ")
                .ifBlank { "Unavailable" }
        )
        KeyValueRow(
            "Display",
            "${deviceInfo?.displayResolution?.value ?: "—"} · ${
                deviceInfo?.refreshRateHz?.value?.let { String.format(Locale.US, "%.0f Hz", it) } ?: "—"
            }"
        )
        KeyValueRow("Uptime", TelemetryFormatter.formatUptime(deviceInfo?.uptimeMillis?.value))

        Spacer(modifier = Modifier.height(6.dp))
        ExpandToggleRow(
            expanded = expanded,
            collapsedLabel = "Show full hardware details",
            expandedLabel = "Hide full hardware details",
            onToggle = { expanded = !expanded }
        )

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.padding(top = 6.dp)) {
                KeyValueRow(
                    "Android / API",
                    "${deviceInfo?.androidVersion?.value ?: "—"} (API ${deviceInfo?.apiLevel?.value ?: "—"})"
                )
                KeyValueRow("Security patch", deviceInfo?.securityPatch?.value ?: "Unavailable")
                KeyValueRow("Processor", deviceInfo?.processorSummary?.value ?: "Unavailable")
                KeyValueRow(
                    "Physical RAM",
                    TelemetryFormatter.formatBytes(deviceInfo?.totalPhysicalRamBytes?.value ?: -1L)
                )
                KeyValueRow("Thermal status", deviceInfo?.thermalStatus?.value ?: "Unavailable")
            }
        }
    }
}

@Composable
private fun SimpleStatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = PrismTheme.colors.primaryText
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = PrismTextStyles.metricLabel,
            color = PrismTheme.colors.secondaryText,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(3.dp))
        AnimatedMetricValue(
            text = value,
            style = PrismTextStyles.compactMetric,
            color = valueColor
        )
    }
}

@Composable
private fun ExpandToggleRow(
    expanded: Boolean,
    collapsedLabel: String,
    expandedLabel: String,
    onToggle: () -> Unit
) {
    val colors = PrismTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (expanded) expandedLabel else collapsedLabel,
            style = PrismTextStyles.supporting,
            color = colors.memoryAccent
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
            contentDescription = null,
            tint = colors.memoryAccent,
            modifier = Modifier.size(16.dp)
        )
    }
}
