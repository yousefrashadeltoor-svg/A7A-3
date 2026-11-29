package com.dayflow.domain.scheduling

/**
 * Diffs "what the database says should ring" against "what AlarmManager actually holds".
 *
 * The reconciler runs on boot, package replace, time/zone change, permission change and app open.
 * It is deliberately a pure function: the platform layer performs the cancels and schedules, and the
 * same diff can be asserted in unit tests without touching Android.
 */
public object Reconciler {

    public data class Desired(
        public val trigger: ScheduledTrigger,
        public val requestCode: Int,
    )

    public data class Scheduled(
        public val triggerId: String,
        public val requestCode: Int,
        public val fireAtUtc: java.time.Instant,
    )

    public data class Diff(
        public val cancel: List<Scheduled>,
        public val dispatch: List<Desired>,
        public val untouched: List<Scheduled>,
        public val needsReplan: Boolean,
    )

    /**
     * @param desired triggers the database wants, one per owner at most for AlarmManager
     * @param scheduled what the platform layer believes is registered
     * @param replanThreshold how many missing triggers justify a full re-materialisation
     */
    public fun diff(
        desired: List<Desired>,
        scheduled: List<Scheduled>,
        replanThreshold: Int = 8,
    ): Diff {
        val desiredById = desired.associateBy { it.trigger.id }
        val scheduledIds = scheduled.map { it.triggerId }.toSet()

        val cancel = scheduled.filter { it.triggerId !in desiredById.keys }
        val dispatch = desired.filter { it.trigger.id !in scheduledIds }

        val untouched = scheduled.filter { candidate ->
            val target = desiredById[candidate.triggerId] ?: return@filter false
            target.trigger.fireAtUtc == candidate.fireAtUtc && target.requestCode == candidate.requestCode
        }

        // A register that drifted far from the desired set usually means the horizon was
        // re-materialised while the system was down; a full replan is cheaper than piecemeal fixes.
        val drifted = desired.filter { it.trigger.id in scheduledIds }.count { target ->
            scheduled.first { it.triggerId == target.trigger.id }.let {
                it.fireAtUtc != target.trigger.fireAtUtc || it.requestCode != target.requestCode
            }
        }
        val needsReplan = drifted >= replanThreshold || (scheduled.isNotEmpty() && desired.isEmpty())

        return Diff(cancel = cancel, dispatch = dispatch, untouched = untouched, needsReplan = needsReplan)
    }
}
