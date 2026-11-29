package com.dayflow.domain.scheduling

import com.dayflow.domain.calendar.HijriSettings
import com.dayflow.domain.calendar.LocalDateRange
import com.dayflow.domain.recurrence.RecurrenceExpander
import com.dayflow.domain.recurrence.ScheduleSpec
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

/** One item the planner has to materialise, whatever its owner is. */
public data class PendingPlanRequest(
    public val owner: TriggerOwner,
    public val ownerId: String,
    public val kind: TriggerKind,
    public val spec: ScheduleSpec,
    public val payload: Map<String, String> = emptyMap(),
    public val generation: Long = 1,
    public val leadMinutes: Int = 0,
)

/**
 * Expands schedules into the rolling trigger horizon.
 *
 * The floors exist because AlarmManager is a scarce, shared resource and a device that wakes up 400
 * days of habits every boot is a battery problem: 30 days minimum, 64 triggers per owner, 400 days
 * for the sparse occasion horizon.
 */
public class TriggerPlanner(
    private val minHorizonDays: Int = 30,
    private val minTriggersPerOwner: Int = 64,
    private val occasionHorizonDays: Int = 400,
) {

    public fun plan(
        requests: List<PendingPlanRequest>,
        from: Instant,
        zone: ZoneId,
        hijriSettings: HijriSettings = HijriSettings.Default,
    ): List<ScheduledTrigger> =
        requests.flatMap { planOne(it, from, zone, hijriSettings) }

    /** Convenience for a single schedule, used by the alarm and routine services. */
    public fun planOne(
        request: PendingPlanRequest,
        from: Instant,
        zone: ZoneId,
        hijriSettings: HijriSettings = HijriSettings.Default,
    ): List<ScheduledTrigger> {
        val horizonDays = if (request.owner == TriggerOwner.OCCASION) {
            occasionHorizonDays
        } else {
            minHorizonDays
        }
        val startDate = from.atZone(zone).toLocalDate()
        val window = LocalDateRange(startDate, startDate.plusDays(horizonDays.toLong()))
        val occurrences = RecurrenceExpander.expand(
            spec = request.spec,
            window = window,
            zone = zone,
            hijriSettings = hijriSettings,
            limit = maxOf(minTriggersPerOwner, 128),
        )
        val lead = request.leadMinutes.toLong()
        return occurrences
            .mapNotNull { occurrence ->
                val instant = occurrence.instantUtc ?: return@mapNotNull null
                val fireAt = instant.minusSeconds(lead * 60)
                if (!fireAt.isAfter(from)) return@mapNotNull null
                ScheduledTrigger(
                    id = triggerId(request.owner, request.ownerId, request.kind, fireAt, request.generation),
                    owner = request.owner,
                    ownerId = request.ownerId,
                    kind = request.kind,
                    fireAtUtc = fireAt,
                    zoneId = zone.id,
                    payload = request.payload + mapOf(
                        "date" to occurrence.date.toString(),
                        "time" to (occurrence.time?.toString() ?: "all_day"),
                        "floating" to occurrence.floating.toString(),
                    ),
                    generation = request.generation,
                )
            }
            .sortedBy { it.fireAtUtc }
    }

    /**
     * Stable id derived from the trigger's identity plus its fire time and generation, so
     * re-planning the same horizon is idempotent and two generations of the same slot do not collide.
     */
    public fun triggerId(
        owner: TriggerOwner,
        ownerId: String,
        kind: TriggerKind,
        fireAt: Instant,
        generation: Long,
    ): String {
        val raw = "${owner.name}:$ownerId:$kind:${fireAt.epochSecond}:$generation"
        return UUID.nameUUIDFromBytes(raw.toByteArray()).toString()
    }
}
