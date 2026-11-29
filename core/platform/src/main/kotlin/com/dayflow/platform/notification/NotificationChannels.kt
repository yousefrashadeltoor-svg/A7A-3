package com.dayflow.platform.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.os.Build

/**
 * The channel set, bounded and stable.
 *
 * Channel ids are part of the user's contract: renaming one silently resets their per-channel
 * settings. The list below is therefore fixed, and new behaviour is expressed by choosing an
 * existing channel rather than by creating a channel per feature.
 */
public object NotificationChannels {

    public const val ALARMS: String = "alarms_v1"
    public const val ALARM_SERVICE: String = "alarm_service_v1"
    public const val TIMERS: String = "timers_v1"
    public const val OCCASIONS: String = "occasions_v1"
    public const val TASKS: String = "tasks_v1"
    public const val ROUTINES: String = "routines_v1"
    public const val DAILY_SUMMARY: String = "daily_summary_v1"
    public const val REVIEW: String = "review_v1"
    public const val SYSTEM_HEALTH: String = "system_health_v1"

    public val all: List<String> = listOf(
        ALARMS, ALARM_SERVICE, TIMERS, OCCASIONS, TASKS, ROUTINES, DAILY_SUMMARY, REVIEW, SYSTEM_HEALTH,
    )

    /**
     * Creates or updates every channel.
     *
     * Only [ALARMS] bypasses Do Not Disturb, and only because an alarm clock is the one notification
     * the platform lets a user configure as DND-exempt themselves. Everything else respects silence.
     */
    public fun ensure(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val silent = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        manager.createNotificationChannel(
            NotificationChannel(ALARMS, "Alarms", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Ringing alarms and their full-screen alerts"
                setSound(null, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
                enableVibration(true)
                setBypassDnd(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setShowBadge(false)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(ALARM_SERVICE, "Alarm service", NotificationManager.IMPORTANCE_LOW).apply {
                description = "The ongoing indicator while an alarm is ringing"
                setSound(null, silent)
                enableVibration(false)
                setShowBadge(false)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(TIMERS, "Timers", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Timer and stopwatch completion"
                enableVibration(true)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(OCCASIONS, "Occasions", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Seasonal occasions, a day before and on the day"
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(TASKS, "Tasks and reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Task reminders and deadline alerts"
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(ROUTINES, "Routines", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Routine step nudges"
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(DAILY_SUMMARY, "Daily summary", NotificationManager.IMPORTANCE_LOW).apply {
                description = "One evening summary of the day"
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(REVIEW, "Weekly review", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "The end-of-week local review"
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(SYSTEM_HEALTH, "Alarm reliability", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Tells you when battery settings may delay alarms"
            },
        )
    }

    /** Called by the diagnostics screen to prove the set never grows past the documented bound. */
    public fun currentChannels(context: Context): List<NotificationChannel> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager::class.java)?.notificationChannels.orEmpty()
        } else {
            emptyList()
        }
}
