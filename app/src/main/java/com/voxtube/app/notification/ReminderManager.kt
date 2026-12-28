package com.voxtube.app.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.time.ZonedDateTime

object ReminderManager {
    private const val TAG = "ReminderManager"
    private const val ALARM_ID_BEDTIME = 101

    fun scheduleBedtimeReminder(
        context: Context,
        hour: Int,
        minute: Int,
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent =
            Intent(context, ReminderReceiver::class.java).apply {
                putExtra("type", "bedtime")
            }

        val pendingIntent =
            PendingIntent.getBroadcast(
                context,
                ALARM_ID_BEDTIME,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        // Next occurrence of hour:minute in local time
        val now = ZonedDateTime.now()
        var target =
            now
                .withHour(hour)
                .withMinute(minute)
                .withSecond(0)
                .withNano(0)
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }

        scheduleAlarmSafe(context, alarmManager, target.toInstant().toEpochMilli(), pendingIntent)
    }

    fun cancelBedtimeReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent =
            Intent(context, ReminderReceiver::class.java).apply {
                putExtra("type", "bedtime") // Extras identify the pending intent filter equality in some cases, good practice to match
            }
        val pendingIntent =
            PendingIntent.getBroadcast(
                context,
                ALARM_ID_BEDTIME,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        alarmManager.cancel(pendingIntent)
    }

    private fun canScheduleExactAlarms(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

    private fun scheduleAlarmSafe(
        context: Context,
        alarmManager: AlarmManager,
        triggerTime: Long,
        pendingIntent: PendingIntent,
    ) {
        try {
            if (canScheduleExactAlarms(context)) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent,
                )
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm permission revoked while scheduling bedtime reminder", e)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to schedule bedtime reminder", e)
        }
    }
}
