package com.abdallahmaher.batteryguard.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.abdallahmaher.batteryguard.service.MonitorService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            MonitorService.start(context)
        }
    }
}
