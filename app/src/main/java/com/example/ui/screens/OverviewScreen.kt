package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.DeveloperBoard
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.model.MetricStatus
import com.example.model.NetworkSnapshot
import com.example.model.StorageSnapshot
import com.example.model.SystemSnapshot
import com.example.model.TelemetryFormatter
import com.example.ui.components.BarSegment
import com.example.ui.components.CompactOutlineButton
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LegendEntry
import com.example.ui.components.MetricCard
import com.example.ui.components.MetricLegend
import com.example.ui.components.MetricValue
import com.example.ui.components.MiniSparkline
import com.example.ui.components.ResourceAllocationGrid
import com.example.ui.components.SegmentedProgressBar
import com.example.ui.components.StatusIndicator
import com.example.ui.theme.PrismTextStyles
import com.example.ui.theme.PrismTheme

@Composable
fun OverviewScreen(
    snapshot: SystemSnapshot?,
    isRefreshing: Boolean,
    focusedSection: String?,
    onRefresh: () -> Unit,
    onSectionFocusedHandled: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismTheme.colors
    val listState = rememberLazyListState()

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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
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
                    StatusIndicator(
                        label = if (isRefreshing) "Sampling…" else "Local · Live",
                        status = if (snapshot != null) MetricStatus.AVAILABLE else MetricStatus.LOADING
                    )
                }
            }

            item(key = "system_overview") {
                SystemOverviewCard(snapshot = snapshot)
            }

            item(key = "memory_card") {
                MemoryMonitoringCard(
                    memory = snapshot?.memory,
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

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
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

    MetricCard(
        title = stringResource(R.string.section_system_overview),
        icon = Icons.Outlined.MonitorHeart,
        iconTint = colors.temperatureAccent,
        trailingText = updatedLabel,
        modifier = Modifier.testTag("system_overview_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetricValue(
                label = "RAM",
                value = TelemetryFormatter.formatPercent(ramPct),
                compact = true,
                modifier = Modifier.weight(1f)
            )
            VerticalMetricDivider()
            MetricValue(
                label = "Storage",
                value = TelemetryFormatter.formatPercent(storagePct),
                compact = true,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp)
            )
            VerticalMetricDivider()
            MetricValue(
                label = "Battery",
                value = batteryPct?.let { "$it%" } ?: "—",
                compact = true,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp)
            )
            VerticalMetricDivider()
            MetricValue(
                label = "Batt Temp",
                value = TelemetryFormatter.formatTemperature(battTemp),
                compact = true,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        SegmentedProgressBar(
            segments = listOf(
                BarSegment("RAM", ((ramPct ?: 0f) / 100f) * 0.45f, colors.memoryAccent),
                BarSegment("Storage", ((storagePct ?: 0f) / 100f) * 0.35f, colors.storageAccent),
                BarSegment("Battery", ((batteryPct ?: 0) / 100f) * 0.20f, colors.batteryAccent)
            ),
            barHeight = 6.dp
        )

        Spacer(modifier = Modifier.height(10.dp))

        MetricLegend(
            horizontal = true,
            entries = listOf(
                LegendEntry(
                    label = "RAM",
                    valueText = TelemetryFormatter.formatBytes(snapshot?.memory?.usedBytes?.value ?: -1L),
                    color = colors.memoryAccent
                ),
                LegendEntry(
                    label = "Disk",
                    valueText = TelemetryFormatter.formatBytes(snapshot?.storage?.usedBytes?.value ?: -1L),
                    color = colors.storageAccent
                ),
                LegendEntry(
                    label = "Batt",
                    valueText = batteryPct?.let { "$it%" } ?: "—",
                    color = colors.batteryAccent
                )
            )
        )
    }
}

@Composable
private fun VerticalMetricDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(34.dp)
            .background(PrismTheme.colors.divider)
    )
}

@Composable
private fun MemoryMonitoringCard(
    memory: MemorySnapshot?,
    onRefresh: () -> Unit
) {
    val colors = PrismTheme.colors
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

    MetricCard(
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
                            .weight(1.35f)
                            .height(112.dp)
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
            CompactOutlineButton(
                text = stringResource(R.string.action_refresh),
                icon = Icons.Outlined.Refresh,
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
    val thermalLabel = cpu?.thermalStatus?.value ?: cpu?.thermalStatus?.statusLabel ?: "—"
    val thermalColor = when {
        (cpu?.thermalSeverity ?: 0) >= 3 -> colors.criticalWarning
        (cpu?.thermalSeverity ?: 0) >= 1 -> colors.temperatureAccent
        else -> colors.batteryAccent
    }

    MetricCard(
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
        KeyValueRow(
            "Supported ABIs",
            cpu?.supportedAbis?.value?.joinToString(", ") ?: "—"
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = colors.divider,
            thickness = 1.dp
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
        Spacer(modifier = Modifier.height(8.dp))
        if (readableCores.isNotEmpty()) {
            Text(
                text = "Per-core clock frequencies",
                style = PrismTextStyles.supporting,
                color = colors.secondaryText
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                readableCores.forEach { core ->
                    val ratio = core.frequencyRatio ?: 0.5f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "CPU${core.coreIndex}",
                            style = PrismTextStyles.microMono,
                            color = colors.secondaryText,
                            modifier = Modifier.width(36.dp)
                        )
                        SegmentedProgressBar(
                            segments = listOf(
                                BarSegment("Core ${core.coreIndex}", ratio, colors.memoryAccent)
                            ),
                            barHeight = 5.dp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = TelemetryFormatter.formatFrequencyKHz(core.currentKHz.value),
                            style = PrismTextStyles.microMono,
                            color = colors.primaryText,
                            modifier = Modifier.width(64.dp)
                        )
                    }
                }
            }
        } else {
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
    val used = storage?.usedBytes?.value
    val total = storage?.totalBytes?.value
    val avail = storage?.availableBytes?.value
    val pct = storage?.utilizationPercent?.value

    MetricCard(
        title = stringResource(R.string.section_storage),
        icon = Icons.Outlined.Storage,
        iconTint = colors.storageAccent,
        trailingText = "${TelemetryFormatter.formatBytes(used ?: -1L)} of ${TelemetryFormatter.formatBytes(total ?: -1L)}",
        modifier = Modifier.testTag("storage_monitoring_card")
    ) {
        val categories = storage?.categories?.value
        val barSegments = if (categories != null && total != null && total > 0L) {
            listOfNotNull(
                categories.appsBytes?.takeIf { it > 0L }?.let {
                    BarSegment("Apps", it.toFloat() / total.toFloat(), colors.memoryAccent)
                },
                categories.imagesBytes?.takeIf { it > 0L }?.let {
                    BarSegment("Images", it.toFloat() / total.toFloat(), colors.storageAccent)
                },
                categories.videosBytes?.takeIf { it > 0L }?.let {
                    BarSegment("Videos", it.toFloat() / total.toFloat(), colors.temperatureAccent)
                },
                categories.audioBytes?.takeIf { it > 0L }?.let {
                    BarSegment("Audio", it.toFloat() / total.toFloat(), colors.networkAccent)
                },
                categories.documentsAndOtherBytes?.takeIf { it > 0L }?.let {
                    BarSegment("Other", it.toFloat() / total.toFloat(), colors.secondaryText)
                }
            ).ifEmpty {
                listOf(BarSegment("Used", (pct ?: 0f) / 100f, colors.storageAccent))
            }
        } else {
            listOf(BarSegment("Used", (pct ?: 0f) / 100f, colors.storageAccent))
        }

        SegmentedProgressBar(segments = barSegments, barHeight = 7.dp)

        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            MetricValue(
                label = "Used",
                value = TelemetryFormatter.formatBytes(used ?: -1L),
                compact = true,
                modifier = Modifier.weight(1f)
            )
            MetricValue(
                label = "Available",
                value = TelemetryFormatter.formatBytes(avail ?: -1L),
                compact = true,
                modifier = Modifier.weight(1f)
            )
            MetricValue(
                label = "Utilization",
                value = TelemetryFormatter.formatPercent(pct, 1),
                compact = true,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (categories != null) {
            HorizontalDivider(color = colors.divider, thickness = 1.dp)
            Spacer(modifier = Modifier.height(8.dp))
            MetricLegend(
                entries = listOfNotNull(
                    categories.appsBytes?.let { LegendEntry("Applications", TelemetryFormatter.formatBytes(it), colors.memoryAccent) },
                    categories.imagesBytes?.let { LegendEntry("Images", TelemetryFormatter.formatBytes(it), colors.storageAccent) },
                    categories.videosBytes?.let { LegendEntry("Videos", TelemetryFormatter.formatBytes(it), colors.temperatureAccent) },
                    categories.audioBytes?.let { LegendEntry("Audio", TelemetryFormatter.formatBytes(it), colors.networkAccent) },
                    categories.documentsAndOtherBytes?.let { LegendEntry("Documents & Other", TelemetryFormatter.formatBytes(it), colors.secondaryText) }
                )
            )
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
    val level = battery?.levelPercent?.value
    val chargeState = battery?.chargeState?.value
    val barColor = when {
        chargeState == BatteryChargeState.CHARGING -> colors.networkAccent
        (level ?: 100) <= 15 -> colors.criticalWarning
        (level ?: 100) <= 30 -> colors.temperatureAccent
        else -> colors.batteryAccent
    }

    MetricCard(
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
        SegmentedProgressBar(
            segments = listOf(BarSegment("Battery", (level ?: 0) / 100f, barColor)),
            barHeight = 6.dp
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            MetricValue(
                label = "Charge",
                value = level?.let { "$it%" } ?: "—",
                valueColor = barColor,
                compact = true,
                modifier = Modifier.weight(1f)
            )
            MetricValue(
                label = "Battery temp",
                value = TelemetryFormatter.formatTemperature(battery?.temperatureCelsius?.value),
                compact = true,
                modifier = Modifier.weight(1f)
            )
            MetricValue(
                label = "Voltage",
                value = TelemetryFormatter.formatVolts(battery?.voltageVolts?.value),
                compact = true,
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 10.dp),
            color = colors.divider,
            thickness = 1.dp
        )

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
        KeyValueRow(
            "Battery condition (OS)",
            battery?.healthCondition?.value ?: "Unavailable"
        )
        KeyValueRow(
            "Cycle count",
            battery?.cycleCount?.value?.toString()
                ?: battery?.cycleCount?.statusLabel ?: "Unavailable"
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Temperature comes from the battery thermistor. OS condition reflects controller status, not remaining maximum wear capacity %.",
            style = PrismTextStyles.supporting,
            color = colors.mutedText
        )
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

    MetricCard(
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
                MetricValue(
                    label = "Download",
                    value = downResult?.value?.let { TelemetryFormatter.formatThroughput(it) }
                        ?: downResult?.statusLabel ?: "—",
                    valueColor = colors.networkAccent,
                    compact = true
                )
                Spacer(modifier = Modifier.height(6.dp))
                MiniSparkline(
                    values = network?.history?.map { it.downloadBytesPerSec }.orEmpty(),
                    lineColor = colors.networkAccent,
                    emptyLabel = "Awaiting delta…"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                MetricValue(
                    label = "Upload",
                    value = upResult?.value?.let { TelemetryFormatter.formatThroughput(it) }
                        ?: upResult?.statusLabel ?: "—",
                    valueColor = colors.storageAccent,
                    compact = true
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
            color = colors.divider,
            thickness = 1.dp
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
    MetricCard(
        title = stringResource(R.string.section_device_info),
        icon = Icons.Outlined.PhoneAndroid,
        iconTint = colors.secondaryText,
        trailingText = deviceInfo?.androidVersion?.value ?: "",
        modifier = Modifier.testTag("device_info_card")
    ) {
        KeyValueRow("Manufacturer", deviceInfo?.manufacturer?.value ?: "Unavailable")
        KeyValueRow("Model", deviceInfo?.model?.value ?: "Unavailable")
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
        KeyValueRow("Display", deviceInfo?.displayResolution?.value ?: "Unavailable")
        KeyValueRow(
            "Refresh rate",
            deviceInfo?.refreshRateHz?.value?.let { String.format(java.util.Locale.US, "%.0f Hz", it) }
                ?: "Unavailable"
        )
        KeyValueRow("Uptime", TelemetryFormatter.formatUptime(deviceInfo?.uptimeMillis?.value))
        KeyValueRow("Thermal status", deviceInfo?.thermalStatus?.value ?: "Unavailable")
    }
}
