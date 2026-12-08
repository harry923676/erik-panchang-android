package com.example.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class PanchangBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            PanchangAlarmScheduler.restoreCachedAlarmsAfterBoot(context)
        }
    }
}
