package com.example.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PrismGraph
import com.example.model.SystemSnapshot
import com.example.model.WidgetConfig
import com.example.model.WidgetSizePreset
import com.example.ui.screens.WidgetCustomizerEditor
import com.example.ui.theme.PrismAppTheme
import com.example.ui.theme.PrismTextStyles
import com.example.ui.theme.PrismTheme
import kotlinx.coroutines.launch

class WidgetConfigurationActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Default to CANCELED if user backs out before applying
        setResult(Activity.RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val detectedPreset = detectPresetForWidget(appWidgetId)
        val graph = PrismGraph.get(applicationContext)

        setContent {
            var draftConfig by remember {
                mutableStateOf(WidgetConfig(appWidgetId = appWidgetId, sizePreset = detectedPreset))
            }
            var snapshot by remember { mutableStateOf<SystemSnapshot?>(null) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(appWidgetId) {
                draftConfig = graph.preferencesRepository.getWidgetConfig(appWidgetId, detectedPreset)
                snapshot = graph.metricsRepository.captureSnapshot(forceFullRefresh = true, persistHistory = false)
            }

            PrismAppTheme(themeMode = draftConfig.themeMode) {
                val colors = PrismTheme.colors
                Scaffold(
                    containerColor = colors.background
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = stringResource(R.string.widget_config_title),
                                            style = PrismTextStyles.pageHeading,
                                            color = colors.primaryText
                                        )
                                        Text(
                                            text = "Widget #$appWidgetId · ${draftConfig.sizePreset.label} ${draftConfig.sizePreset.gridTag}",
                                            style = PrismTextStyles.supporting,
                                            color = colors.secondaryText
                                        )
                                    }
                                    IconButton(onClick = { finish() }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Cancel configuration",
                                            tint = colors.secondaryText
                                        )
                                    }
                                }
                            }

                            item {
                                WidgetCustomizerEditor(
                                    config = draftConfig,
                                    snapshot = snapshot,
                                    onConfigChange = { draftConfig = it },
                                    applyButtonLabel = stringResource(R.string.action_save_widget),
                                    onApply = {
                                        scope.launch {
                                            graph.preferencesRepository.saveWidgetConfig(draftConfig)
                                            WidgetUpdateWorker.refreshSingleWidget(
                                                applicationContext,
                                                appWidgetId,
                                                draftConfig.sizePreset
                                            )
                                            WidgetScheduler.schedulePeriodicUpdates(
                                                applicationContext,
                                                draftConfig.updateIntervalMinutes
                                            )
                                            val resultValue = Intent().putExtra(
                                                AppWidgetManager.EXTRA_APPWIDGET_ID,
                                                appWidgetId
                                            )
                                            setResult(Activity.RESULT_OK, resultValue)
                                            finish()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun detectPresetForWidget(widgetId: Int): WidgetSizePreset {
        val providerClassName = runCatching {
            AppWidgetManager.getInstance(this)?.getAppWidgetInfo(widgetId)?.provider?.className
        }.getOrNull() ?: return WidgetSizePreset.LARGE_4X4

        return when {
            providerClassName.contains("Small") -> WidgetSizePreset.SMALL_2X2
            providerClassName.contains("Medium") -> WidgetSizePreset.MEDIUM_4X2
            providerClassName.contains("Extended") -> WidgetSizePreset.EXTENDED_4X5
            else -> WidgetSizePreset.LARGE_4X4
        }
    }
}
