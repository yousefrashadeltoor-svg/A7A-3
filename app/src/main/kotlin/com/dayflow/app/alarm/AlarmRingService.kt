package com.dayflow.app.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.IBinder
import android.util.Log
import com.dayflow.app.MainActivity
import com.dayflow.data.db.AlarmEntity
import com.dayflow.data.db.DayflowDatabase
import com.dayflow.platform.alarm.RingPlayer
import com.dayflow.platform.notification.DayflowNotifications
import com.dayflow.platform.sound.SoundResolver
import com.dayflow.platform.sound.SoundResolver.Resolved
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Foreground service that actually rings.
 *
 * Design points worth stating:
 *
 * - **Foreground from the first instant.** The notification is posted in `onStartCommand` before the
 *   sound starts, which satisfies the 5-second rule and keeps the process alive while it rings.
 * - **Silence never hides the alarm.** If the alarm stream is muted, the notification says so, and the
 *   ring screen offers the fix; the alarm is not silently downgraded to a toast.
 * - **The ring is bounded.** `RingPlayer` loops the sound; a self-cancel timer dismisses the ring
 *   after the configured minutes so a phone in a bag does not ring for an hour.
 */
@AndroidEntryPoint
public class AlarmRingService : Service() {

    @Inject public lateinit var database: DayflowDatabase
    @Inject public lateinit var player: RingPlayer
    @Inject public lateinit var notifications: DayflowNotifications
    @Inject public lateinit var sounds: SoundResolver

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var timeoutJob: Job? = null
    private var currentAlarmId: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ActionStop) {
            stopRinging()
            stopSelf()
            return START_NOT_STICKY
        }
        val alarmId = intent?.getStringExtra(AlarmIntents.ExtraAlarmId)
        if (alarmId == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        currentAlarmId = alarmId
        startForeground(
            NotificationId,
            notifications.serviceNotification(
                label = "Alarm",
                timeLabel = "Ringing",
                contentIntent = com.dayflow.app.alarm.AlarmIntents.openApp(this),
            ),
        )
        scope.launch { ring(alarmId, intent.getLongExtra(AlarmIntents.ExtraSnoozeUntil, 0L)) }
        return START_NOT_STICKY
    }

    private suspend fun ring(alarmId: String, snoozedUntil: Long?) {
        val alarm = database.alarmDao().byId(alarmId) ?: run { stopSelf(); return }
        val source = sounds.resolve("ALARM", alarmId)
        val uri: Uri? = when (source) {
            is Resolved.Playable -> source.uri
            is Resolved.Missing -> {
                Log.w(Tag, "Assigned sound is unavailable, falling back to the system alarm tone")
                null
            }
            Resolved.None -> null
        }
        player.start(
            RingPlayer.Request(
                soundUri = uri,
                volumeStartPercent = 60,
                gradualSeconds = alarm.gradualVolumeSeconds,
                vibrate = alarm.vibrate,
                loop = true,
            ),
        )
        if (player.isAlarmStreamSilent()) {
            notifications.notifyHealth("The alarm stream is muted on this device. Turn the alarm volume up.")
        }
        notifications.notifyAlarmRinging(
            alarm = DayflowNotifications.AlarmNotification(
                alarmId = alarm.id,
                label = alarm.label,
                timeLabel = "%02d:%02d".format(alarm.hour, alarm.minute),
                snoozeMinutes = alarm.snoozeMinutes,
                canSnooze = alarm.maxSnoozes > 0,
            ),
            fullScreenIntent = AlarmIntents.ringFullScreen(this, alarm.id),
            snoozeIntent = null,
            dismissIntent = null,
        )
        scheduleTimeout(alarm)
    }

    private fun scheduleTimeout(alarm: AlarmEntity) {
        timeoutJob?.cancel()
        timeoutJob = scope.launch {
            delay(MaxRingMillis)
            stopRinging()
            stopSelf()
        }
    }

    private fun stopRinging() {
        timeoutJob?.cancel()
        player.stop()
        currentAlarmId?.let { notifications.cancelAlarm(it) }
        currentAlarmId = null
    }

    override fun onDestroy() {
        stopRinging()
        scope.cancel()
        super.onDestroy()
    }

    public companion object {
        private const val Tag = "AlarmRingService"
        public const val NotificationId: Int = 0x51A1
        public const val ActionStop: String = "com.dayflow.app.action.STOP_RINGING"
        private const val MaxRingMillis: Long = 15 * 60 * 1000L

        public fun startIntent(context: Context, alarmId: String, snoozedUntilEpochMillis: Long?): Intent =
            Intent(context, AlarmRingService::class.java)
                .setAction(AlarmIntents.ActionFire)
                .putExtra(AlarmIntents.ExtraAlarmId, alarmId)
                .putExtra(AlarmIntents.ExtraSnoozeUntil, snoozedUntilEpochMillis ?: 0L)

        public fun stopIntent(context: Context, alarmId: String): Intent =
            Intent(context, AlarmRingService::class.java)
                .setAction(ActionStop)
                .putExtra(AlarmIntents.ExtraAlarmId, alarmId)
    }
}
