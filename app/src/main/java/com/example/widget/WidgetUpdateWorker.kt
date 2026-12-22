package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.PrismGraph
import com.example.model.WidgetSizePreset
import kotlinx.coroutines.flow.first

class WidgetUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            refreshAllActiveWidgets(applicationContext)
            Result.success()
        } catch (_: Throwable) {
            Result.retry()
        }
    }

    companion object {
        private val ALL_PROVIDERS: List<Pair<Class<out SystemWidgetProvider>, WidgetSizePreset>> = listOf(
            SmallSystemWidgetProvider::class.java to WidgetSizePreset.SMALL_2X2,
            MediumSystemWidgetProvider::class.java to WidgetSizePreset.MEDIUM_4X2,
            LargeSystemWidgetProvider::class.java to WidgetSizePreset.LARGE_4X4,
            ExtendedSystemWidgetProvider::class.java to WidgetSizePreset.EXTENDED_4X5
        )

        /**
         * Registers rich generated RemoteViews previews in the Android 15+ widget picker
         * for all four Prism widget providers. Static sample data is strictly confined to
         * preview rendering; installed widgets always display live device telemetry.
         */
        fun registerGeneratedPreviews(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
            val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
            ALL_PROVIDERS.forEach { (providerClass, preset) ->
                runCatching {
                    val component = ComponentName(context, providerClass)
                    val previewViews = PrismWidgetRenderer.buildPreviewRemoteViews(context, preset)
                    appWidgetManager.setWidgetPreview(
                        component,
                        AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                        previewViews
                    )
                }
            }
        }

        suspend fun refreshAllActiveWidgets(context: Context): Int {
            val appWidgetManager = AppWidgetManager.getInstance(context) ?: return 0
            val graph = PrismGraph.get(context)
            val snapshot = graph.metricsRepository.captureSnapshot(
                forceFullRefresh = true,
                persistHistory = true,
                origin = "widget"
            )
            val dynamicColor = graph.preferencesRepository.appPreferences.first().dynamicColor
            var updatedCount = 0

            ALL_PROVIDERS.forEach { (providerClass, defaultPreset) ->
                val ids = appWidgetManager.getAppWidgetIds(ComponentName(context, providerClass))
                ids.forEach { widgetId ->
                    val config = graph.preferencesRepository.getWidgetConfig(widgetId, defaultPreset)
                    val options = appWidgetManager.getAppWidgetOptions(widgetId)
                    val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
                    val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
                    val remoteViews = PrismWidgetRenderer.buildRemoteViews(
                        context = context,
                        appWidgetId = widgetId,
                        config = config,
                        snapshot = snapshot,
                        widthDp = minW,
                        heightDp = minH,
                        dynamicColorEnabled = dynamicColor
                    )
                    appWidgetManager.updateAppWidget(widgetId, remoteViews)
                    updatedCount++
                }
            }
            return updatedCount
        }

        suspend fun refreshSingleWidget(
            context: Context,
            appWidgetId: Int,
            defaultPreset: WidgetSizePreset
        ) {
            val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
            val graph = PrismGraph.get(context)
            val snapshot = graph.metricsRepository.captureSnapshot(
                forceFullRefresh = true,
                persistHistory = false,
                origin = "widget"
            )
            val dynamicColor = graph.preferencesRepository.appPreferences.first().dynamicColor
            val config = graph.preferencesRepository.getWidgetConfig(appWidgetId, defaultPreset)
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            val remoteViews = PrismWidgetRenderer.buildRemoteViews(
                context = context,
                appWidgetId = appWidgetId,
                config = config,
                snapshot = snapshot,
                widthDp = minW,
                heightDp = minH,
                dynamicColorEnabled = dynamicColor
            )
            appWidgetManager.updateAppWidget(appWidgetId, remoteViews)
        }

        fun hasAnyActiveWidgets(context: Context): Boolean {
            val appWidgetManager = AppWidgetManager.getInstance(context) ?: return false
            return ALL_PROVIDERS.any { (providerClass, _) ->
                appWidgetManager.getAppWidgetIds(ComponentName(context, providerClass)).isNotEmpty()
            }
        }
    }
}
