package com.abdallahmaher.batteryguard.service

import android.app.*
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.abdallahmaher.batteryguard.MainActivity
import com.abdallahmaher.batteryguard.R
import com.abdallahmaher.batteryguard.data.db.AppDatabase
import com.abdallahmaher.batteryguard.data.db.TempLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * خدمة أمامية خفيفة جدًا: تاخد عينة كل [SAMPLE_INTERVAL_MS] فقط (دقيقتين تقريبًا)
 * لدرجة حرارة البطارية والحالة الحرارية والتطبيق النشط، وتخزنها محليًا.
 * العينة نفسها سريعة (قراءة قيمة + كتابة صف في قاعدة بيانات)، فالأثر على
 * البطارية والحرارة يكون ضئيل جدًا مقارنة بالفائدة (ده الفرق بين "مراقبة" و"سبب المشكلة").
 */
class MonitorService : Service() {

    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private lateinit var db: AppDatabase

    override fun onCreate() {
        super.onCreate()
        db = AppDatabase.getInstance(applicationContext)
        startForeground(NOTIFICATION_ID, buildNotification())
        scope.launch { samplingLoop() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private suspend fun samplingLoop() {
        while (true) {
            try {
                takeSample()
            } catch (e: Exception) {
                // تجاهل عينة فاشلة، الأهم استمرار الخدمة
            }
            delay(SAMPLE_INTERVAL_MS)
        }
    }

    private suspend fun takeSample() {
        val batteryIntent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        if (tempTenths < 0) return
        val tempC = tempTenths / 10f

        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val thermalStatus = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            pm.currentThermalStatus
        } else 0

        val isScreenOn = pm.isInteractive

        val topPackage = getForegroundPackage()

        db.tempLogDao().insert(
            TempLogEntity(
                timestamp = System.currentTimeMillis(),
                batteryTempCelsius = tempC,
                thermalStatus = thermalStatus,
                topForegroundPackage = topPackage,
                isCharging = isCharging,
                isScreenOn = isScreenOn
            )
        )

        // تنظيف السجلات الأقدم من 30 يوم عشان قاعدة البيانات تفضل خفيفة
        db.tempLogDao().deleteOlderThan(System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000)
    }

    private fun getForegroundPackage(): String? {
        return try {
            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_BEST, now - 60_000, now)
            stats?.maxByOrNull { it.lastTimeUsed }?.packageName
        } catch (e: Exception) {
            null
        }
    }

    private fun buildNotification(): Notification {
        val channelId = "monitor_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                getString(R.string.monitor_notification_title),
                NotificationManager.IMPORTANCE_MIN
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, openAppIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle(getString(R.string.monitor_notification_title))
            .setContentText(getString(R.string.monitor_notification_text))
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setContentIntent(pendingIntent)
            .build()
    }

    companion object {
        private const val NOTIFICATION_ID = 101
        private const val SAMPLE_INTERVAL_MS = 2 * 60 * 1000L // كل دقيقتين

        fun start(context: Context) {
            val intent = Intent(context, MonitorService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
