package com.abdallahmaher.batteryguard.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TempLogDao {

    @Insert
    suspend fun insert(log: TempLogEntity)

    @Query("SELECT * FROM temp_logs WHERE timestamp BETWEEN :from AND :to ORDER BY timestamp ASC")
    suspend fun getBetween(from: Long, to: Long): List<TempLogEntity>

    @Query("SELECT * FROM temp_logs ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 200): Flow<List<TempLogEntity>>

    @Query("DELETE FROM temp_logs WHERE timestamp < :before")
    suspend fun deleteOlderThan(before: Long)
}
