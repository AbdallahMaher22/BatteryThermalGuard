package com.abdallahmaher.batteryguard.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * عينة حرارة واحدة يتم تسجيلها بشكل دوري بواسطة MonitorService.
 * thermalStatus: قيم PowerManager.THERMAL_STATUS_* (0 = طبيعي وهكذا تصاعديًا).
 */
@Entity(tableName = "temp_logs")
data class TempLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val batteryTempCelsius: Float,
    val thermalStatus: Int,
    val topForegroundPackage: String?,   // آخر تطبيق كان في المقدمة وقت أخذ العينة
    val isCharging: Boolean,
    val isScreenOn: Boolean
)
