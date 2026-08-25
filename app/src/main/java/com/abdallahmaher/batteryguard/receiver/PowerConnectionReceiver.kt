package com.abdallahmaher.batteryguard.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import com.abdallahmaher.batteryguard.data.db.AppDatabase
import com.abdallahmaher.batteryguard.data.db.BatterySessionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * يسجل بداية/نهاية "جلسة بطارية" = الفترة من فصل الشاحن حتى توصيله من جديد.
 */
class PowerConnectionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val db = AppDatabase.getInstance(context.applicationContext)
        val batteryPct = getBatteryPercentage(context)

        CoroutineScope(Dispatchers.IO).launch {
            when (intent.action) {
                Intent.ACTION_POWER_DISCONNECTED -> {
                    // بداية جلسة جديدة (الهاتف بقى على البطارية)
                    val open = db.batterySessionDao().getOpenSession()
                    if (open == null) {
                        db.batterySessionDao().insert(
                            BatterySessionEntity(
                                startTime = System.currentTimeMillis(),
                                startBatteryPct = batteryPct
                            )
                        )
                    }
                }
                Intent.ACTION_POWER_CONNECTED -> {
                    // قفل الجلسة المفتوحة
                    val open = db.batterySessionDao().getOpenSession()
                    if (open != null) {
                        db.batterySessionDao().update(
                            open.copy(
                                endTime = System.currentTimeMillis(),
                                endBatteryPct = batteryPct
                            )
                        )
                    }
                }
            }
        }
    }

    private fun getBatteryPercentage(context: Context): Int {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }
}
