package com.dayflow.app.alarm

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.dayflow.app.MainActivity
import com.dayflow.data.db.AlarmEntity

/**
 * Intent construction for alarms, in one place.
 *
 * The fire intent carries only the alarm id: the service reads the alarm from the database, so a
 * stale intent can never ring with the wrong label, sound or snooze setting.
 */
public object AlarmIntents {

    public const val ActionFire: String = "com.dayflow.app.action.ALARM_FIRE"
    public const val ActionSnooze: String = "com.dayflow.app.action.ALARM_SNOOZE"
    public const val ActionDismiss: String = "com.dayflow.app.action.ALARM_DISMISS"
    public const val ExtraAlarmId: String = "alarm_id"
    public const val ExtraSnoozeUntil: String = "snooze_until"

    public fun fire(context: Context, alarm: AlarmEntity): Intent =
        Intent(context, AlarmReceiver::class.java)
            .setAction(ActionFire)
            .putExtra(ExtraAlarmId, alarm.id)

    public fun show(context: Context, alarm: AlarmEntity): Intent =
        Intent(context, RingActivity::class.java)
            .putExtra(ExtraAlarmId, alarm.id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    public fun ringFullScreen(context: Context, alarmId: String): PendingIntent =
        PendingIntent.getActivity(
            context,
            FullScreenBase + alarmId.hashCode() % 1000,
            Intent(context, RingActivity::class.java)
                .putExtra(ExtraAlarmId, alarmId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    public fun openApp(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            OpenAppCode,
            context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?: Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private const val FullScreenBase = 0x50000000
    private const val OpenAppCode = 0x5F000001
}
