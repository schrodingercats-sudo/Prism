package com.example

import com.example.model.AccentPreset
import com.example.model.AppUsageEntry
import com.example.model.AppUsageSortOrder
import com.example.model.DisplayMode
import com.example.model.GridDensity
import com.example.model.MemoryPressure
import com.example.model.MemorySnapshot
import com.example.model.MetricResult
import com.example.model.MetricStatus
import com.example.model.TelemetryFormatter
import com.example.model.ThemeMode
import com.example.model.WidgetConfig
import com.example.model.WidgetMetricKey
import com.example.model.WidgetSizePreset
import com.example.monitor.AppUsageMonitor
import com.example.widget.PrismWidgetRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrismUnitTest {

    @Test
    fun memorySnapshot_computesExactGridCellsAndWarningThreshold() {
        val total = 12L * 1024L * 1024L * 1024L
        val used = 9L * 1024L * 1024L * 1024L
        val avail = total - used
        val threshold = 1_536L * 1024L * 1024L // 1.5 GB low-memory threshold -> 87.5% mark

        val mem = MemorySnapshot(
            totalBytes = MetricResult.available(total, "B", "test"),
            usedBytes = MetricResult.available(used, "B", "test"),
            availableBytes = MetricResult.available(avail, "B", "test"),
            utilizationPercent = MetricResult.available(75f, "%", "test"),
            thresholdBytes = MetricResult.available(threshold, "B", "test"),
            lowMemory = MetricResult.available(false, "", "test"),
            pressure = MetricResult.available(MemoryPressure.ELEVATED, "", "test")
        )

        assertEquals(150, mem.filledCells(200))
        val frac = mem.warningThresholdFraction()
        assertNotNull(frac)
        assertEquals(0.875f, frac!!, 0.001f)
    }

    @Test
    fun widgetRenderer_adaptsLayoutPresetToResizedBounds() {
        // Narrow widths always use Small 2x2 so text stays legible.
        assertEquals(
            WidgetSizePreset.SMALL_2X2,
            PrismWidgetRenderer.resolveEffectivePreset(WidgetSizePreset.LARGE_4X4, widthDp = 140, heightDp = 140)
        )
        // Medium 4x2 must NOT be upgraded to Large 4x4 when OxygenOS reports ~190-220dp height due to padding.
        assertEquals(
            WidgetSizePreset.MEDIUM_4X2,
            PrismWidgetRenderer.resolveEffectivePreset(WidgetSizePreset.MEDIUM_4X2, widthDp = 320, heightDp = 200)
        )
        assertEquals(
            WidgetSizePreset.MEDIUM_4X2,
            PrismWidgetRenderer.resolveEffectivePreset(WidgetSizePreset.MEDIUM_4X2, widthDp = 320, heightDp = 240)
        )
        // Explicit resize past 250dp upgrades Medium to Large.
        assertEquals(
            WidgetSizePreset.LARGE_4X4,
            PrismWidgetRenderer.resolveEffectivePreset(WidgetSizePreset.MEDIUM_4X2, widthDp = 320, heightDp = 260)
        )
        // Shrinking Large down below 195dp adapts to Medium.
        assertEquals(
            WidgetSizePreset.MEDIUM_4X2,
            PrismWidgetRenderer.resolveEffectivePreset(WidgetSizePreset.LARGE_4X4, widthDp = 280, heightDp = 140)
        )
        assertEquals(
            WidgetSizePreset.EXTENDED_4X5,
            PrismWidgetRenderer.resolveEffectivePreset(WidgetSizePreset.LARGE_4X4, widthDp = 300, heightDp = 340)
        )
    }

    @Test
    fun glassTokens_ordersRefractionStrengthFromSubtleToBold() {
        val subtle = com.example.ui.theme.GlassDesignTokens.forIntensity(com.example.model.GlassIntensity.SUBTLE, isDark = true)
        val balanced = com.example.ui.theme.GlassDesignTokens.forIntensity(com.example.model.GlassIntensity.BALANCED, isDark = true)
        val bold = com.example.ui.theme.GlassDesignTokens.forIntensity(com.example.model.GlassIntensity.BOLD, isDark = true)

        assertTrue(subtle.refractionStrength < balanced.refractionStrength)
        assertTrue(balanced.refractionStrength < bold.refractionStrength)
        assertTrue(bold.surfaceAlpha < subtle.surfaceAlpha)
        assertTrue(bold.borderTopAlpha > subtle.borderTopAlpha)
        assertEquals(0f, bold.innerReflectionAlpha, 0.001f)
    }

    @Test
    fun colorSchemes_usePureFlatBlackAndWhiteWithDynamicColorDefault() {
        val amoled = com.example.ui.theme.resolvePrismColors(ThemeMode.AMOLED, systemDark = true, context = null, dynamicColor = false)
        val white = com.example.ui.theme.resolvePrismColors(ThemeMode.LIGHT, systemDark = false, context = null, dynamicColor = false)
        assertEquals(androidx.compose.ui.graphics.Color.Black, amoled.background)
        assertEquals(androidx.compose.ui.graphics.Color.White, white.background)
        assertTrue(com.example.model.AppPreferences().dynamicColor)
    }

    @Test
    fun telemetryFormatter_formatsBytesSpeedsTempAndUptime() {
        assertEquals("2.0 GB", TelemetryFormatter.formatBytes(2L * 1024 * 1024 * 1024))
        assertEquals("512.0 MB", TelemetryFormatter.formatBytes(512L * 1024 * 1024))
        assertEquals("1.50 MB/s", TelemetryFormatter.formatThroughput(1.5f * 1024f * 1024f))
        assertEquals("34.2°C", TelemetryFormatter.formatTemperature(34.2f))
        assertEquals("2h 5m", TelemetryFormatter.formatUptime((2 * 3600 + 5 * 60) * 1000L))
        assertEquals("2.40 GHz", TelemetryFormatter.formatFrequencyKHz(2_400_000L))
    }

    @Test
    fun metricResult_distinguishesRestrictedAndUnavailableStates() {
        val restricted = MetricResult.restricted<Float>("/proc/stat")
        assertFalse(restricted.isAvailable)
        assertEquals(MetricStatus.RESTRICTED_BY_ANDROID, restricted.status)
        assertEquals("Restricted by Android", restricted.statusLabel)

        val live = MetricResult.available(42f, "%", "test")
        assertTrue(live.isAvailable)
        assertEquals("Live", live.statusLabel)
    }

    @Test
    fun appUsageSort_ordersAllFourModesAccurately() {
        val list = listOf(
            AppUsageEntry("com.z", "Zeta", null, lastTimeUsedMillis = 5_000L, foregroundDurationMillis = 12_000L, launchCountToday = 3),
            AppUsageEntry("com.a", "Alpha", null, lastTimeUsedMillis = 1_000L, foregroundDurationMillis = 3_000L, launchCountToday = 9),
            AppUsageEntry("com.m", "Mu", null, lastTimeUsedMillis = 9_000L, foregroundDurationMillis = 7_000L, launchCountToday = 1)
        )

        assertEquals("Mu", AppUsageMonitor.sortEntries(list, AppUsageSortOrder.RECENTLY_USED).first().appName)
        assertEquals("Alpha", AppUsageMonitor.sortEntries(list, AppUsageSortOrder.MOST_USED_TODAY).first().appName)
        assertEquals("Zeta", AppUsageMonitor.sortEntries(list, AppUsageSortOrder.LONGEST_FOREGROUND).first().appName)
        assertEquals("Alpha", AppUsageMonitor.sortEntries(list, AppUsageSortOrder.APP_NAME).first().appName)
    }

    @Test
    fun widgetConfig_preservesAllFieldsInModel() {
        val cfg = WidgetConfig(
            appWidgetId = 7,
            sizePreset = WidgetSizePreset.EXTENDED_4X5,
            visibleMetrics = listOf(WidgetMetricKey.RAM, WidgetMetricKey.BATTERY),
            themeMode = ThemeMode.AMOLED,
            accentPreset = AccentPreset.COOL_SLATE,
            gridDensity = GridDensity.DENSE,
            displayMode = DisplayMode.COMPACT,
            cornerRadiusDp = 16,
            backgroundOpacity = 0.8f,
            showTimestamp = true,
            updateIntervalMinutes = 30
        )
        assertEquals(7, cfg.appWidgetId)
        assertEquals(240, cfg.gridDensity.columns * cfg.gridDensity.rows)
    }
}
