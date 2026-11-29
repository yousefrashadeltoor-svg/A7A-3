package com.dayflow.platform.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import java.time.Instant

/**
 * The only place in the app that talks to [AlarmManager].
 *
 * Rules enforced here so no caller can get them wrong:
 *
 * - **`setAlarmClock` is the API.** It is the only scheduling call that shows the clock icon, is
 *   allowed to fire in Doze, and is exempt from the standard exact-alarm restrictions. The
 *   alternative, `setExactAndAllowWhileIdle`, is throttled and cannot present a full-screen alarm.
 * - **Every PendingIntent is built with an explicit request code and `FLAG_IMMUTABLE`.** Two alarms
 *   can never collide, and the intent cannot be hijacked.
 * - **`canScheduleExactAlarms()` is checked before scheduling.** When it is false, the caller gets a
 *   typed failure and the UI can open the exact-alarm settings screen, instead of an alarm that
 *   silently never fires.
 */
public class ExactAlarmScheduler(private val context: Context) {

    public sealed interface ScheduleResult {
        public data class Scheduled(val triggerAt: Instant) : ScheduleResult
        public data object ExactAlarmPermissionMissing : ScheduleResult
        public data object AlarmClockCapabilityMissing : ScheduleResult
    }

    private val alarmManager: AlarmManager? =
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    public fun canScheduleExactAlarms(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager?.canScheduleExactAlarms() == true
        } else {
            true
        }

    public fun exactAlarmSettingsIntent(): Intent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
        } else {
            null
        }

    /**
     * Schedules the visible alarm clock. [showIntent] is what the system launches when the user taps
     * the clock icon in the status bar; [operation] is what fires at the trigger instant.
     */
    public fun scheduleClock(
        triggerAt: Instant,
        requestCode: Int,
        label: String,
        showIntent: Intent,
        operation: Intent,
    ): ScheduleResult {
        val manager = alarmManager ?: return ScheduleResult.AlarmClockCapabilityMissing
        if (!canScheduleExactAlarms()) return ScheduleResult.ExactAlarmPermissionMissing

        val operationPending = PendingIntent.getBroadcast(
            context,
            requestCode,
            operation,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val showPending = PendingIntent.getActivity(
            context,
            requestCode xor ShowIntentOffset,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        manager.setAlarmClock(
            AlarmManager.AlarmClockInfo(triggerAt.toEpochMilli(), showPending),
            operationPending,
        )
        return ScheduleResult.Scheduled(triggerAt)
    }

    /** Non-alarm reminders (occasion heads-up, routine nudge) use exact-but-idle scheduling. */
    public fun scheduleReminder(triggerAt: Instant, requestCode: Int, operation: Intent): ScheduleResult {
        val manager = alarmManager ?: return ScheduleResult.AlarmClockCapabilityMissing
        if (!canScheduleExactAlarms()) return ScheduleResult.ExactAlarmPermissionMissing
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            operation,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt.toEpochMilli(), pending)
        return ScheduleResult.Scheduled(triggerAt)
    }

    public fun cancel(requestCode: Int, operation: Intent) {
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            operation,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarmManager?.cancel(pending)
        pending.cancel()
    }

    /** The next alarm the system knows about, which the widget and the tile both display. */
    public fun nextAlarmClock(): AlarmManager.AlarmClockInfo? =
        alarmManager?.nextAlarmClock

    private companion object {
        /** Keeps the show intent's request code in a disjoint range from operations. */
        const val ShowIntentOffset = 0x40000000
    }
}
