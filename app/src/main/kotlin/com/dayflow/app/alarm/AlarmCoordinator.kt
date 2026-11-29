package com.dayflow.app.alarm

import android.content.Context
import com.dayflow.data.db.AlarmEntity
import com.dayflow.data.repo.AlarmRepository
import com.dayflow.platform.alarm.AlarmPlan
import com.dayflow.platform.alarm.AlarmPlanner
import com.dayflow.platform.alarm.AlarmScheduling
import com.dayflow.platform.alarm.ExactAlarmScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Applies the planner's decisions to `AlarmManager`.
 *
 * Separated from the planner because intents are an Android concern and the trigger arithmetic is
 * not. Everything that changes alarm scheduling — saving, boot, time change, snooze, dismiss — goes
 * through this class, so there is exactly one code path that can leave the system in a stale state.
 */
@Singleton
public class AlarmCoordinator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: AlarmRepository,
    private val planner: AlarmPlanner,
    private val scheduler: ExactAlarmScheduler,
) : AlarmScheduling {

    public data class Summary(
        public val scheduled: Int,
        public val cancelled: Int,
        public val exactAlarmPermissionMissing: Boolean,
        public val next: Instant?,
    )

    override suspend fun reconcileAll(): AlarmScheduling.Result = reconcileAll(Instant.now()).let { summary ->
        AlarmScheduling.Result(
            scheduled = summary.scheduled,
            cancelled = summary.cancelled,
            exactAlarmPermissionMissing = summary.exactAlarmPermissionMissing,
            next = summary.next,
        )
    }

    public suspend fun reconcileAll(now: Instant): Summary {
        val plan: AlarmPlan.Plan = planner.plan(now)
        var scheduled = 0
        var permissionMissing = false
        for (planned in plan.toSchedule) {
            val alarm = repository.byId(planned.alarmId) ?: continue
            when (
                scheduler.scheduleClock(
                    triggerAt = planned.triggerAt,
                    requestCode = planned.requestCode,
                    label = planned.label,
                    showIntent = AlarmIntents.show(context, alarm),
                    operation = AlarmIntents.fire(context, alarm),
                )
            ) {
                is ExactAlarmScheduler.ScheduleResult.Scheduled -> scheduled++
                ExactAlarmScheduler.ScheduleResult.ExactAlarmPermissionMissing -> permissionMissing = true
                ExactAlarmScheduler.ScheduleResult.AlarmClockCapabilityMissing -> Unit
            }
        }
        for ((alarmId, code) in plan.toCancel) {
            val alarm = repository.byId(alarmId)
            if (alarm != null) scheduler.cancel(code, AlarmIntents.fire(context, alarm))
        }
        return Summary(scheduled, plan.toCancel.size, permissionMissing, plan.earliest)
    }

    /** A fired alarm clears "skip next" so the following occurrence rings normally. */
    public suspend fun onAlarmFired(alarm: AlarmEntity) {
        if (alarm.skipNextOccurrence) repository.clearSkipNext(alarm.id)
        reconcileAll()
    }

    /**
     * Snooze reschedules the *same* request code for now + minutes. Reusing the code means the
     * snoozed ring replaces the PendingIntent rather than adding a second one — the classic
     * double-ring bug.
     */
    override suspend fun snooze(alarmId: String, minutes: Int): Boolean {
        val alarm = repository.byId(alarmId) ?: return false
        val trigger = Instant.now().plusSeconds(minutes.coerceIn(1, 60) * 60L)
        val result = scheduler.scheduleClock(
            triggerAt = trigger,
            requestCode = alarm.requestCode,
            label = alarm.label.ifBlank { "DAYFLOW" },
            showIntent = AlarmIntents.show(context, alarm),
            operation = AlarmIntents.fire(context, alarm),
        )
        return result is ExactAlarmScheduler.ScheduleResult.Scheduled
    }

    /** Dismiss stops the ring and restores the normal recurrence. */
    override suspend fun dismiss(alarmId: String) {
        context.startService(AlarmRingService.stopIntent(context, alarmId))
        reconcileAll()
    }
}
