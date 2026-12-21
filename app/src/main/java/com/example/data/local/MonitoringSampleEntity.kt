package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "monitoring_samples")
data class MonitoringSampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long,
    val ramUsedBytes: Long?,
    val ramTotalBytes: Long?,
    val ramPercent: Float?,
    val storageUsedBytes: Long?,
    val storageTotalBytes: Long?,
    val storagePercent: Float?,
    val batteryPercent: Int?,
    val batteryTempCelsius: Float?,
    val downloadBytesPerSec: Float?,
    val uploadBytesPerSec: Float?,
    val thermalStatus: String?,
    val origin: String = "dashboard"
)
