package com.dayflow.platform.alarm

import com.dayflow.data.db.AlarmEntity
import com.dayflow.data.repo.AlarmRepository
import com.dayflow.domain.calendar.TimeOfDay
import com.dayflow.domain.recurrence.RecurrenceExpander
import java.time.Instant
import java.time.ZoneId

/** What the system should be told about one alarm. Intents are built by the caller (app module). */
public data class PlannedAlarm(
    public val alarmId: String,
    public val requestCode: Int,
    public val triggerAt: Instant,
    public val label: String,
)

/**
 * Computes the next instant for every enabled alarm.
 *
 * Pure with respect to Android: it reads the database and the zone, and returns a plan. The caller
 * applies the plan to [ExactAlarmScheduler]. That split is what allows the trigger arithmetic to be
 * verified in a JVM test on the same code that ships.
 */
public class AlarmPlanner(
    private val repository: AlarmRepository,
    private val zoneProvider: () -> ZoneId,
) {

    public data class Plan(
        public val toSchedule: List<PlannedAlarm>,
        public val toCancel: List<Pair<String, Int>>,
        public val earliest: Instant?,
    )

    public suspend fun plan(now: Instant = Instant.now()): Plan {
        val zone = zoneProvider()
        val all = repository.all()
        val schedule = mutableListOf<PlannedAlarm>()
        val cancel = mutableListOf<Pair<String, Int>>()

        for (alarm in all) {
            if (!alarm.enabled) {
                cancel += alarm.id to alarm.requestCode
                continue
            }
            val next = nextTrigger(alarm, now, zone)
            if (next == null) {
                cancel += alarm.id to alarm.requestCode
            } else {
                schedule += PlannedAlarm(alarm.id, alarm.requestCode, next, alarm.label.ifBlank { "DAYFLOW" })
            }
        }
        return Plan(schedule, cancel, schedule.minOfOrNull { it.triggerAt })
    }

    /**
     * The next instant this alarm fires, strictly after [now].
     *
     * Returning null means "no future occurrence", which the reconciler treats as a cancel. That is
     * the honest answer for a one-off alarm whose date has passed while the phone was off.
     */
    public fun nextTrigger(alarm: AlarmEntity, now: Instant, zone: ZoneId): Instant? {
        val spec = repository.scheduleOf(alarm).copy(time = TimeOfDay(alarm.hour, alarm.minute))
        var candidate = RecurrenceExpander.next(spec, now.minusSeconds(1), zone)
        if (alarm.skipNextOccurrence) {
            val afterSkipped = candidate?.instantUtc ?: return null
            candidate = RecurrenceExpander.next(spec, afterSkipped, zone)
        }
        return candidate?.instantUtc?.takeIf { it.isAfter(now) }
    }
}
