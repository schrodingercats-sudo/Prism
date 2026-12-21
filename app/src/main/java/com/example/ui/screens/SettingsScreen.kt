package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppPreferences
import com.example.model.MetricStatus
import com.example.model.SystemSnapshot
import com.example.model.ThemeMode
import com.example.model.WidgetConfig
import com.example.ui.components.CompactOutlineButton
import com.example.ui.components.KeyValueRow
import com.example.ui.components.MetricCard
import com.example.ui.components.StatusIndicator
import com.example.ui.theme.PrismTextStyles
import com.example.ui.theme.PrismTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    snapshot: SystemSnapshot?,
    appPreferences: AppPreferences,
    widgetConfigs: Map<Int, WidgetConfig>,
    hasUsagePermission: Boolean,
    onThemeChange: (ThemeMode) -> Unit,
    onSamplingIntervalChange: (Int) -> Unit,
    onSaveWidgetConfig: (WidgetConfig) -> Unit,
    onRefreshAllWidgets: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = PrismTheme.colors

    var selectedWidgetId by remember { mutableIntStateOf(0) }
    val activeSourceConfig = if (selectedWidgetId == 0) {
        appPreferences.defaultWidgetConfig
    } else {
        widgetConfigs[selectedWidgetId] ?: appPreferences.defaultWidgetConfig.copy(appWidgetId = selectedWidgetId)
    }

    var draftConfig by remember(selectedWidgetId, activeSourceConfig) {
        mutableStateOf(activeSourceConfig)
    }
    var savedBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(savedBanner) {
        if (savedBanner != null) {
            kotlinx.coroutines.delay(2500)
            savedBanner = null
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "settings_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.nav_settings),
                            style = PrismTextStyles.pageHeading,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Widget studio, dashboard themes & permissions",
                            style = PrismTextStyles.supporting,
                            color = colors.secondaryText
                        )
                    }
                    CompactOutlineButton(
                        text = "Sync widgets",
                        icon = Icons.Outlined.Refresh,
                        onClick = onRefreshAllWidgets,
                        modifier = Modifier.testTag("sync_all_widgets_button")
                    )
                }
            }

            item(key = "widget_studio_card") {
                MetricCard(
                    title = stringResource(R.string.section_widget_studio),
                    icon = Icons.Outlined.Widgets,
                    iconTint = colors.memoryAccent,
                    trailingText = savedBanner ?: if (selectedWidgetId == 0) "Default" else "Widget #$selectedWidgetId",
                    modifier = Modifier.testTag("widget_studio_card")
                ) {
                    if (widgetConfigs.isNotEmpty()) {
                        Text(
                            text = "Select widget instance",
                            style = PrismTextStyles.supporting,
                            color = colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SelectChip(
                                label = "Default template",
                                selected = selectedWidgetId == 0,
                                onClick = { selectedWidgetId = 0 }
                            )
                            widgetConfigs.values.sortedBy { it.appWidgetId }.forEach { wc ->
                                SelectChip(
                                    label = "#${wc.appWidgetId} · ${wc.sizePreset.gridTag}",
                                    selected = selectedWidgetId == wc.appWidgetId,
                                    onClick = { selectedWidgetId = wc.appWidgetId }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    WidgetCustomizerEditor(
                        config = draftConfig,
                        snapshot = snapshot,
                        onConfigChange = { draftConfig = it },
                        onApply = {
                            onSaveWidgetConfig(draftConfig)
                            savedBanner = "Saved & refreshed"
                        },
                        applyButtonLabel = if (selectedWidgetId == 0) {
                            "Save default & refresh widgets"
                        } else {
                            "Apply to widget #$selectedWidgetId"
                        }
                    )
                }
            }

            item(key = "dashboard_prefs_card") {
                MetricCard(
                    title = "Dashboard appearance & polling",
                    icon = Icons.Outlined.Palette,
                    iconTint = colors.storageAccent
                ) {
                    Text(
                        text = "Application theme",
                        style = PrismTextStyles.metricLabel,
                        color = colors.secondaryText
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            SelectChip(
                                label = mode.label,
                                selected = appPreferences.themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                modifier = Modifier.testTag("app_theme_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Foreground dashboard refresh rate",
                        style = PrismTextStyles.metricLabel,
                        color = colors.secondaryText
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 5).forEach { sec ->
                            SelectChip(
                                label = "${sec}s",
                                selected = appPreferences.dashboardSamplingSeconds == sec,
                                onClick = { onSamplingIntervalChange(sec) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Live polling runs only while Prism is open and pauses immediately when backgrounded.",
                        style = PrismTextStyles.supporting,
                        color = colors.mutedText
                    )
                }
            }

            item(key = "permissions_privacy_card") {
                MetricCard(
                    title = stringResource(R.string.section_permissions_privacy),
                    icon = Icons.Outlined.Security,
                    iconTint = colors.batteryAccent,
                    trailingContent = {
                        StatusIndicator(
                            label = "Offline",
                            status = MetricStatus.AVAILABLE
                        )
                    }
                ) {
                    KeyValueRow(
                        "Usage Access (optional)",
                        if (hasUsagePermission) "Granted" else "Not granted",
                        valueColor = if (hasUsagePermission) colors.batteryAccent else colors.temperatureAccent
                    )
                    KeyValueRow("Network state", "Granted (install-time)")
                    KeyValueRow("Internet permission", "Not requested")
                    KeyValueRow("Cloud / Analytics", "None")

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.offline_privacy_statement),
                        style = PrismTextStyles.supporting,
                        color = colors.mutedText
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    CompactOutlineButton(
                        text = if (hasUsagePermission) "Manage Usage Access" else stringResource(R.string.action_enable_usage_access),
                        icon = Icons.Outlined.Security,
                        onClick = {
                            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(intent) }
                        }
                    )
                }
            }

            item(key = "settings_bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
