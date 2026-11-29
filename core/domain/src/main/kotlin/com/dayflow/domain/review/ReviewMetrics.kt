package com.dayflow.domain.review

import java.time.DayOfWeek
import java.time.LocalDate

public enum class ReviewPeriodKind {
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
}

/** The window a review covers. Weeks follow the user's own week model, not ISO. */
public data class ReviewPeriod(
    public val kind: ReviewPeriodKind,
    public val start: LocalDate,
    public val endInclusive: LocalDate,
) {
    init {
        require(!endInclusive.isBefore(start)) { "Review period ends before it starts" }
    }

    public val days: Int get() = (endInclusive.toEpochDay() - start.toEpochDay()).toInt() + 1

    public fun previous(): ReviewPeriod {
        val length = endInclusive.toEpochDay() - start.toEpochDay() + 1
        return ReviewPeriod(kind, start.minusDays(length), start.minusDays(1))
    }
}

/**
 * Everything the metrics engine needs for one day, already aggregated.
 *
 * The engine takes counts, not records: the repository aggregates from the tables the rest of the
 * app reads, so the engine stays a pure function of numbers and can be tested with fixtures.
 */
public data class DayMetrics(
    public val date: LocalDate,
    public val plannedCount: Int = 0,
    public val completedCount: Int = 0,
    public val skippedCount: Int = 0,
    public val postponedCount: Int = 0,
    public val onTimeStarts: Int = 0,
    public val lateStarts: Int = 0,
    public val plannedMinutes: Int = 0,
    public val actualMinutes: Int = 0,
    public val focusMinutes: Int = 0,
    public val focusSessions: Int = 0,
    public val longestFocusMinutes: Int = 0,
    public val freeMinutes: Int = 0,
    public val busyMinutes: Int = 0,
    public val categoryMinutes: Map<String, Int> = emptyMap(),
    public val habitsScheduled: Int = 0,
    public val habitsCompleted: Int = 0,
    public val routinesScheduled: Int = 0,
    public val routinesCompleted: Int = 0,
    public val waterGlasses: Int = 0,
    public val waterTarget: Int = 0,
    public val sleepMinutes: Int? = null,
    public val bedtimeMinuteOfDay: Int? = null,
    public val wakeMinuteOfDay: Int? = null,
    public val workoutDone: Boolean = false,
    public val workoutPlanned: Boolean = false,
    public val studyMinutes: Int = 0,
    public val journalEntries: Int = 0,
    public val moodScore: Int? = null,
    public val alarmSnoozes: Int = 0,
    public val alarmRings: Int = 0,
    public val dismissLatencySeconds: Int? = null,
    public val deadlineMet: Int = 0,
    public val deadlineMissed: Int = 0,
    public val peakHourStart: Int? = null,
) {
    public val hasData: Boolean
        get() = plannedCount > 0 || completedCount > 0 || focusMinutes > 0 || habitsScheduled > 0 ||
            routinesScheduled > 0 || journalEntries > 0 || waterGlasses > 0 || moodScore != null ||
            studyMinutes > 0 || workoutDone
}

/**
 * The numeric result of a review period.
 *
 * Every number a report may mention comes from here: the narrative layer is forbidden from doing
 * arithmetic of its own, and the validator holds it to that.
 */
public data class MetricsSnapshot(
    public val period: ReviewPeriod,
    public val daysWithData: Int,
    public val totals: DayMetrics,
    public val average: DayMetrics,
    public val completionRate: Double,
    public val onTimeRate: Double,
    public val postponementRate: Double,
    public val skipRate: Double,
    public val estimateAccuracy: Double,
    public val focusMinutesTotal: Int,
    public val focusSessionsTotal: Int,
    public val longestFocusMinutes: Int,
    public val averageFocusMinutesPerDay: Double,
    public val scheduleLoadRatio: Double,
    public val freeTimeRatio: Double,
    public val categoryBalance: Double,
    public val habitConsistency: Double,
    public val routineAdherence: Double,
    public val sleepRegularityMinutes: Double,
    public val hydrationRate: Double,
    public val workoutConsistency: Double,
    public val studyMinutesTotal: Int,
    public val journalRate: Double,
    public val moodAverage: Double?,
    public val alarmSnoozeRate: Double,
    public val dismissLatencySeconds: Double?,
    public val deadlineSuccessRate: Double,
    public val bestWeekday: DayOfWeek?,
    public val busiestWeekday: DayOfWeek?,
    public val peakHourStart: Int?,
    public val deltaCompletionRate: Double?,
    public val deltaFocusMinutesPerDay: Double?,
    public val dataSufficiency: DataSufficiency,
) {
    public companion object {
        /** Sentinel for a metric that had no denominator in this period. */
        public const val Unavailable: Double = -1.0
    }
}

/**
 * The three numbers a later period needs from an earlier one to show a delta.
 *
 * Storing a summary instead of a whole snapshot keeps stored reports small and makes the stored
 * format a published contract rather than a dump of an internal class.
 */
public data class PeriodSummary(
    public val daysWithData: Int,
    public val completionRate: Double,
    public val averageFocusMinutesPerDay: Double,
    public val composite: Double,
)

public enum class DataSufficiency {
    INSUFFICIENT,
    PARTIAL,
    SUFFICIENT,
}

/** The five published components plus the composite. All values are 0..100. */
public data class ReviewScores(
    public val consistency: Double,
    public val followThrough: Double,
    public val focus: Double,
    public val balance: Double,
    public val wellbeing: Double,
    public val composite: Double,
) {
    public companion object {
        /**
         * Weights are published in-app ("How is this calculated?") and asserted by tests so they
         * cannot drift silently.
         */
        public const val WEIGHT_CONSISTENCY: Double = 0.30
        public const val WEIGHT_FOLLOW_THROUGH: Double = 0.25
        public const val WEIGHT_FOCUS: Double = 0.20
        public const val WEIGHT_BALANCE: Double = 0.15
        public const val WEIGHT_WELLBEING: Double = 0.10

        public fun from(
            consistency: Double,
            followThrough: Double,
            focus: Double,
            balance: Double,
            wellbeing: Double,
        ): ReviewScores = ReviewScores(
            consistency = consistency,
            followThrough = followThrough,
            focus = focus,
            balance = balance,
            wellbeing = wellbeing,
            composite = consistency * WEIGHT_CONSISTENCY +
                followThrough * WEIGHT_FOLLOW_THROUGH +
                focus * WEIGHT_FOCUS +
                balance * WEIGHT_BALANCE +
                wellbeing * WEIGHT_WELLBEING,
        )
    }
}
