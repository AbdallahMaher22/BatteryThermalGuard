package com.abdallahmaher.batteryguard.data.repository

import android.app.ActivityManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

data class BackgroundAppInfo(
    val packageName: String,
    val appName: String
)

/**
 * إغلاق "مخفف" لتطبيقات الخلفية عبر killBackgroundProcesses.
 * ملاحظة مهمة: هذه ليست عملية Force-Stop حقيقية — النظام قد يعيد تشغيل
 * أي تطبيق يحتاجه فعليًا (خدمة مرتبطة، إشعار نشط، إلخ)، وهذا سلوك أندرويد
 * الطبيعي لحماية استقرار النظام، وليس قصورًا في هذا التطبيق.
 */
class BackgroundAppsHelper(private val context: Context) {

    private val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val pm = context.packageManager

    fun listCandidateBackgroundApps(usageHelper: UsageStatsHelper): List<BackgroundAppInfo> {
        val recentlyUsed = usageHelper.getRecentlyActivePackages(withinMinutes = 60)
            .map { it.packageName }
            .toSet()

        val installed = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        return installed
            .filter { it.packageName != context.packageName }
            .filter { it.packageName in recentlyUsed || (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null } // فقط تطبيقات لها واجهة (مش خدمات نظام خام)
            .map { BackgroundAppInfo(it.packageName, pm.getApplicationLabel(it).toString()) }
            .distinctBy { it.packageName }
            .sortedBy { it.appName }
    }

    /** يغلق تطبيق واحد. يرجع true لو نجح الاستدعاء (لا يضمن عدم إعادة تشغيله). */
    fun closeApp(packageName: String): Boolean {
        return try {
            am.killBackgroundProcesses(packageName)
            true
        } catch (e: SecurityException) {
            false
        }
    }

    /** يغلق كل التطبيقات في القائمة، ويرجع عدد اللي اتنفذلها الاستدعاء بنجاح. */
    fun closeAll(packages: List<String>): Int {
        var count = 0
        for (pkg in packages) {
            if (closeApp(pkg)) count++
        }
        return count
    }
}
