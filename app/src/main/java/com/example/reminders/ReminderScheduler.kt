package com.example.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.CountdownEntity
import com.example.data.DateUtils
import java.util.Calendar

object ReminderScheduler {
    const val CHANNEL_ID = "daysto_milestones"
    private val MILESTONE_OFFSETS_DAYS = listOf(30, 7, 1, 0)

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Countdown Milestones",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Alerts at 30 days, 7 days, 1 day, and event day"
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun areNotificationsEnabled(context: Context): Boolean =
        hasNotificationPermission(context) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun canScheduleExactAlarms(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

    fun openNotificationSettings(context: Context) {
        try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            // Best effort
        }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        try {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            openNotificationSettings(context)
        }
    }

    fun scheduleForCountdown(context: Context, entity: CountdownEntity) {
        ensureChannel(context)
        cancelForCountdown(context, entity.id)
        if (!entity.remindersEnabled || entity.isCountUp || entity.isArchived) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val resolvedDay = DateUtils.resolveTargetEpochDay(entity)
        val now = System.currentTimeMillis()

        MILESTONE_OFFSETS_DAYS.forEach { daysBefore ->
            val alertDay = resolvedDay - daysBefore
            val (y, m, d) = DateUtils.ymdFromEpochDay(alertDay)
            val triggerCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, y)
                set(Calendar.MONTH, m)
                set(Calendar.DAY_OF_MONTH, d)
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (triggerCal.timeInMillis > now + 5_000L) {
                val requestCode = requestCodeFor(entity.id, daysBefore)
                val body = when (daysBefore) {
                    0 -> "${entity.emoji} Today is ${entity.title}!"
                    1 -> "${entity.emoji} Tomorrow is ${entity.title} — final prep time!"
                    else -> "${entity.emoji} $daysBefore days left until ${entity.title}"
                }
                val intent = Intent(context, MilestoneReminderReceiver::class.java).apply {
                    putExtra(MilestoneReminderReceiver.EXTRA_TITLE, entity.title)
                    putExtra(MilestoneReminderReceiver.EXTRA_BODY, body)
                    putExtra(MilestoneReminderReceiver.EXTRA_NOTIF_ID, requestCode)
                }
                val pending = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerCal.timeInMillis, pending)
            }
        }
    }

    fun cancelForCountdown(context: Context, countdownId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        MILESTONE_OFFSETS_DAYS.forEach { daysBefore ->
            val requestCode = requestCodeFor(countdownId, daysBefore)
            val intent = Intent(context, MilestoneReminderReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) {
                alarmManager.cancel(pending)
                pending.cancel()
            }
        }
    }

    fun sendTestNotification(context: Context, entity: CountdownEntity): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false
        val days = DateUtils.daysDifference(entity)
        val body = if (entity.isCountUp) {
            "${entity.emoji} ${kotlin.math.abs(days)} days since ${entity.title}"
        } else {
            when (days) {
                0 -> "${entity.emoji} Today is ${entity.title}!"
                1 -> "${entity.emoji} 1 day left to ${entity.title}"
                else -> "${entity.emoji} $days days left to ${entity.title} (milestone alerts active)"
            }
        }
        return postNotification(context, entity.title, body, requestCodeFor(entity.id, 999))
    }

    fun postNotification(context: Context, title: String, body: String, notificationId: Int): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun requestCodeFor(countdownId: Long, daysBefore: Int): Int =
        ((countdownId * 100L + daysBefore).toInt() and 0x7FFFFFFF)
}
