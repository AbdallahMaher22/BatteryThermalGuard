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
import com.abdallahmaher.batteryguard.data.db.BatterySessionEntity
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun BatterySessionsScreen() {
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val sessions by db.batterySessionDao().observeAll().collectAsState(initial = emptyList())

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("جلسات البطارية", style = MaterialTheme.typography.headlineSmall)
        Text(
            "من وقت فصل الشاحن حتى توصيله من جديد",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        if (sessions.isEmpty()) {
            Text("لسه مفيش بيانات كافية — التطبيق هيبدأ يسجل الجلسات تلقائيًا من أول فصل/توصيل للشاحن.")
            return@Column
        }

        LazyColumn {
            items(sessions) { session ->
                SessionCard(session)
            }
        }
    }
}

@Composable
private fun SessionCard(session: BatterySessionEntity) {
    val fmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }
    val isOpen = session.endTime == null
    val durationText = if (isOpen) {
        "شغالة حاليًا (بدأت ${fmt.format(Date(session.startTime))})"
    } else {
        val durationMs = session.endTime!! - session.startTime
        val hours = durationMs / 3_600_000
        val minutes = (durationMs % 3_600_000) / 60_000
        "${hours} س ${minutes} د — من ${fmt.format(Date(session.startTime))} لـ ${fmt.format(Date(session.endTime))}"
    }
    val batteryText = if (isOpen) {
        "بدأت عند ${session.startBatteryPct}%"
    } else {
        "من ${session.startBatteryPct}% إلى ${session.endBatteryPct}%"
    }

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(durationText, style = MaterialTheme.typography.titleSmall)
            Text(batteryText, style = MaterialTheme.typography.bodySmall)
        }
    }
}
