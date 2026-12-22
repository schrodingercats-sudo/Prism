package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppPreferences
import com.example.model.GlassIntensity
import com.example.model.ThemeMode
import com.example.model.WidgetConfig
import com.example.model.WidgetSizePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.prismDataStore: DataStore<Preferences> by preferencesDataStore(name = "prism_preferences")

class PreferencesRepository(private val dataStore: DataStore<Preferences>) {

    constructor(context: Context) : this(context.applicationContext.prismDataStore)

    private object Keys {
        val APP_THEME = stringPreferencesKey("app_theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val DASHBOARD_SAMPLING_SECONDS = intPreferencesKey("dashboard_sampling_seconds")
        val GLASS_INTENSITY = stringPreferencesKey("glass_intensity")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val DEFAULT_WIDGET_CONFIG = stringPreferencesKey("default_widget_config")
        val CONFIGURED_WIDGET_IDS = stringSetPreferencesKey("configured_widget_ids")

        fun widgetConfigKey(appWidgetId: Int) = stringPreferencesKey("widget_config_$appWidgetId")
    }

    val appPreferences: Flow<AppPreferences> = dataStore.data.map { prefs ->
        val theme = runCatching {
            ThemeMode.valueOf(prefs[Keys.APP_THEME] ?: ThemeMode.DARK.name)
        }.getOrDefault(ThemeMode.DARK)
        val sampling = (prefs[Keys.DASHBOARD_SAMPLING_SECONDS] ?: 2).coerceIn(1, 10)
        val glassIntensity = runCatching {
            GlassIntensity.valueOf(prefs[Keys.GLASS_INTENSITY] ?: GlassIntensity.BOLD.name)
        }.getOrDefault(GlassIntensity.BOLD)
        val reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false
        val hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true
        val dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true
        val defaultWidgetJson = prefs[Keys.DEFAULT_WIDGET_CONFIG]
        val defaultWidget = if (defaultWidgetJson != null) {
            WidgetConfig.fromJson(defaultWidgetJson, 0)
        } else {
            WidgetConfig(appWidgetId = 0)
        }
        AppPreferences(
            themeMode = theme,
            dynamicColor = dynamicColor,
            dashboardSamplingSeconds = sampling,
            glassIntensity = glassIntensity,
            reducedMotion = reducedMotion,
            hapticFeedback = hapticFeedback,
            defaultWidgetConfig = defaultWidget
        )
    }

    val allWidgetConfigs: Flow<Map<Int, WidgetConfig>> = dataStore.data.map { prefs ->
        val ids = prefs[Keys.CONFIGURED_WIDGET_IDS].orEmpty()
        buildMap {
            ids.forEach { rawId ->
                val id = rawId.toIntOrNull() ?: return@forEach
                val json = prefs[Keys.widgetConfigKey(id)]
                if (json != null) {
                    put(id, WidgetConfig.fromJson(json, id))
                }
            }
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[Keys.APP_THEME] = mode.name
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_COLOR] = enabled
        }
    }

    suspend fun setDashboardSamplingSeconds(seconds: Int) {
        dataStore.edit { prefs ->
            prefs[Keys.DASHBOARD_SAMPLING_SECONDS] = seconds.coerceIn(1, 10)
        }
    }

    suspend fun setGlassIntensity(intensity: GlassIntensity) {
        dataStore.edit { prefs ->
            prefs[Keys.GLASS_INTENSITY] = intensity.name
        }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.REDUCED_MOTION] = enabled
        }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.HAPTIC_FEEDBACK] = enabled
        }
    }

    suspend fun saveDefaultWidgetConfig(config: WidgetConfig) {
        dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_WIDGET_CONFIG] = config.copy(appWidgetId = 0).toJson()
        }
    }

    suspend fun getWidgetConfig(
        appWidgetId: Int,
        defaultPreset: WidgetSizePreset = WidgetSizePreset.LARGE_4X4
    ): WidgetConfig {
        val prefs = dataStore.data.first()
        val stored = prefs[Keys.widgetConfigKey(appWidgetId)]
        if (stored != null) {
            return WidgetConfig.fromJson(stored, appWidgetId)
        }
        val defaultJson = prefs[Keys.DEFAULT_WIDGET_CONFIG]
        val base = if (defaultJson != null) {
            WidgetConfig.fromJson(defaultJson, appWidgetId)
        } else {
            WidgetConfig(appWidgetId = appWidgetId)
        }
        return base.copy(appWidgetId = appWidgetId, sizePreset = defaultPreset)
    }

    suspend fun saveWidgetConfig(config: WidgetConfig) {
        dataStore.edit { prefs ->
            prefs[Keys.widgetConfigKey(config.appWidgetId)] = config.toJson()
            val updatedIds = prefs[Keys.CONFIGURED_WIDGET_IDS].orEmpty().toMutableSet()
            updatedIds.add(config.appWidgetId.toString())
            prefs[Keys.CONFIGURED_WIDGET_IDS] = updatedIds
        }
    }

    suspend fun deleteWidgetConfig(appWidgetId: Int) {
        dataStore.edit { prefs ->
            prefs.remove(Keys.widgetConfigKey(appWidgetId))
            val updatedIds = prefs[Keys.CONFIGURED_WIDGET_IDS].orEmpty().toMutableSet()
            updatedIds.remove(appWidgetId.toString())
            prefs[Keys.CONFIGURED_WIDGET_IDS] = updatedIds
        }
    }
}
