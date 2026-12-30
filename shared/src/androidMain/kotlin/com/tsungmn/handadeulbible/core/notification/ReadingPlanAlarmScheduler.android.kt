package com.tsungmn.handadeulbible.core.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.tsungmn.handadeulbible.core.database.HandadeulAndroidContext
import java.util.Calendar

private const val CHANNEL_ID = "handadeul_reading_reminder"
private const val EXTRA_PLAN_TITLE = "extra_plan_title"
private const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

class ReadingPlanReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        ensureChannel(manager)

        val title = intent.getStringExtra(EXTRA_PLAN_TITLE)?.takeIf { it.isNotBlank() } ?: "오늘의 성경 통독"
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 2001)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.Notification.Builder(context, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(context)
        }
        val notification = builder
            .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
            .setContentTitle("오늘의 성경 통독")
            .setContentText("$title 분량을 읽을 시간이에요.")
            .setAutoCancel(true)
            .build()

        runCatching {
            manager.notify(notificationId, notification)
        }
    }

    private fun ensureChannel(manager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "성경 통독 알림",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "매일 설정한 시간에 오늘의 성경 통독 분량을 알려드립니다."
            }
            manager.createNotificationChannel(channel)
        }
    }
}

class AndroidReadingPlanAlarmScheduler(
    private val context: Context,
) : ReadingPlanAlarmScheduler {

    override fun scheduleDailyReminder(planId: String, title: String, timeHHmm: String): Boolean {
        val parsed = parseHourMinute(timeHHmm) ?: return false
        val (hour, minute) = parsed
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        val requestCode = requestCodeFor(planId)

        val intent = Intent(context, ReadingPlanReminderReceiver::class.java).apply {
            putExtra(EXTRA_PLAN_TITLE, title)
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            trigger.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent,
        )
        return true
    }

    override fun cancelReminder(planId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReadingPlanReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeFor(planId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun requestCodeFor(planId: String): Int =
        2000 + (planId.hashCode() and 0x0FFF)

    private fun parseHourMinute(raw: String): Pair<Int, Int>? {
        val parts = raw.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour to minute
    }
}

actual fun createPlatformReadingPlanAlarmScheduler(): ReadingPlanAlarmScheduler {
    val context = HandadeulAndroidContext.getOrNull()
    return if (context != null) {
        AndroidReadingPlanAlarmScheduler(context)
    } else {
        NoOpReadingPlanAlarmScheduler()
    }
}
