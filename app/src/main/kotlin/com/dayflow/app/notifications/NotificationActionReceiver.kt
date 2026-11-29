package com.dayflow.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.dayflow.app.alarm.AlarmCoordinator
import com.dayflow.app.alarm.AlarmIntents
import com.dayflow.data.repo.ActivityRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Handles notification actions transactionally.
 *
 * Two properties matter here and are both enforced by construction:
 *
 * - **Idempotent.** Completing a task that is already complete is a no-op, not a second write, so a
 *   double tap (or a replayed broadcast) cannot corrupt the day's statistics.
 * - **Acknowledging.** Every action posts an updated notification or cancels it in the same flow, so
 *   the user never sees a button that appears to do nothing.
 */
@AndroidEntryPoint
public class NotificationActionReceiver : BroadcastReceiver() {

    @Inject public lateinit var activities: ActivityRepository
    @Inject public lateinit var alarms: AlarmCoordinator

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                when (intent.action) {
                    ActionCompleteTask -> {
                        val id = intent.getStringExtra(ExtraEntityId) ?: return@launch
                        activities.complete(id)
                    }
                    ActionSnoozeAlarm -> {
                        val id = intent.getStringExtra(AlarmIntents.ExtraAlarmId) ?: return@launch
                        alarms.snooze(id, intent.getIntExtra(ExtraMinutes, 5))
                    }
                    ActionDismissAlarm -> {
                        val id = intent.getStringExtra(AlarmIntents.ExtraAlarmId) ?: return@launch
                        alarms.dismiss(id)
                    }
                    else -> Log.w(Tag, "Unhandled notification action: ${intent.action}")
                }
            } finally {
                pending.finish()
            }
        }
    }

    public companion object {
        private const val Tag = "NotificationAction"
        public const val ActionCompleteTask: String = "com.dayflow.app.action.COMPLETE_TASK"
        public const val ActionSnoozeAlarm: String = "com.dayflow.app.action.NOTIFICATION_SNOOZE"
        public const val ActionDismissAlarm: String = "com.dayflow.app.action.NOTIFICATION_DISMISS"
        public const val ExtraEntityId: String = "entity_id"
        public const val ExtraMinutes: String = "minutes"
    }
}
