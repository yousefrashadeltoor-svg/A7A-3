package com.dayflow.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.dayflow.data.repo.AlarmRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Receives the alarm broadcast and hands off to the ring service.
 *
 * The receiver does the minimum allowed work: it reads the alarm and starts a foreground service.
 * Playing audio in a receiver is unreliable on modern Android — the process may be killed as soon as
 * `onReceive` returns — so the sound, vibration and notification all live in the service.
 */
@AndroidEntryPoint
public class AlarmReceiver : BroadcastReceiver() {

    @Inject public lateinit var repository: AlarmRepository
    @Inject public lateinit var coordinator: AlarmCoordinator

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AlarmIntents.ActionFire) return
        val alarmId = intent.getStringExtra(AlarmIntents.ExtraAlarmId) ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val alarm = repository.byId(alarmId)
                if (alarm != null && alarm.enabled) {
                    // Ring first: a scheduling failure below must not swallow the alarm itself.
                    ContextCompat.startForegroundService(
                        context,
                        AlarmRingService.startIntent(context, alarm.id, snoozedUntilEpochMillis = null),
                    )
                    coordinator.onAlarmFired(alarm)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
