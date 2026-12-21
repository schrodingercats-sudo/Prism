package com.example.data

import android.content.Context
import com.example.data.local.MonitoringDatabase
import com.example.data.preferences.PreferencesRepository
import com.example.monitor.AppUsageMonitor
import com.example.monitor.BatteryMonitor
import com.example.monitor.CpuMonitor
import com.example.monitor.DeviceInfoMonitor
import com.example.monitor.MemoryMonitor
import com.example.monitor.NetworkMonitor
import com.example.monitor.StorageMonitor

/**
 * Lightweight manual dependency graph shared across Activities, ViewModel, AppWidgetProviders, and WorkManager.
 */
class PrismGraph private constructor(appContext: Context) {
    val database: MonitoringDatabase = MonitoringDatabase.getInstance(appContext)
    val preferencesRepository: PreferencesRepository = PreferencesRepository(appContext)

    val memoryMonitor = MemoryMonitor(appContext)
    val cpuMonitor = CpuMonitor(appContext)
    val storageMonitor = StorageMonitor(appContext)
    val batteryMonitor = BatteryMonitor(appContext)
    val networkMonitor = NetworkMonitor(appContext)
    val deviceInfoMonitor = DeviceInfoMonitor(appContext, cpuMonitor)
    val appUsageMonitor = AppUsageMonitor(appContext)

    val metricsRepository = SystemMetricsRepository(
        memoryMonitor = memoryMonitor,
        cpuMonitor = cpuMonitor,
        storageMonitor = storageMonitor,
        batteryMonitor = batteryMonitor,
        networkMonitor = networkMonitor,
        deviceInfoMonitor = deviceInfoMonitor,
        appUsageMonitor = appUsageMonitor,
        sampleDao = database.sampleDao()
    )

    companion object {
        @Volatile
        private var INSTANCE: PrismGraph? = null

        fun get(context: Context): PrismGraph {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PrismGraph(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
