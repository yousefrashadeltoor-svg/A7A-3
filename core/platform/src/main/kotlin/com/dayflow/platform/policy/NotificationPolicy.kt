package com.dayflow.platform.policy

import com.dayflow.domain.calendar.TimeOfDay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Quiet hours and per-occasion notification decisions, as pure functions.
 *
 * Kept out of the notification builder so it can be tested without Android: "does this notification
 * fire, and at what time" is arithmetic, and arithmetic that decides whether a phone buzzes at 02:30
 * deserves a test rather than a comment.
 */
public class NotificationPolicy(
    private val quietStartMinute: Int,
    private val quietEndMinute: Int,
    private val zone: ZoneId,
) {

    /** Quiet hours may wrap midnight; the interval is half-open [start, end). */
    public fun isQuiet(minuteOfDay: Int): Boolean {
        if (quietStartMinute == quietEndMinute) return false
        return if (quietStartMinute < quietEndMinute) {
            minuteOfDay in quietStartMinute until quietEndMinute
        } else {
            minuteOfDay >= quietStartMinute || minuteOfDay < quietEndMinute
        }
    }

    public fun isQuiet(at: LocalDateTime): Boolean = isQuiet(at.hour * 60 + at.minute)

    /**
     * The moment a notification should actually appear: unchanged when it is not quiet, and pushed to
     * the end of quiet hours when it is — unless [exempt] is true, which is reserved for alarms and
     * for occasions the user explicitly marked as major.
     */
    public fun effectiveTime(requested: LocalDateTime, exempt: Boolean): LocalDateTime {
        if (exempt || !isQuiet(requested)) return requested
        val end = requested.toLocalDate().atStartOfDay().plusMinutes(quietEndMinute.toLong())
        return if (end.isAfter(requested)) end else end.plusDays(1)
    }

    /**
     * Whether an occasion should notify on a given day.
     *
     * Multi-day occasions notify on the first day and, when enabled, on each following day at the
     * same hour; a one-day occasion notifies the evening before and on the morning of. The rule is
     * explicit here so the same occasion cannot ring twice because two code paths disagreed.
     */
    public fun shouldNotify(
        today: LocalDate,
        occasionStart: LocalDate,
        occasionEnd: LocalDate,
        leadDays: List<Int>,
        notifyOnLaterDays: Boolean,
        alreadyNotifiedOn: Set<LocalDate>,
    ): Boolean {
        if (today in alreadyNotifiedOn) return false
        val offset = today.toEpochDay() - occasionStart.toEpochDay()
        return when {
            today == occasionStart -> true
            offset < 0 && (-offset) in leadDays.map { it.toLong() } -> true
            offset > 0 && notifyOnLaterDays && !today.isAfter(occasionEnd) -> true
            else -> false
        }
    }

    /** The next alarm-capable minute for a daily summary, never inside quiet hours. */
    public fun summaryTime(preferredMinute: Int, weekday: DayOfWeek): TimeOfDay {
        val minute = if (isQuiet(preferredMinute)) quietEndMinute else preferredMinute
        return TimeOfDay(minute / 60, minute % 60)
    }

    public fun quietHoursLabel(localeTag: String): String {
        fun label(minute: Int): String = "%02d:%02d".format(minute / 60, minute % 60)
        return "${label(quietStartMinute)} – ${label(quietEndMinute)}"
    }
}
