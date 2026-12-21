package com.example.data

import com.example.data.local.MonitoringSampleDao
import com.example.data.local.MonitoringSampleEntity
import com.example.model.AppUsageSnapshot
import com.example.model.AppUsageSortOrder
import com.example.model.DeviceInfoSnapshot
import com.example.model.NetworkSamplePoint
import com.example.model.StorageSnapshot
import com.example.model.SystemSnapshot
import com.example.monitor.AppUsageMonitor
import com.example.monitor.BatteryMonitor
import com.example.monitor.CpuMonitor
import com.example.monitor.DeviceInfoMonitor
import com.example.monitor.MemoryMonitor
import com.example.monitor.NetworkMonitor
import com.example.monitor.StorageMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SystemMetricsRepository(
    private val memoryMonitor: MemoryMonitor,
    private val cpuMonitor: CpuMonitor,
    private val storageMonitor: StorageMonitor,
    private val batteryMonitor: BatteryMonitor,
    private val networkMonitor: NetworkMonitor,
    private val deviceInfoMonitor: DeviceInfoMonitor,
    private val appUsageMonitor: AppUsageMonitor,
    private val sampleDao: MonitoringSampleDao
) {
    @Volatile
    private var cachedStorage: StorageSnapshot? = null

    @Volatile
    private var cachedDeviceInfo: DeviceInfoSnapshot? = null

    @Volatile
    private var lastExpensiveSampleMillis: Long = 0L

    @Volatile
    private var lastPersistedHistoryMillis: Long = 0L

    @Volatile
    private var historySeeded: Boolean = false

    val historySamples: Flow<List<MonitoringSampleEntity>> = sampleDao.observeRecentSamples(limit = 120)

    suspend fun captureSnapshot(
        forceFullRefresh: Boolean = false,
        persistHistory: Boolean = false,
        origin: String = "dashboard"
    ): SystemSnapshot = withContext(Dispatchers.IO) {
        if (!historySeeded) {
            seedNetworkHistoryFromRoom()
            historySeeded = true
        }

        val now = System.currentTimeMillis()
        val memory = memoryMonitor.sample()
        val battery = batteryMonitor.sample()
        val network = networkMonitor.sample()
        val cpu = cpuMonitor.sample()

        val shouldSampleExpensive = forceFullRefresh ||
            cachedStorage == null ||
            cachedDeviceInfo == null ||
            (now - lastExpensiveSampleMillis) >= EXPENSIVE_SAMPLE_INTERVAL_MS

        val storage = if (shouldSampleExpensive) {
            storageMonitor.sample().also { cachedStorage = it }
        } else {
            cachedStorage ?: storageMonitor.sample().also { cachedStorage = it }
        }

        val deviceInfo = if (shouldSampleExpensive) {
            deviceInfoMonitor.sample().also {
                cachedDeviceInfo = it
                lastExpensiveSampleMillis = now
            }
        } else {
            val base = cachedDeviceInfo ?: deviceInfoMonitor.sample().also {
                cachedDeviceInfo = it
                lastExpensiveSampleMillis = now
            }
            // Keep uptime fresh on every tick without re-querying DisplayManager
            base.copy(
                uptimeMillis = base.uptimeMillis.copy(
                    value = android.os.SystemClock.elapsedRealtime(),
                    timestampMillis = now
                ),
                thermalStatus = cpu.thermalStatus
            )
        }

        val snapshot = SystemSnapshot(
            memory = memory,
            cpu = cpu,
            storage = storage,
            battery = battery,
            network = network,
            deviceInfo = deviceInfo,
            capturedAtMillis = now
        )

        val shouldPersist = persistHistory || (now - lastPersistedHistoryMillis >= HISTORY_PERSIST_INTERVAL_MS)
        if (shouldPersist) {
            lastPersistedHistoryMillis = now
            persistSample(snapshot, origin)
        }

        snapshot
    }

    suspend fun sampleAppUsage(sortOrder: AppUsageSortOrder): AppUsageSnapshot = withContext(Dispatchers.IO) {
        appUsageMonitor.sample(sortOrder)
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        sampleDao.clearAll()
    }

    private suspend fun seedNetworkHistoryFromRoom() {
        runCatching {
            val recent = sampleDao.getRecentSamples(limit = 36).reversed()
            val netPoints = recent.mapNotNull { row ->
                val down = row.downloadBytesPerSec
                val up = row.uploadBytesPerSec
                if (down != null && up != null) {
                    NetworkSamplePoint(row.timestampMillis, down, up)
                } else {
                    null
                }
            }
            networkMonitor.seedHistory(netPoints)
        }
    }

    private suspend fun persistSample(snapshot: SystemSnapshot, origin: String) {
        runCatching {
            sampleDao.insertSample(
                MonitoringSampleEntity(
                    timestampMillis = snapshot.capturedAtMillis,
                    ramUsedBytes = snapshot.memory.usedBytes.value,
                    ramTotalBytes = snapshot.memory.totalBytes.value,
                    ramPercent = snapshot.memory.utilizationPercent.value,
                    storageUsedBytes = snapshot.storage.usedBytes.value,
                    storageTotalBytes = snapshot.storage.totalBytes.value,
                    storagePercent = snapshot.storage.utilizationPercent.value,
                    batteryPercent = snapshot.battery.levelPercent.value,
                    batteryTempCelsius = snapshot.battery.temperatureCelsius.value,
                    downloadBytesPerSec = snapshot.network.downloadBytesPerSec.value,
                    uploadBytesPerSec = snapshot.network.uploadBytesPerSec.value,
                    thermalStatus = snapshot.cpu.thermalStatus.value,
                    origin = origin
                )
            )
            sampleDao.pruneOldSamples(keepCount = 500)
        }
    }

    companion object {
        private const val EXPENSIVE_SAMPLE_INTERVAL_MS = 10_000L
        private const val HISTORY_PERSIST_INTERVAL_MS = 30_000L
    }
}
