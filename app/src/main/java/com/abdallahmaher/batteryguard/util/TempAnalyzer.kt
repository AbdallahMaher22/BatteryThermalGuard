package com.abdallahmaher.batteryguard.util

import com.abdallahmaher.batteryguard.data.db.TempLogEntity

data class AppHeatContribution(
    val packageName: String,
    val sampleCountAtHighTemp: Int,
    val avgTempDuringUsage: Float
)

data class DailyThermalReport(
    val date: String,
    val avgTemp: Float,
    val maxTemp: Float,
    val minutesAtElevatedStatus: Int,   // دقائق كانت فيها الحالة الحرارية أعلى من "طبيعي"
    val topSuspectApps: List<AppHeatContribution>,
    val causes: List<ThermalCause>
)

data class ThermalCause(
    val title: String,
    val explanation: String,
    val solution: String
)

/**
 * تحليل بسيط قائم على القواعد (Rule-based) لبيانات الحرارة المسجّلة محليًا.
 * الهدف: استنتاج "الاشتباه" في أسباب ارتفاع الحرارة من خلال ربط العينات ذات
 * الحرارة الأعلى بالتطبيق الذي كان في المقدمة وقتها — مش قراءة مباشرة من النظام
 * (أندرويد لا يوفر هذه البيانات مباشرة لأي تطبيق).
 */
object TempAnalyzer {

    private const val ELEVATED_TEMP_THRESHOLD_C = 38.0f

    fun buildDailyReport(date: String, logs: List<TempLogEntity>): DailyThermalReport {
        if (logs.isEmpty()) {
            return DailyThermalReport(date, 0f, 0f, 0, emptyList(), emptyList())
        }

        val avg = logs.map { it.batteryTempCelsius }.average().toFloat()
        val max = logs.maxOf { it.batteryTempCelsius }
        val elevatedLogs = logs.filter { it.batteryTempCelsius >= ELEVATED_TEMP_THRESHOLD_C }

        val suspects = elevatedLogs
            .filter { it.topForegroundPackage != null }
            .groupBy { it.topForegroundPackage!! }
            .map { (pkg, entries) ->
                AppHeatContribution(
                    packageName = pkg,
                    sampleCountAtHighTemp = entries.size,
                    avgTempDuringUsage = entries.map { it.batteryTempCelsius }.average().toFloat()
                )
            }
            .sortedByDescending { it.sampleCountAtHighTemp }
            .take(5)

        val causes = mutableListOf<ThermalCause>()

        if (logs.count { it.isCharging && it.batteryTempCelsius >= ELEVATED_TEMP_THRESHOLD_C } > 0) {
            causes.add(
                ThermalCause(
                    title = "الشحن أثناء الاستخدام المكثف",
                    explanation = "لوحظ ارتفاع حرارة في فترات كان فيها الهاتف موصل بالشاحن ومستخدم في نفس الوقت.",
                    solution = "حاول تجنب استخدام الهاتف بشكل مكثف (ألعاب/فيديو) أثناء الشحن، خصوصًا بالشاحن السريع."
                )
            )
        }

        if (suspects.isNotEmpty()) {
            causes.add(
                ThermalCause(
                    title = "تطبيقات نشطة وقت ارتفاع الحرارة",
                    explanation = "التطبيقات دي كانت في المقدمة بشكل متكرر وقت تسجيل درجات حرارة مرتفعة.",
                    solution = "راجع إعدادات هذه التطبيقات (جودة الفيديو، معدل الإطارات في الألعاب) أو حدّث لآخر إصدار منها."
                )
            )
        }

        if (logs.count { !it.isScreenOn && it.batteryTempCelsius >= ELEVATED_TEMP_THRESHOLD_C } > logs.size / 4) {
            causes.add(
                ThermalCause(
                    title = "استهلاك في الخلفية والشاشة مطفأة",
                    explanation = "جزء كبير من عينات الحرارة المرتفعة كانت والشاشة مطفأة، ما يشير لنشاط خلفي (مزامنة، تحديثات، إشعارات).",
                    solution = "افتح صفحة تطبيقات الخلفية وأغلق التطبيقات اللي مش محتاجها يفضل شغال، أو قيّد صلاحية البيانات في الخلفية من إعدادات النظام."
                )
            )
        }

        if (max >= 42f) {
            causes.add(
                ThermalCause(
                    title = "حرارة مرتفعة بشكل ملحوظ",
                    explanation = "تم تسجيل درجة حرارة بطارية وصلت لـ %.1f°C، وهو معدل مرتفع يستدعي الانتباه.".format(max),
                    solution = "لو الظاهرة تتكرر يوميًا، افحص حالة البطارية من إعدادات الهاتف، وتجنب استخدام الهاتف في الشمس المباشرة أو غطاء سميك أثناء الشحن."
                )
            )
        }

        if (causes.isEmpty()) {
            causes.add(
                ThermalCause(
                    title = "لا يوجد سبب واضح لارتفاع غير طبيعي",
                    explanation = "درجات الحرارة المسجلة اليوم في المعدل الطبيعي.",
                    solution = "استمر في المراقبة، والتطبيق هينبهك لو حصل أي نمط غير طبيعي."
                )
            )
        }

        val elevatedMinutes = (elevatedLogs.size * 2) // كل عينة تقريبًا كل دقيقتين حسب دورة المراقبة

        return DailyThermalReport(date, avg, max, elevatedMinutes, suspects, causes)
    }
}
