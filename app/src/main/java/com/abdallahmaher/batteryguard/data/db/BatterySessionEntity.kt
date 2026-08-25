package com.abdallahmaher.batteryguard.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * جلسة بطارية واحدة: من لحظة فصل الشاحن حتى توصيله من جديد.
 * endTime = null يعني إن الجلسة لسه شغالة (الشاحن لسه مفصول).
 */
@Entity(tableName = "battery_sessions")
data class BatterySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTime: Long,          // وقت فصل الشاحن (millis)
    val endTime: Long? = null,    // وقت توصيل الشاحن تاني (millis)
    val startBatteryPct: Int,
    val endBatteryPct: Int? = null
)
