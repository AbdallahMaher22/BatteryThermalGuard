package com.abdallahmaher.batteryguard.data.repository

import android.app.AppOpsManager
import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Process
import android.provider.Settings

data class AppUsageInfo(
    val packageName: String,
    val appName: String,
    val totalTimeInForegroundMs: Long,
    val lastTimeUsed: Long,
    val launchCount: Int
)

enum class UsageSort { DURATION, LAST_USED }

/**
 * غلاف حول UsageStatsManager.
 * ملاحظة: أندرويد لا يوفر لتطبيقات الطرف الثالث بيانات استهلاك بطارية دقيقة (mAh) لكل تطبيق،
 * لذلك نعتمد على "وقت الاستخدام الفعلي في المقدمة" كمؤشر تقريبي موثوق للاستهلاك النسبي.
 */
class UsageStatsHelper(private val context: Context) {

    fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings() {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /**
     * يرجع قائمة استهلاك التطبيقات بين وقتين، مرتبة حسب [sort].
     */
    fun getUsageBetween(from: Long, to: Long, sort: UsageSort = UsageSort.DURATION): List<AppUsageInfo> {
        if (!hasUsageAccess()) return emptyList()

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val stats: List<UsageStats> = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, from, to)
        val pm = context.packageManager

        val merged = stats
            .filter { it.totalTimeInForeground > 0 }
            .groupBy { it.packageName }
            .map { (pkg, list) ->
                val totalTime = list.sumOf { it.totalTimeInForeground }
                val lastUsed = list.maxOf { it.lastTimeUsed }
                AppUsageInfo(
                    packageName = pkg,
                    appName = resolveAppName(pm, pkg),
                    totalTimeInForegroundMs = totalTime,
                    lastTimeUsed = lastUsed,
                    launchCount = list.size
                )
            }
            .filter { isLikelyUserFacing(pm, it.packageName) }

        return when (sort) {
            UsageSort.DURATION -> merged.sortedByDescending { it.totalTimeInForegroundMs }
            UsageSort.LAST_USED -> merged.sortedByDescending { it.lastTimeUsed }
        }
    }

    /**
     * التطبيقات التي كانت نشطة (استُخدمت) خلال آخر [withinMinutes] دقيقة — تقريب لـ"تطبيقات الخلفية النشطة".
     */
    fun getRecentlyActivePackages(withinMinutes: Long = 30): List<AppUsageInfo> {
        val to = System.currentTimeMillis()
        val from = to - withinMinutes * 60_000
        return getUsageBetween(from, to, UsageSort.LAST_USED)
    }

    private fun resolveAppName(pm: PackageManager, pkg: String): String {
        return try {
            val ai = pm.getApplicationInfo(pkg, 0)
            pm.getApplicationLabel(ai).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            pkg
        }
    }

    private fun isLikelyUserFacing(pm: PackageManager, pkg: String): Boolean {
        return try {
            val ai = pm.getApplicationInfo(pkg, 0)
            // استبعاد تطبيقات النظام الأساسية اللي المستخدم مش هيقدر يقفلها أصلًا (زي التطبيق ده نفسه ما بيستبعدش نفسه هنا عمدًا)
            (ai.flags and ApplicationInfo.FLAG_SYSTEM) == 0 || (ai.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }
}
