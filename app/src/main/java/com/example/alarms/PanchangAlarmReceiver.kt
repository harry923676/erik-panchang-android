package com.example.alarms

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class PanchangAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PanchangAlarmScheduler.ensureNotificationChannel(context)

        val alarmId = intent.getStringExtra(PanchangAlarmScheduler.EXTRA_ALARM_ID) ?: "panchang_alarm"
        val category = intent.getStringExtra(PanchangAlarmScheduler.EXTRA_CATEGORY) ?: "NAKSHATRA"
        val targetName = intent.getStringExtra(PanchangAlarmScheduler.EXTRA_TARGET_NAME) ?: "Upcoming Transition"
        val leadMinutes = intent.getIntExtra(PanchangAlarmScheduler.EXTRA_LEAD_MINUTES, 0)
        val cityName = intent.getStringExtra(PanchangAlarmScheduler.EXTRA_CITY_NAME) ?: ""
        val note = intent.getStringExtra(PanchangAlarmScheduler.EXTRA_NOTE) ?: ""

        val categoryLabel = when (category) {
            "RASHI" -> "Rashi"
            "KARANA" -> "Karana"
            else -> "Nakshatra"
        }

        val timingPrefix = if (leadMinutes > 0) {
            "$targetName $categoryLabel begins in $leadMinutes min"
        } else {
            "$targetName $categoryLabel begins now"
        }
        val body = buildString {
            append(timingPrefix)
            if (cityName.isNotBlank()) append(" ($cityName)")
            if (note.isNotBlank()) append(" • $note")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            alarmId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, PanchangAlarmScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("ERIK-Panchang • $categoryLabel Alert")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(alarmId.hashCode(), notification)
    }
}
