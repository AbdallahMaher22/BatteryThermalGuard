package com.abdallahmaher.batteryguard.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.abdallahmaher.batteryguard.data.db.AppDatabase
import com.abdallahmaher.batteryguard.util.DailyThermalReport
import com.abdallahmaher.batteryguard.util.TempAnalyzer
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun TemperatureScreen() {
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val scope = rememberCoroutineScope()

    var report by remember { mutableStateOf<DailyThermalReport?>(null) }
    val pm = context.packageManager

    LaunchedEffect(Unit) {
        scope.launch {
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0)
            val startOfDay = cal.timeInMillis
            val now = System.currentTimeMillis()
            val logs = db.tempLogDao().getBetween(startOfDay, now)
            val dateLabel = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
            report = TempAnalyzer.buildDailyReport(dateLabel, logs)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("درجة حرارة الهاتف — تقرير اليوم", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(12.dp))

        val r = report
        if (r == null) {
            Text("جاري تحميل بيانات اليوم...")
            return@Column
        }
        if (r.avgTemp == 0f && r.maxTemp == 0f) {
            Text("لسه مفيش عينات كافية اليوم. المراقبة بتاخد عينة كل دقيقتين تلقائيًا في الخلفية.")
            return@Column
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("المتوسط", "%.1f°C".format(r.avgTemp), modifier = Modifier.weight(1f))
            StatCard("الأعلى", "%.1f°C".format(r.maxTemp), modifier = Modifier.weight(1f))
            StatCard("دقائق مرتفعة", "${r.minutesAtElevatedStatus} د", modifier = Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("الأسباب المحتملة والحلول", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn {
            items(r.causes) { cause ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(cause.title, style = MaterialTheme.typography.titleSmall)
                        Text(cause.explanation, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                        Text("💡 ${cause.solution}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }

            if (r.topSuspectApps.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("التطبيقات الأكثر ظهورًا وقت الحرارة المرتفعة", style = MaterialTheme.typography.titleMedium)
                }
                items(r.topSuspectApps) { suspect ->
                    val appName = try {
                        pm.getApplicationLabel(pm.getApplicationInfo(suspect.packageName, 0)).toString()
                    } catch (e: Exception) { suspect.packageName }
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(appName, style = MaterialTheme.typography.bodyMedium)
                            Text("%.1f°C avg".format(suspect.avgTempDuringUsage), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}
