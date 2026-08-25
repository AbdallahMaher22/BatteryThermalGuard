package com.abdallahmaher.batteryguard.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.abdallahmaher.batteryguard.data.repository.BackgroundAppInfo
import com.abdallahmaher.batteryguard.data.repository.BackgroundAppsHelper
import com.abdallahmaher.batteryguard.data.repository.UsageStatsHelper
import kotlinx.coroutines.launch

@Composable
fun BackgroundAppsScreen() {
    val context = LocalContext.current
    val usageHelper = remember { UsageStatsHelper(context) }
    val bgHelper = remember { BackgroundAppsHelper(context) }
    val scope = rememberCoroutineScope()

    var hasAccess by remember { mutableStateOf(usageHelper.hasUsageAccess()) }
    var apps by remember { mutableStateOf(listOf<BackgroundAppInfo>()) }
    var lastClosedCount by remember { mutableStateOf<Int?>(null) }
    val selected = remember { mutableStateListOf<String>() }

    fun refresh() {
        hasAccess = usageHelper.hasUsageAccess()
        if (hasAccess) {
            apps = bgHelper.listCandidateBackgroundApps(usageHelper)
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("تطبيقات الخلفية", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(8.dp))

        if (!hasAccess) {
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("محتاجين صلاحية \"الوصول لبيانات الاستخدام\" عشان نعرض تطبيقات الخلفية بدقة.")
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = {
                        usageHelper.openUsageAccessSettings()
                    }) { Text("فتح الإعدادات") }
                }
            }
            return@Column
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${apps.size} تطبيق نشط مؤخرًا", style = MaterialTheme.typography.bodyMedium)
            Row {
                TextButton(onClick = { refresh() }) { Text("تحديث") }
                Button(onClick = {
                    scope.launch {
                        val targets = if (selected.isNotEmpty()) selected.toList() else apps.map { it.packageName }
                        lastClosedCount = bgHelper.closeAll(targets)
                        selected.clear()
                        refresh()
                    }
                }) { Text("إغلاق الكل") }
            }
        }

        lastClosedCount?.let {
            Text("تم إرسال أمر إغلاق لـ $it تطبيق", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn {
            items(apps) { app ->
                val isSelected = selected.contains(app.packageName)
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    onClick = {
                        if (isSelected) selected.remove(app.packageName) else selected.add(app.packageName)
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isSelected, onCheckedChange = {
                                if (it) selected.add(app.packageName) else selected.remove(app.packageName)
                            })
                            Column {
                                Text(app.appName, style = MaterialTheme.typography.titleSmall)
                                Text(app.packageName, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        IconButton(onClick = {
                            bgHelper.closeApp(app.packageName)
                            refresh()
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                        }
                    }
                }
            }
        }
    }
}
