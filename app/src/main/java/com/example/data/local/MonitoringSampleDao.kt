package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MonitoringSampleDao {
    @Query("SELECT * FROM monitoring_samples ORDER BY timestampMillis DESC LIMIT :limit")
    fun observeRecentSamples(limit: Int = 120): Flow<List<MonitoringSampleEntity>>

    @Query("SELECT * FROM monitoring_samples ORDER BY timestampMillis DESC LIMIT :limit")
    suspend fun getRecentSamples(limit: Int = 60): List<MonitoringSampleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSample(sample: MonitoringSampleEntity)

    @Query(
        """
        DELETE FROM monitoring_samples
        WHERE id NOT IN (
            SELECT id FROM monitoring_samples ORDER BY timestampMillis DESC LIMIT :keepCount
        )
        """
    )
    suspend fun pruneOldSamples(keepCount: Int = 500)

    @Query("DELETE FROM monitoring_samples")
    suspend fun clearAll()
}
