package com.example.alarms

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.R
import com.example.data.firebase.PanchangAlarmDoc
import org.json.JSONArray
import org.json.JSONObject

object PanchangAlarmScheduler {

    const val CHANNEL_ID = "erik_panchang_alarms"
    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_CATEGORY = "extra_category"
    const val EXTRA_TARGET_NAME = "extra_target_name"
    const val EXTRA_LEAD_MINUTES = "extra_lead_minutes"
    const val EXTRA_CITY_NAME = "extra_city_name"
    const val EXTRA_NOTE = "extra_note"

    private const val PREFS_NAME = "erik_panchang_alarm_cache"
    private const val KEY_ALARMS_JSON = "cached_alarms_v1"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.alarm_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.alarm_channel_desc)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun syncAllAlarms(context: Context, alarms: List<PanchangAlarmDoc>) {
        ensureNotificationChannel(context)
        val now = System.currentTimeMillis()
        val cachedIds = loadCachedAlarms(context).map { it.id }.toSet()
        val activeIds = alarms.filter { it.enabled && it.triggerEpochMillis > now }.map { it.id }.toSet()

        // Cancel removed or disabled alarms
        (cachedIds - activeIds).forEach { obsoleteId ->
            cancelSystemAlarm(context, obsoleteId)
        }

        // Schedule active future alarms
        val futureEnabled = alarms.filter { it.enabled && it.triggerEpochMillis > now && it.id.isNotBlank() }
        futureEnabled.forEach { alarm ->
            scheduleSystemAlarm(
                context = context,
                alarmId = alarm.id,
                category = alarm.category,
                targetName = alarm.targetName,
                leadMinutes = alarm.leadMinutes,
                triggerEpochMillis = alarm.triggerEpochMillis,
                cityName = alarm.cityName,
                note = alarm.note
            )
        }

        saveCachedAlarms(context, futureEnabled)
    }

    fun scheduleSystemAlarm(
        context: Context,
        alarmId: String,
        category: String,
        targetName: String,
        leadMinutes: Int,
        triggerEpochMillis: Long,
        cityName: String,
        note: String
    ) {
        ensureNotificationChannel(context)
        if (triggerEpochMillis <= System.currentTimeMillis()) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, PanchangAlarmReceiver::class.java).apply {
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_CATEGORY, category)
            putExtra(EXTRA_TARGET_NAME, targetName)
            putExtra(EXTRA_LEAD_MINUTES, leadMinutes)
            putExtra(EXTRA_CITY_NAME, cityName)
            putExtra(EXTRA_NOTE, note)
        }
        val requestCode = alarmId.hashCode()
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerEpochMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerEpochMillis,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            Log.w("PanchangAlarm", "Exact alarm unavailable, falling back to inexact: ${e.message}")
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerEpochMillis,
                pendingIntent
            )
        }
    }

    fun cancelSystemAlarm(context: Context, alarmId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, PanchangAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun clearAllLocalAlarms(context: Context) {
        loadCachedAlarms(context).forEach { cancelSystemAlarm(context, it.id) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_ALARMS_JSON)
            .apply()
    }

    fun restoreCachedAlarmsAfterBoot(context: Context) {
        val now = System.currentTimeMillis()
        loadCachedAlarms(context)
            .filter { it.enabled && it.triggerEpochMillis > now }
            .forEach { alarm ->
                scheduleSystemAlarm(
                    context = context,
                    alarmId = alarm.id,
                    category = alarm.category,
                    targetName = alarm.targetName,
                    leadMinutes = alarm.leadMinutes,
                    triggerEpochMillis = alarm.triggerEpochMillis,
                    cityName = alarm.cityName,
                    note = alarm.note
                )
            }
    }

    private fun saveCachedAlarms(context: Context, alarms: List<PanchangAlarmDoc>) {
        val arr = JSONArray()
        alarms.forEach { a ->
            arr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("category", a.category)
                    put("targetName", a.targetName)
                    put("leadMinutes", a.leadMinutes)
                    put("triggerEpochMillis", a.triggerEpochMillis)
                    put("cityName", a.cityName)
                    put("note", a.note)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ALARMS_JSON, arr.toString())
            .apply()
    }

    private fun loadCachedAlarms(context: Context): List<PanchangAlarmDoc> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ALARMS_JSON, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                PanchangAlarmDoc(
                    id = obj.optString("id"),
                    category = obj.optString("category", "NAKSHATRA"),
                    targetName = obj.optString("targetName"),
                    leadMinutes = obj.optInt("leadMinutes", 15),
                    triggerEpochMillis = obj.optLong("triggerEpochMillis", 0L),
                    enabled = true,
                    cityName = obj.optString("cityName", "New Delhi"),
                    note = obj.optString("note", "")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
