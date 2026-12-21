package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MonitoringDatabase
import com.example.data.local.MonitoringSampleEntity
import com.example.data.preferences.PreferencesRepository
import com.example.model.AccentPreset
import com.example.model.AppUsageEntry
import com.example.model.AppUsageSortOrder
import com.example.model.BatteryChargeState
import com.example.model.BatterySnapshot
import com.example.model.CpuSnapshot
import com.example.model.DeviceInfoSnapshot
import com.example.model.DisplayMode
import com.example.model.GridDensity
import com.example.model.MemoryPressure
import com.example.model.MemorySnapshot
import com.example.model.MetricResult
import com.example.model.MetricStatus
import com.example.model.NetworkSnapshot
import com.example.model.StorageSnapshot
import com.example.model.SystemSnapshot
import com.example.model.ThemeMode
import com.example.model.WidgetConfig
import com.example.model.WidgetMetricKey
import com.example.model.WidgetSizePreset
import com.example.monitor.AppUsageMonitor
import com.example.monitor.NetworkMonitor
import com.example.widget.PrismWidgetRenderer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrismMonitoringTest {

    @Test
    fun `memory snapshot calculates filled cells and warning threshold accurately`() {
        val total = 8L * 1024L * 1024L * 1024L // 8 GB
        val used = 6L * 1024L * 1024L * 1024L // 6 GB (75%)
        val avail = total - used
        val threshold = 1L * 1024L * 1024L * 1024L // 1 GB low-memory threshold -> 87.5% used mark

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
        val thresholdFraction = mem.warningThresholdFraction()
        assertNotNull(thresholdFraction)
        assertEquals(0.875f, thresholdFraction!!, 0.001f)
    }

    @Test
    fun `network monitor computes real delta throughput and handles counter resets`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var rx = 10_000L
        var tx = 5_000L
        var elapsed = 1_000L
        var wall = 100_000L

        val monitor = NetworkMonitor(
            context = context,
            rxBytesProvider = { rx },
            txBytesProvider = { tx },
            elapsedRealtimeProvider = { elapsed },
            wallClockProvider = { wall }
        )

        // First sample establishes baseline -> LOADING
        val first = monitor.sample()
        assertEquals(MetricStatus.LOADING, first.downloadBytesPerSec.status)

        // Second sample after 2s: +20,000 B RX (10,000 B/s), +4,000 B TX (2,000 B/s)
        rx = 30_000L
        tx = 9_000L
        elapsed = 3_000L
        wall = 102_000L
        val second = monitor.sample()
        assertEquals(MetricStatus.AVAILABLE, second.downloadBytesPerSec.status)
        assertEquals(10_000f, second.downloadBytesPerSec.value!!, 0.5f)
        assertEquals(2_000f, second.uploadBytesPerSec.value!!, 0.5f)
        assertEquals(1, second.history.size)

        // Counter reset (negative delta) -> UNAVAILABLE, never negative throughput
        rx = 1_000L
        tx = 500L
        elapsed = 5_000L
        wall = 104_000L
        val resetSample = monitor.sample()
        assertEquals(MetricStatus.UNAVAILABLE, resetSample.downloadBytesPerSec.status)
        assertNull(resetSample.downloadBytesPerSec.value)
    }

    @Test
    fun `network monitor handles unsupported traffic stats honestly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val monitor = NetworkMonitor(
            context = context,
            rxBytesProvider = { -1L },
            txBytesProvider = { -1L }
        )
        val snap = monitor.sample()
        assertEquals(MetricStatus.UNSUPPORTED, snap.downloadBytesPerSec.status)
        assertEquals(MetricStatus.UNSUPPORTED, snap.totalRxSinceBootBytes.status)
    }

    @Test
    fun `widget config serializes and deserializes all customization options`() {
        val original = WidgetConfig(
            appWidgetId = 42,
            sizePreset = WidgetSizePreset.EXTENDED_4X5,
            visibleMetrics = listOf(WidgetMetricKey.BATTERY, WidgetMetricKey.RAM, WidgetMetricKey.NETWORK),
            themeMode = ThemeMode.AMOLED,
            customBackgroundColor = 0xFF1A1F29,
            backgroundOpacity = 0.85f,
            accentPreset = AccentPreset.COOL_SLATE,
            cornerRadiusDp = 18,
            gridDensity = GridDensity.DENSE,
            displayMode = DisplayMode.COMPACT,
            showTimestamp = false,
            updateIntervalMinutes = 30
        )

        val restored = WidgetConfig.fromJson(original.toJson(), fallbackWidgetId = 0)
        assertEquals(original, restored)
    }

    @Test
    fun `widget renderer adapts preset dynamically to resized launcher dimensions`() {
        assertEquals(
            WidgetSizePreset.SMALL_2X2,
            PrismWidgetRenderer.resolveEffectivePreset(WidgetSizePreset.LARGE_4X4, widthDp = 150, heightDp = 140)
        )
        assertEquals(
            WidgetSizePreset.MEDIUM_4X2,
            PrismWidgetRenderer.resolveEffectivePreset(WidgetSizePreset.LARGE_4X4, widthDp = 300, heightDp = 140)
        )
        assertEquals(
            WidgetSizePreset.LARGE_4X4,
            PrismWidgetRenderer.resolveEffectivePreset(WidgetSizePreset.MEDIUM_4X2, widthDp = 300, heightDp = 260)
        )
        assertEquals(
            WidgetSizePreset.EXTENDED_4X5,
            PrismWidgetRenderer.resolveEffectivePreset(WidgetSizePreset.LARGE_4X4, widthDp = 320, heightDp = 340)
        )
    }

    @Test
    fun `widget renderer produces valid remote views for all four widget sizes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val snapshot = createTestSnapshot()

        WidgetSizePreset.entries.forEachIndexed { idx, preset ->
            val config = WidgetConfig(appWidgetId = idx + 1, sizePreset = preset)
            val views = PrismWidgetRenderer.buildRemoteViews(
                context = context,
                appWidgetId = idx + 1,
                config = config,
                snapshot = snapshot
            )
            assertNotNull(views)
            assertEquals(R.layout.widget_prism_root, views.layoutId)
        }
    }

    @Test
    fun `preferences repository persists and removes independent widget configs`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        val cfg1 = WidgetConfig(appWidgetId = 101, sizePreset = WidgetSizePreset.SMALL_2X2, themeMode = ThemeMode.AMOLED)
        val cfg2 = WidgetConfig(appWidgetId = 102, sizePreset = WidgetSizePreset.EXTENDED_4X5, themeMode = ThemeMode.LIGHT)

        repo.saveWidgetConfig(cfg1)
        repo.saveWidgetConfig(cfg2)

        assertEquals(ThemeMode.AMOLED, repo.getWidgetConfig(101).themeMode)
        assertEquals(ThemeMode.LIGHT, repo.getWidgetConfig(102).themeMode)

        repo.deleteWidgetConfig(101)
        val remaining = repo.allWidgetConfigs.first()
        assertTrue(!remaining.containsKey(101))
        assertTrue(remaining.containsKey(102))
    }

    @Test
    fun `room database persists and prunes local monitoring samples`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MonitoringDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.sampleDao()
            for (i in 1..10) {
                dao.insertSample(
                    MonitoringSampleEntity(
                        timestampMillis = i * 1000L,
                        ramUsedBytes = 4_000_000_000L,
                        ramTotalBytes = 8_000_000_000L,
                        ramPercent = 50f + i,
                        storageUsedBytes = 64_000_000_000L,
                        storageTotalBytes = 128_000_000_000L,
                        storagePercent = 50f,
                        batteryPercent = 80,
                        batteryTempCelsius = 31.5f,
                        downloadBytesPerSec = 1024f,
                        uploadBytesPerSec = 512f,
                        thermalStatus = "Nominal",
                        origin = "test"
                    )
                )
            }
            dao.pruneOldSamples(keepCount = 5)
            val recent = dao.getRecentSamples(limit = 20)
            assertEquals(5, recent.size)
            assertEquals(10_000L, recent.first().timestampMillis)
        } finally {
            db.close()
        }
    }

    @Test
    fun `app usage sorting orders entries deterministically`() {
        val entries = listOf(
            AppUsageEntry("com.b", "Beta", null, lastTimeUsedMillis = 1000L, foregroundDurationMillis = 5000L, launchCountToday = 2),
            AppUsageEntry("com.a", "Alpha", null, lastTimeUsedMillis = 3000L, foregroundDurationMillis = 1000L, launchCountToday = 10),
            AppUsageEntry("com.c", "Gamma", null, lastTimeUsedMillis = 2000L, foregroundDurationMillis = 9000L, launchCountToday = 4)
        )
        assertEquals("Alpha", AppUsageMonitor.sortEntries(entries, AppUsageSortOrder.RECENTLY_USED).first().appName)
        assertEquals("Alpha", AppUsageMonitor.sortEntries(entries, AppUsageSortOrder.MOST_USED_TODAY).first().appName)
        assertEquals("Gamma", AppUsageMonitor.sortEntries(entries, AppUsageSortOrder.LONGEST_FOREGROUND).first().appName)
        assertEquals("Alpha", AppUsageMonitor.sortEntries(entries, AppUsageSortOrder.APP_NAME).first().appName)
    }

    private fun createTestSnapshot(): SystemSnapshot {
        val now = 1_700_000_000_000L
        return SystemSnapshot(
            memory = MemorySnapshot(
                totalBytes = MetricResult.available(8L * 1024 * 1024 * 1024, "B", "test", now),
                usedBytes = MetricResult.available(5L * 1024 * 1024 * 1024, "B", "test", now),
                availableBytes = MetricResult.available(3L * 1024 * 1024 * 1024, "B", "test", now),
                utilizationPercent = MetricResult.available(62.5f, "%", "test", now),
                thresholdBytes = MetricResult.available(1L * 1024 * 1024 * 1024, "B", "test", now),
                lowMemory = MetricResult.available(false, "", "test", now),
                pressure = MetricResult.available(MemoryPressure.NORMAL, "", "test", now)
            ),
            cpu = CpuSnapshot(
                architecture = MetricResult.available("aarch64", "", "test", now),
                supportedAbis = MetricResult.available(listOf("arm64-v8a"), "", "test", now),
                logicalCores = MetricResult.available(8, "cores", "test", now),
                socManufacturer = MetricResult.available("Qualcomm", "", "test", now),
                socModel = MetricResult.available("SM8650", "", "test", now),
                systemCpuUtilizationPercent = MetricResult.restricted("/proc/stat", timestampMillis = now),
                appProcessCpuPercent = MetricResult.available(1.2f, "%", "test", now),
                appElapsedCpuMillis = MetricResult.available(250L, "ms", "test", now),
                coreFrequencies = emptyList(),
                thermalStatus = MetricResult.available("Nominal", "", "test", now),
                thermalSeverity = 0
            ),
            storage = StorageSnapshot(
                totalBytes = MetricResult.available(256L * 1024 * 1024 * 1024, "B", "test", now),
                usedBytes = MetricResult.available(128L * 1024 * 1024 * 1024, "B", "test", now),
                availableBytes = MetricResult.available(128L * 1024 * 1024 * 1024, "B", "test", now),
                utilizationPercent = MetricResult.available(50f, "%", "test", now),
                categories = MetricResult.permissionDenied("StorageStatsManager", timestampMillis = now)
            ),
            battery = BatterySnapshot(
                levelPercent = MetricResult.available(82, "%", "test", now),
                chargeState = MetricResult.available(BatteryChargeState.DISCHARGING, "", "test", now),
                chargeSource = MetricResult.available("Battery", "", "test", now),
                temperatureCelsius = MetricResult.available(32.4f, "°C", "test", now),
                voltageVolts = MetricResult.available(4.12f, "V", "test", now),
                currentMilliamps = MetricResult.available(-340f, "mA", "test", now),
                estimatedPowerWatts = MetricResult.available(1.40f, "W", "test", now),
                technology = MetricResult.available("Li-ion", "", "test", now),
                healthCondition = MetricResult.available("Good", "", "test", now),
                cycleCount = MetricResult.unavailable("test", timestampMillis = now)
            ),
            network = NetworkSnapshot(
                connectionType = MetricResult.available("Wi-Fi", "", "test", now),
                isConnected = true,
                isMetered = MetricResult.available(false, "", "test", now),
                downloadBytesPerSec = MetricResult.available(125_000f, "B/s", "test", now),
                uploadBytesPerSec = MetricResult.available(24_000f, "B/s", "test", now),
                totalRxSinceBootBytes = MetricResult.available(512_000_000L, "B", "test", now),
                totalTxSinceBootBytes = MetricResult.available(96_000_000L, "B", "test", now),
                sampleTimestampMillis = now,
                history = emptyList()
            ),
            deviceInfo = DeviceInfoSnapshot(
                manufacturer = MetricResult.available("Google", "", "test", now),
                model = MetricResult.available("Pixel", "", "test", now),
                androidVersion = MetricResult.available("Android 16", "", "test", now),
                apiLevel = MetricResult.available(36, "API", "test", now),
                securityPatch = MetricResult.available("2026-12-05", "", "test", now),
                processorSummary = MetricResult.available("8 cores", "", "test", now),
                totalPhysicalRamBytes = MetricResult.available(8L * 1024 * 1024 * 1024, "B", "test", now),
                displayResolution = MetricResult.available("1080 × 2400", "px", "test", now),
                refreshRateHz = MetricResult.available(120f, "Hz", "test", now),
                uptimeMillis = MetricResult.available(3_600_000L, "ms", "test", now),
                thermalStatus = MetricResult.available("Nominal", "", "test", now)
            ),
            capturedAtMillis = now
        )
    }
}
