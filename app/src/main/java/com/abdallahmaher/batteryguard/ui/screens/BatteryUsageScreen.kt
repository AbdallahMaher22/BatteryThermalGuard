package com.abdallahmaher.batteryguard.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.abdallahmaher.batteryguard.data.repository.AppUsageInfo
import com.abdallahmaher.batteryguard.data.repository.UsageSort
import com.abdallahmaher.batteryguard.data.repository.UsageStatsHelper
import java.util.concurrent.TimeUnit

enum class PeriodOption(val label: String, val millis: Long) {
    TODAY("اليوم", TimeUnit.DAYS.toMillis(1)),
    WEEK("آخر أسبوع", TimeUnit.DAYS.toMillis(7)),
    MONTH("آخر شهر", TimeUnit.DAYS.toMillis(30))
}

@Composable
fun BatteryUsageScreen() {
    val context = LocalContext.current
    val usageHelper = remember { UsageStatsHelper(context) }

    var period by remember { mutableStateOf(PeriodOption.TODAY) }
    var sort by remember { mutableStateOf(UsageSort.DURATION) }
    var apps by remember { mutableStateOf(listOf<AppUsageInfo>()) }
    val hasAccess = remember { usageHelper.hasUsageAccess() }

    fun refresh() {
        val to = System.currentTimeMillis()
        val from = to - period.millis
        apps = usageHelper.getUsageBetween(from, to, sort)
    }

    LaunchedEffect(period, sort) { if (hasAccess) refresh() }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("استهلاك البطارية حسب التطبيق", style = MaterialTheme.typography.headlineSmall)
        Text(
            "المقياس: وقت الاستخدام الفعلي (أندرويد لا يسمح بقراءة استهلاك mAh دقيق لكل تطبيق لتطبيقات الطرف الثالث)",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        if (!hasAccess) {
            Button(onClick = { usageHelper.openUsageAccessSettings() }) {
                Text("منح صلاحية الوصول لبيانات الاستخدام")
            }
            return@Column
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PeriodOption.values().forEach { option ->
                FilterChip(
                    selected = period == option,
                    onClick = { period = option },
                    label = { Text(option.label) }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = sort == UsageSort.DURATION,
                onClick = { sort = UsageSort.DURATION },
                label = { Text("ترتيب حسب المدة") }
            )
            FilterChip(
                selected = sort == UsageSort.LAST_USED,
                onClick = { sort = UsageSort.LAST_USED },
                label = { Text("ترتيب حسب آخر استخدام") }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn {
            items(apps) { app ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(app.appName, style = MaterialTheme.typography.titleSmall)
                            Text("${app.launchCount} مرة استخدام", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(formatDuration(app.totalTimeInForegroundMs), style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalMinutes = ms / 60000
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours} س ${minutes} د" else "${minutes} د"
}
