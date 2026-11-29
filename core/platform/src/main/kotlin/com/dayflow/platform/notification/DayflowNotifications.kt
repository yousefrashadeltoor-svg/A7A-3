package com.dayflow.platform.notification

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.dayflow.domain.calendar.HijriCalendar
import com.dayflow.domain.occasions.OccasionOccurrence
import com.dayflow.i18n.DateText
import com.dayflow.i18n.DayflowLocale

/**
 * Builders for every notification the app posts.
 *
 * Identifiers are derived from content (`alarm:<id>`, `occasion:<id>:<epochDay>`), which makes posting
 * naturally idempotent: the same occasion refreshed twice replaces its own notification instead of
 * stacking. Actions are declared here with explicit request codes and are handled by
 * `NotificationActionReceiver`, which performs a transactional change and re-renders.
 */
public class DayflowNotifications(private val context: Context) {

    public data class AlarmNotification(
        public val alarmId: String,
        public val label: String,
        public val timeLabel: String,
        public val snoozeMinutes: Int,
        public val canSnooze: Boolean,
    )

    public fun notifyAlarmRinging(alarm: AlarmNotification, fullScreenIntent: PendingIntent?, snoozeIntent: PendingIntent?, dismissIntent: PendingIntent?) {
        val builder = NotificationCompat.Builder(context, NotificationChannels.ALARMS)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(alarm.label.ifBlank { "Alarm" })
            .setContentText(alarm.timeLabel)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setTimeoutAfter(TimeoutMillis)
            .setFullScreenIntent(fullScreenIntent, true)
            .setSound(null)
            .setVibrate(null)
        if (alarm.canSnooze && snoozeIntent != null) {
            builder.addAction(0, "Snooze ${alarm.snoozeMinutes} min", snoozeIntent)
        }
        if (dismissIntent != null) builder.addAction(0, "Dismiss", dismissIntent)
        NotificationManagerCompat.from(context).notify(alarmId(alarm.alarmId), TagAlarm, builder.build())
    }

    public fun notifyOccasion(
        occurrence: OccasionOccurrence,
        title: String,
        body: String,
        openIntent: PendingIntent,
        locale: DayflowLocale,
    ) {
        val hijri = HijriCalendar.fromGregorian(occurrence.start)
        val builder = NotificationCompat.Builder(context, NotificationChannels.OCCASIONS)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                "$body\n${DateText.hijriDate(locale, hijri.year, hijri.month, hijri.day)}",
            ))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
        NotificationManagerCompat.from(context)
            .notify(("occasion:${occurrence.occasionId}:${occurrence.start.toEpochDay()}").hashCode(), builder.build())
    }

    public fun notifyTaskReminder(taskId: String, title: String, whenLabel: String, openIntent: PendingIntent) {
        val builder = NotificationCompat.Builder(context, NotificationChannels.TASKS)
            .setSmallIcon(android.R.drawable.ic_menu_agenda)
            .setContentTitle(title)
            .setContentText(whenLabel)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
        NotificationManagerCompat.from(context).notify(taskId.hashCode(), builder.build())
    }

    /** The ongoing notification that keeps the ring foreground service alive. */
    public fun serviceNotification(label: String, timeLabel: String, contentIntent: PendingIntent?): android.app.Notification =
        NotificationCompat.Builder(context, NotificationChannels.ALARM_SERVICE)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(label)
            .setContentText(timeLabel)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(contentIntent)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()

    public fun notifyHealth(message: String) {
        val builder = NotificationCompat.Builder(context, NotificationChannels.SYSTEM_HEALTH)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentTitle("Alarm reliability")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
        NotificationManagerCompat.from(context).notify(TagHealth, builder.build())
    }

    public fun cancelAlarm(alarmId: String) =
        NotificationManagerCompat.from(context).cancel(TagAlarm, alarmId(alarmId))

    private fun alarmId(alarmId: String): Int = alarmId.hashCode()

    public companion object {
        public const val TagAlarm: String = "alarm"
        public const val TagHealth: String = "health"
        public const val TimeoutMillis: Long = 15 * 60 * 1000L
    }
}
