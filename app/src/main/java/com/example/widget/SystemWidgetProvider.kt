package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.example.data.PrismGraph
import com.example.model.WidgetSizePreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

abstract class SystemWidgetProvider(
    private val defaultPreset: WidgetSizePreset
) : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH_WIDGET,
            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_POWER_DISCONNECTED,
            Intent.ACTION_BOOT_COMPLETED -> {
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        WidgetUpdateWorker.refreshAllActiveWidgets(context.applicationContext)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val graph = PrismGraph.get(context.applicationContext)
                var minInterval = 15
                appWidgetIds.forEach { id ->
                    val cfg = graph.preferencesRepository.getWidgetConfig(id, defaultPreset)
                    if (cfg.updateIntervalMinutes in 15 until minInterval || minInterval == 0) {
                        minInterval = cfg.updateIntervalMinutes
                    }
                    WidgetUpdateWorker.refreshSingleWidget(context.applicationContext, id, defaultPreset)
                }
                WidgetScheduler.schedulePeriodicUpdates(context.applicationContext, minInterval)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                WidgetUpdateWorker.refreshSingleWidget(context.applicationContext, appWidgetId, defaultPreset)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repo = PrismGraph.get(context.applicationContext).preferencesRepository
                appWidgetIds.forEach { repo.deleteWidgetConfig(it) }
                if (!WidgetUpdateWorker.hasAnyActiveWidgets(context.applicationContext)) {
                    WidgetScheduler.cancelAll(context.applicationContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        if (!WidgetUpdateWorker.hasAnyActiveWidgets(context.applicationContext)) {
            WidgetScheduler.cancelAll(context.applicationContext)
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.prism.ACTION_REFRESH_WIDGET"
        const val EXTRA_WIDGET_ID = "extra_widget_id"
    }
}

class SmallSystemWidgetProvider : SystemWidgetProvider(WidgetSizePreset.SMALL_2X2)
class MediumSystemWidgetProvider : SystemWidgetProvider(WidgetSizePreset.MEDIUM_4X2)
class LargeSystemWidgetProvider : SystemWidgetProvider(WidgetSizePreset.LARGE_4X4)
class ExtendedSystemWidgetProvider : SystemWidgetProvider(WidgetSizePreset.EXTENDED_4X5)
