package com.example.breathingapp.heartrate

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Restarts heart-rate monitoring after the watch reboots or the app is updated. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (HeartRateSettings(context).enabled && HeartRateMonitorService.hasPermission(context)) {
            HeartRateMonitorService.start(context)
        }
    }
}
