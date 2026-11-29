package com.dayflow.domain.scheduling

import java.time.Instant

/** What owns a trigger. The owner type decides the request-code range and the notification channel. */
public enum class TriggerOwner {
    ALARM,
    ACTIVITY,
    ROUTINE,
    TASK,
    HABIT,
    WATER,
    FOCUS,
    STUDY,
    WORKOUT,
    OCCASION,
    SEASON,
    REVIEW,
    NOTE,
    COUNTDOWN,
}

/** Why a trigger exists; the app resolves text and styling from this at post time. */
public enum class TriggerKind {
    ALARM_RING,
    REMINDER,
    UPCOMING,
    ROUTINE_STEP,
    OCCASION_DAY_BEFORE,
    OCCASION_DAY_OF,
    OCCASION_LEAD,
    SEASON_TRANSITION,
    REVIEW_DAILY,
    REVIEW_WEEKLY,
    REVIEW_MONTHLY,
    REVIEW_YEARLY,
    COUNTDOWN,
    MAINTENANCE,
}

/** Lifecycle of a materialised trigger. */
public enum class TriggerState {
    PENDING,
    FIRED,
    SKIPPED,
    CANCELLED,
    MISSED,
}

/**
 * A materialised future firing, written to `scheduled_triggers`.
 *
 * AlarmManager only ever holds the next trigger per owner; the table is the source of truth for the
 * rolling horizon, which is what makes the system recoverable after a reboot, a zone change or a
 * force-stop.
 */
public data class ScheduledTrigger(
    public val id: String,
    public val owner: TriggerOwner,
    public val ownerId: String,
    public val kind: TriggerKind,
    public val fireAtUtc: Instant,
    public val zoneId: String,
    public val payload: Map<String, String> = emptyMap(),
    public val state: TriggerState = TriggerState.PENDING,
    /** Bumped on every re-materialisation so a stale alarm broadcast can be ignored. */
    public val generation: Long = 1,
) {
    init {
        require(id.isNotBlank()) { "Trigger id must not be blank" }
        require(ownerId.isNotBlank()) { "Trigger ownerId must not be blank" }
    }
}
