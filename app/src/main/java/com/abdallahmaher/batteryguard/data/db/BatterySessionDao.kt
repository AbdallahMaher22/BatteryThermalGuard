package com.abdallahmaher.batteryguard.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BatterySessionDao {

    @Insert
    suspend fun insert(session: BatterySessionEntity): Long

    @Update
    suspend fun update(session: BatterySessionEntity)

    @Query("SELECT * FROM battery_sessions WHERE endTime IS NULL ORDER BY startTime DESC LIMIT 1")
    suspend fun getOpenSession(): BatterySessionEntity?

    @Query("SELECT * FROM battery_sessions ORDER BY startTime DESC")
    fun observeAll(): Flow<List<BatterySessionEntity>>

    @Query("SELECT * FROM battery_sessions WHERE endTime IS NOT NULL ORDER BY startTime DESC LIMIT 30")
    suspend fun getRecentClosed(): List<BatterySessionEntity>
}
