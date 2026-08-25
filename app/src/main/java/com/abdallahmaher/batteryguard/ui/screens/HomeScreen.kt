package com.abdallahmaher.batteryguard.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class HomeCard(
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    onOpenBackgroundApps: () -> Unit,
    onOpenBatteryUsage: () -> Unit,
    onOpenSessions: () -> Unit,
    onOpenTemperature: () -> Unit
) {
    val cards = listOf(
        HomeCard("تطبيقات الخلفية", "شوف وأغلق التطبيقات الشغالة", Icons.Filled.Apps, onOpenBackgroundApps),
        HomeCard("استهلاك البطارية", "ترتيب حسب المدة أو الفترة", Icons.Filled.BatteryChargingFull, onOpenBatteryUsage),
        HomeCard("جلسات البطارية", "من فصل الشاحن لحد توصيله", Icons.Filled.PowerOff, onOpenSessions),
        HomeCard("درجة الحرارة", "تقرير يومي بالأسباب والحلول", Icons.Filled.Thermostat, onOpenTemperature),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            "Battery & Thermal Guard",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            "مراقبة خفيفة للبطارية ودرجة الحرارة وتطبيقات الخلفية",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        cards.forEach { card ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                onClick = card.onClick
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(card.icon, contentDescription = null, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(card.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(card.subtitle, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
