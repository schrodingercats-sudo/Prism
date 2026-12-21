package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AccentPreset
import com.example.model.DisplayMode
import com.example.model.GridDensity
import com.example.model.SystemSnapshot
import com.example.model.ThemeMode
import com.example.model.WidgetConfig
import com.example.model.WidgetMetricKey
import com.example.model.WidgetSizePreset
import com.example.ui.components.CompactOutlineButton
import com.example.ui.components.WidgetPreview
import com.example.ui.theme.PrismTextStyles
import com.example.ui.theme.PrismTheme

private val CardBackgroundSwatches: List<Pair<String, Long?>> = listOf(
    "Theme" to null,
    "Charcoal" to 0xFF191919,
    "Obsidian" to 0xFF0E0E0E,
    "Slate" to 0xFF1A1F29,
    "Graphite" to 0xFF232326,
    "Paper" to 0xFFFFFFFF
)

private val UpdateIntervalOptions: List<Pair<String, Int>> = listOf(
    "15 min" to 15,
    "30 min" to 30,
    "60 min" to 60,
    "Manual" to 0
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetCustomizerEditor(
    config: WidgetConfig,
    snapshot: SystemSnapshot?,
    onConfigChange: (WidgetConfig) -> Unit,
    onApply: () -> Unit,
    applyButtonLabel: String,
    allowSizeSelection: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = PrismTheme.colors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        WidgetPreview(
            config = config,
            snapshot = snapshot,
            modifier = Modifier.testTag("widget_live_preview")
        )

        if (allowSizeSelection) {
            SectionLabel("Widget size & layout")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WidgetSizePreset.entries.forEach { preset ->
                    SelectChip(
                        label = "${preset.label} ${preset.gridTag}",
                        selected = config.sizePreset == preset,
                        onClick = { onConfigChange(config.copy(sizePreset = preset)) }
                    )
                }
            }
        }

        SectionLabel("Widget theme")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThemeMode.entries.forEach { mode ->
                SelectChip(
                    label = mode.label,
                    selected = config.themeMode == mode,
                    onClick = { onConfigChange(config.copy(themeMode = mode)) }
                )
            }
        }

        SectionLabel("Accent palette")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AccentPreset.entries.forEach { preset ->
                SelectChip(
                    label = preset.label,
                    selected = config.accentPreset == preset,
                    accentDot = Color(preset.memoryHex),
                    onClick = { onConfigChange(config.copy(accentPreset = preset)) }
                )
            }
        }

        SectionLabel("Card background")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CardBackgroundSwatches.forEach { (label, hex) ->
                SelectChip(
                    label = label,
                    selected = config.customBackgroundColor == hex,
                    accentDot = hex?.let { Color(it) },
                    onClick = { onConfigChange(config.copy(customBackgroundColor = hex)) }
                )
            }
        }

        // Background opacity
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SectionLabel("Background opacity")
                Text(
                    text = "${(config.backgroundOpacity * 100).toInt()}%",
                    style = PrismTextStyles.legendValue,
                    color = colors.primaryText
                )
            }
            Slider(
                value = config.backgroundOpacity,
                onValueChange = { onConfigChange(config.copy(backgroundOpacity = it)) },
                valueRange = 0.35f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = colors.memoryAccent,
                    activeTrackColor = colors.memoryAccent,
                    inactiveTrackColor = colors.inactiveBlock
                )
            )
        }

        // Corner radius
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SectionLabel("Corner radius")
                Text(
                    text = "${config.cornerRadiusDp} dp",
                    style = PrismTextStyles.legendValue,
                    color = colors.primaryText
                )
            }
            Slider(
                value = config.cornerRadiusDp.toFloat(),
                onValueChange = { onConfigChange(config.copy(cornerRadiusDp = it.toInt())) },
                valueRange = 8f..28f,
                colors = SliderDefaults.colors(
                    thumbColor = colors.memoryAccent,
                    activeTrackColor = colors.memoryAccent,
                    inactiveTrackColor = colors.inactiveBlock
                )
            )
        }

        SectionLabel("Memory grid density")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GridDensity.entries.forEach { density ->
                SelectChip(
                    label = density.label,
                    selected = config.gridDensity == density,
                    onClick = { onConfigChange(config.copy(gridDensity = density)) }
                )
            }
        }

        SectionLabel("Display mode")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DisplayMode.entries.forEach { mode ->
                SelectChip(
                    label = mode.label,
                    selected = config.displayMode == mode,
                    onClick = { onConfigChange(config.copy(displayMode = mode)) }
                )
            }
        }

        SectionLabel("Visible metrics & order")
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val orderedAll = config.visibleMetrics + WidgetMetricKey.entries.filterNot { it in config.visibleMetrics }
            orderedAll.forEach { metricKey ->
                val enabled = metricKey in config.visibleMetrics
                val idx = config.visibleMetrics.indexOf(metricKey)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.secondarySurface)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Switch(
                            checked = enabled,
                            onCheckedChange = { checked ->
                                val next = config.visibleMetrics.toMutableList()
                                if (checked && metricKey !in next) {
                                    next.add(metricKey)
                                } else if (!checked && next.size > 1) {
                                    next.remove(metricKey)
                                }
                                onConfigChange(config.copy(visibleMetrics = next))
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.background,
                                checkedTrackColor = colors.memoryAccent
                            )
                        )
                        Text(
                            text = metricKey.label,
                            style = PrismTextStyles.metricLabel,
                            color = if (enabled) colors.primaryText else colors.mutedText
                        )
                    }
                    if (enabled) {
                        Row {
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        val next = config.visibleMetrics.toMutableList()
                                        val item = next.removeAt(idx)
                                        next.add(idx - 1, item)
                                        onConfigChange(config.copy(visibleMetrics = next))
                                    }
                                },
                                enabled = idx > 0
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowUpward,
                                    contentDescription = "Move ${metricKey.label} up",
                                    tint = if (idx > 0) colors.primaryText else colors.mutedText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (idx in 0 until config.visibleMetrics.lastIndex) {
                                        val next = config.visibleMetrics.toMutableList()
                                        val item = next.removeAt(idx)
                                        next.add(idx + 1, item)
                                        onConfigChange(config.copy(visibleMetrics = next))
                                    }
                                },
                                enabled = idx in 0 until config.visibleMetrics.lastIndex
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDownward,
                                    contentDescription = "Move ${metricKey.label} down",
                                    tint = if (idx < config.visibleMetrics.lastIndex) colors.primaryText else colors.mutedText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = colors.divider, thickness = 1.dp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Show last updated timestamp", style = PrismTextStyles.metricLabel, color = colors.primaryText)
                Text("Displays exact time of last widget snapshot", style = PrismTextStyles.supporting, color = colors.mutedText)
            }
            Switch(
                checked = config.showTimestamp,
                onCheckedChange = { onConfigChange(config.copy(showTimestamp = it)) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.background,
                    checkedTrackColor = colors.memoryAccent
                )
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionLabel("Background update frequency")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UpdateIntervalOptions.forEach { (label, mins) ->
                    SelectChip(
                        label = label,
                        selected = config.updateIntervalMinutes == mins,
                        onClick = { onConfigChange(config.copy(updateIntervalMinutes = mins)) }
                    )
                }
            }
            Text(
                text = "Android WorkManager enforces a 15-minute minimum periodic background interval. Tap the widget's Refresh button anytime for an immediate snapshot.",
                style = PrismTextStyles.supporting,
                color = colors.mutedText
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        CompactOutlineButton(
            text = applyButtonLabel,
            icon = Icons.Outlined.Check,
            onClick = onApply,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("apply_widget_config_button")
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = PrismTextStyles.metricLabel,
        color = PrismTheme.colors.secondaryText
    )
}

@Composable
fun SelectChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentDot: Color? = null
) {
    val colors = PrismTheme.colors
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(shape)
            .background(if (selected) colors.memoryAccent.copy(alpha = 0.16f) else colors.secondarySurface)
            .border(1.dp, if (selected) colors.memoryAccent else colors.cardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (accentDot != null) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentDot)
                    .border(0.5.dp, colors.cardBorder, RoundedCornerShape(2.dp))
            )
        }
        Text(
            text = label,
            style = PrismTextStyles.supporting,
            color = if (selected) colors.memoryAccent else colors.primaryText
        )
    }
}
